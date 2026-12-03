package io.github.openwarpkit.warpscout.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.json.JSONArray
import java.io.File
import java.io.FileNotFoundException
import java.nio.ByteBuffer
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

data class AccountProfile(val number: Int, val name: String, val keyPreview: String)
data class AccountProfiles(val current: Int, val entries: List<AccountProfile>)
class DuplicateAccountException : IllegalArgumentException()
class ScanAccount(val number: Int, val json: String)

@Singleton
class AccountStore @Inject constructor(
    @ApplicationContext context: Context
) {
    private val accountFile = AtomicFile(File(context.filesDir, "secrets/account.bin"))
    private val mutex = Mutex()
    private val summaries = MutableStateFlow(AccountProfiles(0, emptyList()))
    val profiles = summaries.asStateFlow()

    suspend fun hasAccount(): Boolean = locked {
        val book = load()
        publish(book)
        book.entries.isNotEmpty()
    }

    suspend fun current(): ScanAccount? = locked {
        val book = load()
        book.entry(book.current)?.let { ScanAccount(book.current, it.getJSONObject("account").toString()) }
    }

    suspend fun forHistory(number: Int): String? = locked {
        load().entry(number)?.getJSONObject("account")?.toString()
    }

    suspend fun write(accountJson: String) = locked {
        val account = JSONObject(accountJson)
        requireValidAccount(account)
        val book = load()
        val id = account.getString("id").trim()
        val key = account.getString("private_key").trim().trimEnd('=')
        val duplicate = book.entries.any { item ->
            val other = item.getJSONObject("account")
            other.getString("id").trim().equals(id, ignoreCase = true) || other.getString("private_key").trim().trimEnd('=') == key
        }
        if (duplicate) throw DuplicateAccountException()
        val number = Math.addExact(book.lastNumber, 1)
        val entry = JSONObject().put("number", number).put("account", account)
        save(Book(number, book.entries + entry, number))
    }

    suspend fun select(number: Int) = locked {
        val book = load()
        requireNotNull(book.entry(number))
        save(book.copy(current = number))
    }

    suspend fun rename(number: Int, name: String) = locked {
        val book = load()
        require(name.isNotBlank())
        requireNotNull(book.entry(number)).put("name", name.trim())
        save(book)
    }

    suspend fun remove(number: Int) = locked {
        val book = load()
        requireNotNull(book.entry(number))
        val remaining = book.entries.filterNot { it.getInt("number") == number }
        val active = if (book.current == number) remaining.firstOrNull()?.getInt("number") ?: 0 else book.current
        save(book.copy(current = active, entries = remaining))
    }

    suspend fun clear() = locked {
        accountFile.delete()
        check(!accountFile.baseFile.exists())
        publish(Book(0, emptyList()))
    }

    private suspend fun <T> locked(action: () -> T): T = withContext(Dispatchers.IO) { mutex.withLock { action() } }

    private data class Book(val current: Int, val entries: List<JSONObject>, val lastNumber: Int = entries.size) {
        fun entry(number: Int): JSONObject? = entries.find { it.getInt("number") == number }
    }

    private fun load(): Book {
        val bytes = try {
            accountFile.openRead().use { it.readBytes() }
        } catch (e: FileNotFoundException) {
            if (accountFile.baseFile.exists()) throw e
            return Book(0, emptyList())
        }
        val buffer = ByteBuffer.wrap(bytes)
        val nonceLength = buffer.get().toInt() and 0xff
        check(nonceLength in 12..16 && bytes.size > nonceLength + 1)
        val nonce = ByteArray(nonceLength)
        buffer.get(nonce)
        val ciphertext = ByteArray(buffer.remaining())
        buffer.get(ciphertext)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, nonce))
        val root = JSONObject(cipher.doFinal(ciphertext).decodeToString())
        if (!root.has("profiles")) {
            requireValidAccount(root)
            return Book(1, listOf(JSONObject().put("number", 1).put("account", root)))
        }
        val items = root.getJSONArray("profiles")
        val current = root.getInt("current")
        val entries = List(items.length()) { i ->
            items.getJSONObject(i).also { if (!it.has("number")) it.put("number", i + 1) }
        }
        val numbers = entries.map { it.getInt("number") }
        val last = root.optInt("lastNumber", numbers.maxOrNull() ?: 0)
        check(numbers.distinct().size == numbers.size && numbers.all { it in 1..last })
        check(if (numbers.isEmpty()) current == 0 else current in numbers)
        return Book(current, entries, last)
    }

    private fun publish(book: Book) {
        summaries.value = AccountProfiles(book.current, book.entries.map { item ->
            val key = item.getJSONObject("account").getString("private_key").trim()
            val preview = if (key.length > 12) key.take(4) + "…" + key.takeLast(4) else "••••"
            AccountProfile(item.getInt("number"), item.optString("name"), preview)
        })
    }

    private fun save(book: Book) {
        val data = JSONObject().put("current", book.current).put("lastNumber", book.lastNumber).put("profiles", JSONArray(book.entries))
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val ciphertext = cipher.doFinal(data.toString().encodeToByteArray())
        val output = ByteBuffer.allocate(1 + cipher.iv.size + ciphertext.size)
            .put(cipher.iv.size.toByte())
            .put(cipher.iv)
            .put(ciphertext)
            .array()
        val stream = accountFile.startWrite()
        try {
            stream.write(output)
            accountFile.finishWrite(stream)
        } catch (error: Throwable) {
            accountFile.failWrite(stream)
            throw error
        }
        publish(book)
    }

    private fun requireValidAccount(value: JSONObject) {
        val required = listOf("id", "token", "private_key", "peer_public_key")
        require(required.all { (value.opt(it) as? String)?.isNotBlank() == true })
    }

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private companion object {
        const val KEY_ALIAS = "warpscout-account-v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
