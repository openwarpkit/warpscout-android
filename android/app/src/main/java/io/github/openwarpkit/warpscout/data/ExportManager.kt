package io.github.openwarpkit.warpscout.data

import io.github.openwarpkit.warpscout.core.AppIssue
import io.github.openwarpkit.warpscout.core.AppIssueException

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.openwarpkit.warpscout.core.CoreBridge
import io.github.openwarpkit.warpscout.core.parseStoredScanOptions
import io.github.openwarpkit.warpscout.core.telegramDcCount
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.nio.file.Files
import javax.inject.Inject
import javax.inject.Singleton

data class ConfigDocument(
    val historyId: Long,
    val format: String,
    val fileName: String,
    val content: String
)

data class TextDocument(
    val fileName: String,
    val content: String
)

@Singleton
class ExportManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val bridge: CoreBridge,
    private val accountStore: AccountStore
) {
    suspend fun shareReport(item: HistoryEntity) {
        val export = reportFile(item)
        share(export.fileName, export.uri, "text/plain")
    }

    suspend fun saveReportJson(item: HistoryEntity, uri: Uri) {
        val report = JSONObject(item.resultJson ?: throw AppIssueException(AppIssue.REPORT_MISSING))
        if (report.optString("protocol").isBlank()) {
            report.put("protocol", item.protocol)
        }
        if (report.optInt("testedCount") <= 0) {
            report.put("testedCount", item.progressCompleted)
        }
        val payload = JSONObject()
            .put("report", report)
            .put("options", JSONObject(item.optionsJson.ifBlank { "{}" }))
            .put("format", "json")
        saveText(render("render-report", "", payload), uri)
    }

    suspend fun shareReportImage(document: ReportImageDocument) {
        val fileName = "warpscout-report-${document.historyId}.png"
        val uri = writeReportImage(fileName, document)
        share(fileName, uri, "image/png")
    }

    suspend fun saveReportImage(document: ReportImageDocument, uri: Uri) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri, "wt")?.use {
            ReportImageRenderer.write(document, it)
        } ?: error("Unable to open the selected file")
    }

    suspend fun shareText(document: TextDocument) {
        share(document.fileName, write(document.fileName, document.content), "text/plain")
    }

    suspend fun saveText(document: TextDocument, uri: Uri) = saveText(document.content, uri)

    private suspend fun saveText(content: String, uri: Uri) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri, "wt")?.bufferedWriter()?.use {
            it.write(content)
        } ?: error("Unable to open the selected file")
    }

    suspend fun openReport(item: HistoryEntity) {
        val export = reportFile(item)
        val view = Intent(Intent.ACTION_VIEW)
            .setDataAndType(export.uri, "text/plain")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            .apply { clipData = ClipData.newRawUri(export.fileName, export.uri) }
        context.startActivity(
            Intent.createChooser(view, null)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        )
    }

    suspend fun renderConfig(item: HistoryEntity, format: String, selectedEndpoint: String? = null): ConfigDocument = withContext(Dispatchers.IO) {
        val report = item.resultJson?.let(::JSONObject) ?: throw AppIssueException(AppIssue.REPORT_MISSING)
        val options = JSONObject(item.optionsJson.ifBlank { "{}" })
        val endpoint = selectExportEndpoint(report, item.bestEndpoint, selectedEndpoint, options.optBoolean("checkTelegram"))
            ?: throw AppIssueException(AppIssue.EXPORT_ENDPOINT_MISSING)
        val account = accountStore.forHistory(options.optInt("profileNumber", 1)) ?: throw AppIssueException(AppIssue.HISTORY_ACCOUNT_MISSING)
        val amnezia = format == AMNEZIA_VPN_FORMAT
        val protocol = options.optString("protocol").ifBlank { item.protocol }.lowercase()
        val nativeFormat = if (amnezia) {
            if (!supportsAmneziaVpn(item.protocol, parseStoredScanOptions(item.optionsJson))) {
                throw AppIssueException(AppIssue.AMNEZIA_CONVERSION)
            }
            if (protocol == "wg") "wireguard" else "amneziawg"
        } else when (format) {
            "xray-3x-ui", "xray-masque" -> "xray"
            else -> format
        }
        options.put("protocol", protocol)
        val payload = JSONObject()
            .put("endpoint", endpoint)
            .put("options", options)
            .put("format", nativeFormat)
        val native = render("render-config", account, payload)
        val content = if (amnezia) {
            try {
                encodeAmneziaVpn(native, isAwg = protocol != "wg")
            } catch (error: Exception) {
                throw AppIssueException(AppIssue.AMNEZIA_CONVERSION, error)
            }
        } else native
        ConfigDocument(
            historyId = item.id,
            format = format,
            fileName = configFileName(format),
            content = content
        )
    }

    suspend fun shareConfig(document: ConfigDocument) {
        val uri = write(document.fileName, document.content, uniqueDirectory = true)
        val type = when {
            document.fileName.endsWith(".conf") -> "application/octet-stream"
            document.fileName.endsWith(".json") -> "application/json"
            else -> "text/plain"
        }
        share(document.fileName, uri, type)
    }

    suspend fun saveConfig(document: ConfigDocument, uri: Uri) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri, "wt")?.bufferedWriter()?.use {
            it.write(document.content)
        } ?: error("Unable to open the selected file")
    }

    suspend fun clearCache() = withContext(Dispatchers.IO) {
        val directory = File(context.cacheDir, "exports")
        check(!directory.exists() || directory.deleteRecursively())
    }

    private suspend fun render(operation: String, account: String, payload: JSONObject): String =
        withContext(Dispatchers.IO) {
            var content: String? = null
            var failure: AppIssue? = null
            val request = JSONObject()
                .put("schemaVersion", 1)
                .put("operation", operation)
                .put("accountJson", account)
                .put("payload", payload)
                .toString()
            try {
                bridge.start(request) { eventJson ->
                    val event = JSONObject(eventJson)
                    when (event.optString("type")) {
                        "completed" -> content = event.optString("payload")
                        "error" -> event.optJSONObject("error")?.let {
                            failure = AppIssue.resolve(it.optString("code"), it.optString("reason"), operation, it.optString("message"))
                        }
                    }
                }
            } catch (error: Exception) {
                failure?.let { throw AppIssueException(it, error) }
                throw error
            }
            failure?.let { throw AppIssueException(it) }
            content ?: throw AppIssueException(if (operation == "render-config") AppIssue.CONFIG_RENDER_FAILED else AppIssue.REPORT_MISSING)
        }

    suspend fun renderPlainReport(item: HistoryEntity): TextDocument {
        val report = item.resultJson?.let(::JSONObject) ?: throw AppIssueException(AppIssue.REPORT_MISSING)
        val payload = JSONObject().put("report", report)
        return TextDocument("warpscout-report-${item.id}.txt", render("render-report", "", payload))
    }

    private suspend fun reportFile(item: HistoryEntity): ExportedFile {
        val document = renderPlainReport(item)
        return ExportedFile(document.fileName, write(document.fileName, document.content))
    }

    private suspend fun write(fileName: String, content: String, uniqueDirectory: Boolean = false): Uri = withContext(Dispatchers.IO) {
        val exports = File(context.cacheDir, "exports").apply { mkdirs() }
        val directory = if (uniqueDirectory) Files.createTempDirectory(exports.toPath(), "config-").toFile() else exports
        val file = File(directory, fileName)
        file.writeText(content)
        FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    }

    private suspend fun writeReportImage(
        fileName: String,
        document: ReportImageDocument
    ): Uri = withContext(Dispatchers.IO) {
        val directory = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(directory, fileName)
        file.outputStream().use { ReportImageRenderer.write(document, it) }
        FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    }

    private fun share(fileName: String, uri: Uri, mimeType: String) {
        val send = Intent(Intent.ACTION_SEND)
            .setType(mimeType)
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            .apply { clipData = ClipData.newRawUri(fileName, uri) }
        context.startActivity(
            Intent.createChooser(send, null)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        )
    }

    private data class ExportedFile(val fileName: String, val uri: Uri)
}

internal fun selectExportEndpoint(report: JSONObject, preferred: String?, selected: String?, checkTelegram: Boolean = false): JSONObject? {
    val results = report.optJSONArray("results") ?: return null
    var fallback: JSONObject? = null
    for (index in 0 until results.length()) {
        val result = results.optJSONObject(index) ?: continue
        if (!result.optBoolean("working") || !result.optBoolean("durable")) continue
        val address = result.optString("endpoint")
        if (address.isBlank()) continue
        if (selected == null && checkTelegram && (result.telegramDcCount() ?: 0) <= 0) continue
        if (address == (selected ?: preferred)) return result
        if (fallback == null && selected == null) fallback = result
    }
    return fallback
}

internal fun configExtension(format: String): String = when (format) {
    AMNEZIA_VPN_FORMAT -> "vpn"
    "mihomo" -> "yaml"
    "usque", "xray", "xray-3x-ui", "xray-masque", "sing-box" -> "json"
    else -> "conf"
}

internal fun configFileName(format: String): String {
    val code = when (format) {
        "wireguard" -> "wg"
        "amneziawg" -> "awg"
        AMNEZIA_VPN_FORMAT -> "av"
        "mihomo" -> "mh"
        "usque" -> "us"
        "xray", "xray-3x-ui", "xray-masque" -> "xr"
        "sing-box" -> "sb"
        else -> throw IllegalArgumentException(format)
    }
    val suffix = kotlin.random.Random.nextInt(1000).toString().padStart(3, '0')
    return "WARP$code$suffix.${configExtension(format)}"
}
