package io.github.openwarpkit.warpscout.data

import android.content.ContextWrapper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.nio.ByteBuffer
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.SecretKey
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AccountStoreDeviceTest {
    @Test
    fun legacyAccountAndHistoryKeepTheirKeysWhenProfilesChange() = runBlocking {
        val target = InstrumentationRegistry.getInstrumentation().targetContext
        val dir = File(target.cacheDir, "account-store-test-" + UUID.randomUUID())
        val context = object : ContextWrapper(target) {
            override fun getFilesDir(): File = dir
        }
        fun account(id: String, key: String) = JSONObject()
            .put("id", id).put("private_key", key).put("peer_public_key", "test-peer").put("token", "test-token")
        val original = account("first", "1234-legacy-test-key-5678")
        val added = account("second", "ABCD-second-test-key-EFGH")
        val disk = File(dir, "secrets/account.bin")
        try {
            val store = AccountStore(context)
            store.write(original.toString())
            val key = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }.getKey("warpscout-account-v1", null) as SecretKey
            val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key) }
            val ciphertext = cipher.doFinal(original.toString().encodeToByteArray())
            disk.writeBytes(ByteBuffer.allocate(1 + cipher.iv.size + ciphertext.size)
                .put(cipher.iv.size.toByte()).put(cipher.iv).put(ciphertext).array())

            assertTrue(store.hasAccount())
            assertEquals("1234…5678", store.profiles.value.entries.single().keyPreview)
            val results = List(2) { async { runCatching { store.write(added.toString()) } } }.awaitAll()
            assertEquals(1, results.count { it.isSuccess })
            assertEquals(1, results.count { it.exceptionOrNull() is DuplicateAccountException })
            assertEquals(2, store.current()?.number)
            store.rename(2, "Travel")
            for (duplicate in listOf(account("FIRST", "different"), account("other", original.getString("private_key")))) {
                assertTrue(runCatching { store.write(duplicate.toString()) }.exceptionOrNull() is DuplicateAccountException)
            }
            assertTrue(runCatching { store.write("{}") }.isFailure)
            val reopened = AccountStore(context)
            assertTrue(reopened.hasAccount())
            assertEquals("Travel", reopened.profiles.value.entries.last().name)
            assertEquals("first", JSONObject(reopened.forHistory(1)!!).getString("id"))
            assertEquals("second", JSONObject(reopened.current()!!.json).getString("id"))
            reopened.select(1)
            assertEquals("first", JSONObject(reopened.current()!!.json).getString("id"))
            assertEquals("second", JSONObject(reopened.forHistory(2)!!).getString("id"))
            assertFalse(disk.readBytes().decodeToString().contains(original.getString("private_key")))
            reopened.remove(1)
            assertNull(reopened.forHistory(1))
            assertEquals(2, reopened.current()?.number)
            reopened.remove(2)
            assertFalse(reopened.hasAccount())
            val empty = AccountStore(context)
            empty.write(account("third", "third-key").toString())
            assertEquals(3, empty.current()?.number)
            assertNull(empty.forHistory(2))
            reopened.clear()
            assertFalse(reopened.hasAccount())
        } finally {
            dir.deleteRecursively()
        }
    }
}
