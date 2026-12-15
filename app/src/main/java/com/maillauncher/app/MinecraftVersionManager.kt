package com.maillauncher.app

import android.content.Context
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

object MinecraftVersionManager {
    data class DownloadResult(val versionId: String, val clientFile: File)

    fun downloadLatestAlpha(
        context: Context,
        onProgress: (String) -> Unit,
        onComplete: (Result<DownloadResult>) -> Unit
    ) {
        Thread {
            val result = runCatching {
                onProgress("A consultar versões oficiais…")
                val manifest = JSONObject(readHttps(
                    "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json",
                    4L * 1024 * 1024
                ))
                val versions = manifest.getJSONArray("versions")
                var selected: JSONObject? = null
                for (i in 0 until versions.length()) {
                    val entry = versions.getJSONObject(i)
                    if (entry.optString("type") == "old_alpha") {
                        selected = entry
                        break
                    }
                }
                val version = selected ?: error("Não foi encontrada uma versão Alpha no manifesto oficial.")
                val id = version.getString("id")
                require(id.matches(Regex("[A-Za-z0-9._-]{1,48}"))) { "Identificador de versão inválido." }

                onProgress("A obter dados de Minecraft $id…")
                val metadata = JSONObject(readHttps(version.getString("url"), 4L * 1024 * 1024))
                val client = metadata.getJSONObject("downloads").getJSONObject("client")
                val clientUrl = client.getString("url")
                val expectedSha1 = client.getString("sha1").lowercase()
                require(expectedSha1.matches(Regex("[a-f0-9]{40}"))) { "SHA-1 inválido nos metadados oficiais." }

                val versionDir = File(context.filesDir, "minecraft/versions/$id")
                check(versionDir.mkdirs() || versionDir.isDirectory) { "Não foi possível criar a pasta da versão." }
                val target = File(versionDir, "$id.jar")
                val temporary = File(versionDir, "$id.jar.part")
                if (target.isFile && sha1(target) == expectedSha1) {
                    onProgress("Minecraft $id já está descarregado.")
                    return@runCatching DownloadResult(id, target)
                }

                onProgress("A descarregar o cliente oficial de $id…")
                downloadHttps(clientUrl, temporary, 64L * 1024 * 1024) { bytes, total ->
                    val message = if (total > 0) {
                        "Minecraft $id • ${bytes / 1024} / ${total / 1024} KB"
                    } else {
                        "Minecraft $id • ${bytes / 1024} KB"
                    }
                    onProgress(message)
                }
                if (sha1(temporary) != expectedSha1) {
                    temporary.delete()
                    error("A verificação SHA-1 falhou. O ficheiro foi rejeitado.")
                }
                if (target.exists()) check(target.delete()) { "Não foi possível substituir o cliente antigo." }
                check(temporary.renameTo(target)) { "Não foi possível finalizar o ficheiro do jogo." }
                File(versionDir, "$id.json").writeText(metadata.toString(2))
                onProgress("Minecraft $id descarregado e verificado.")
                DownloadResult(id, target)
            }
            android.os.Handler(context.mainLooper).post { onComplete(result) }
        }.start()
    }

    private fun readHttps(address: String, maxBytes: Long): String {
        val connection = openHttps(address)
        try {
            connection.connect()
            check(connection.url.protocol == "https") { "O servidor tentou sair de HTTPS." }
            check(connection.responseCode in 200..299) { "Servidor respondeu ${connection.responseCode}." }
            val length = connection.contentLengthLong
            check(length <= maxBytes || length < 0) { "Resposta demasiado grande." }
            val bytes = connection.inputStream.use { input ->
                val output = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var total = 0L
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    check(total <= maxBytes) { "Resposta demasiado grande." }
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            }
            return bytes.toString(Charsets.UTF_8)
        } finally {
            connection.disconnect()
        }
    }

    private fun downloadHttps(
        address: String,
        target: File,
        maxBytes: Long,
        progress: (Long, Long) -> Unit
    ) {
        val connection = openHttps(address)
        try {
            connection.connect()
            check(connection.url.protocol == "https") { "O servidor tentou sair de HTTPS." }
            check(connection.responseCode in 200..299) { "Download falhou: HTTP ${connection.responseCode}." }
            val total = connection.contentLengthLong
            check(total <= maxBytes || total < 0) { "O cliente excede o limite de 64 MB." }
            BufferedInputStream(connection.inputStream).use { input ->
                FileOutputStream(target).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var received = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        received += count
                        check(received <= maxBytes) { "O cliente excede o limite de 64 MB." }
                        output.write(buffer, 0, count)
                        progress(received, total)
                    }
                    output.fd.sync()
                }
            }
        } catch (error: Throwable) {
            target.delete()
            throw error
        } finally {
            connection.disconnect()
        }
    }

    private fun openHttps(address: String): HttpURLConnection {
        val url = URL(address)
        require(url.protocol == "https") { "Só são aceites ligações HTTPS." }
        return (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 30000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "MailLauncher/0.5.0")
        }
    }

    private fun sha1(file: File): String {
        val digest = MessageDigest.getInstance("SHA-1")
        file.inputStream().use { input ->
            val buffer = ByteArray(16 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
