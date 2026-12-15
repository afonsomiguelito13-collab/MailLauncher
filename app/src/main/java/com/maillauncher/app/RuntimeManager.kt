package com.maillauncher.app

import android.content.Context
import android.system.Os
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.xz.XZCompressorInputStream
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

object RuntimeManager {
    private const val JAVA8_URL =
        "https://github.com/AngelAuraMC/angelauramc-openjdk-build/releases/download/download_jre8/jre8-android-arm64.tar.xz"
    private const val JAVA8_SHA256 =
        "9a59124d9791957d55c68be664ab76831f336cf2e1e1cd4414220c6fdbf0e06d"
    private const val JAVA8_ARCHIVE_SIZE = 28_026_736L
    private const val MAX_UNPACKED_BYTES = 512L * 1024L * 1024L
    private const val MAX_ARCHIVE_ENTRIES = 30_000

    data class Progress(val percent: Int, val message: String)

    fun isJava8Installed(context: Context): Boolean {
        val home = getJava8Home(context) ?: return false
        return File(home, "bin/java").exists() &&
            home.walkTopDown().any { it.isFile && it.name == "libjvm.so" }
    }

    fun getJava8Home(context: Context): File? {
        val root = File(context.filesDir, "runtimes/java8")
        val marker = File(root, ".runtime-home")
        if (!marker.isFile) return null

        val relativePath = marker.readText().trim()
        val home = if (relativePath.isEmpty()) root else File(root, relativePath)
        return home.takeIf { it.isDirectory }
    }

    fun installJava8(
        context: Context,
        onProgress: (Progress) -> Unit,
        onComplete: (Result<File>) -> Unit
    ) {
        Thread({
            try {
                val runtimeRoot = File(context.filesDir, "runtimes")
                if (!runtimeRoot.exists() && !runtimeRoot.mkdirs()) {
                    throw IOException("Não foi possível criar a pasta de runtimes.")
                }

                val archive = File(context.cacheDir, "java8-arm64.tar.xz.part")
                val staging = File(runtimeRoot, ".java8-staging")
                val installed = File(runtimeRoot, "java8")
                val backup = File(runtimeRoot, ".java8-backup")

                archive.delete()
                staging.deleteRecursively()
                backup.deleteRecursively()

                onProgress(Progress(0, "A descarregar Java 8 para ARM64…"))
                downloadAndVerify(archive) { percent ->
                    onProgress(Progress(percent, "A descarregar Java 8… $percent%"))
                }

                onProgress(Progress(-1, "A verificar e extrair os ficheiros Java…"))
                extractTarXz(archive, staging)

                val javaExecutable = staging.walkTopDown().firstOrNull {
                    it.isFile && it.name == "java" && it.parentFile?.name == "bin"
                } ?: throw IOException("O pacote não contém bin/java.")

                val javaHome = javaExecutable.parentFile?.parentFile
                    ?: throw IOException("Estrutura do Java inválida.")

                val hasJvm = javaHome.walkTopDown().any {
                    it.isFile && it.name == "libjvm.so"
                }
                if (!hasJvm) throw IOException("O pacote não contém libjvm.so.")

                val releaseFile = File(javaHome, "release")
                if (!releaseFile.isFile) {
                    throw IOException("O pacote não contém os metadados do Java.")
                }
                val releaseInfo = releaseFile.readText()
                val hasJava8 = releaseInfo.lineSequence().any {
                    it.startsWith("JAVA_VERSION=") && it.contains("1.8")
                }
                val hasArm64 = releaseInfo.lineSequence().any {
                    it.startsWith("OS_ARCH=") && it.contains("aarch64")
                }
                if (!hasJava8 || !hasArm64) {
                    throw IOException("O runtime não corresponde a Java 8 ARM64.")
                }

                val relativeHome = staging.toPath()
                    .relativize(javaHome.toPath())
                    .toString()

                File(staging, ".runtime-home").writeText(relativeHome)

                if (installed.exists() && !installed.renameTo(backup)) {
                    throw IOException("Não foi possível substituir o runtime antigo.")
                }

                if (!staging.renameTo(installed)) {
                    if (backup.exists()) backup.renameTo(installed)
                    throw IOException("Não foi possível finalizar a instalação do Java.")
                }

                backup.deleteRecursively()
                archive.delete()

                val finalHome = getJava8Home(context)
                    ?: throw IOException("O Java foi extraído, mas não foi possível localizar a instalação.")

                onProgress(Progress(100, "Java 8 instalado e verificado."))
                onComplete(Result.success(finalHome))
            } catch (error: Exception) {
                onComplete(Result.failure(error))
            }
        }, "MailLauncher-Java8-Installer").start()
    }

    private fun downloadAndVerify(
        output: File,
        onProgress: (Int) -> Unit
    ) {
        val connection = (URL(JAVA8_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 20_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "MailLauncher/0.2.0")
        }

        try {
            val response = connection.responseCode
            if (response !in 200..299) {
                throw IOException("O servidor respondeu com HTTP $response.")
            }

            val digest = MessageDigest.getInstance("SHA-256")
            var downloaded = 0L
            val buffer = ByteArray(64 * 1024)

            connection.inputStream.use { input ->
                FileOutputStream(output).use { destination ->
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        destination.write(buffer, 0, count)
                        digest.update(buffer, 0, count)
                        downloaded += count
                        onProgress(((downloaded * 100L) / JAVA8_ARCHIVE_SIZE)
                            .coerceIn(0L, 100L).toInt())
                    }
                }
            }

            if (downloaded != JAVA8_ARCHIVE_SIZE) {
                throw IOException("O tamanho do ficheiro não corresponde ao esperado.")
            }

            val actualHash = digest.digest().joinToString("") {
                "%02x".format(it.toInt() and 0xff)
            }
            if (!actualHash.equals(JAVA8_SHA256, ignoreCase = true)) {
                throw IOException("A verificação SHA-256 falhou. O ficheiro foi rejeitado.")
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun extractTarXz(archive: File, destination: File) {
        if (!destination.mkdirs() && !destination.isDirectory) {
            throw IOException("Não foi possível criar a pasta temporária.")
        }

        val rootPath = destination.canonicalFile.toPath()
        val buffer = ByteArray(32 * 1024)
        var totalBytes = 0L
        var entries = 0

        BufferedInputStream(FileInputStream(archive)).use { fileInput ->
            XZCompressorInputStream(fileInput).use { xzInput ->
                TarArchiveInputStream(xzInput).use { tar ->
                    var entry = tar.nextTarEntry
                    while (entry != null) {
                        entries++
                        if (entries > MAX_ARCHIVE_ENTRIES) {
                            throw IOException("O arquivo contém demasiadas entradas.")
                        }

                        val safeName = safeEntryName(entry.name)
                        if (safeName.isNotEmpty()) {
                            val output = File(destination, safeName)
                            val outputPath = output.canonicalFile.toPath()
                            if (!outputPath.startsWith(rootPath)) {
                                throw IOException("Foi encontrado um caminho inválido no arquivo.")
                            }

                            when {
                                entry.isDirectory -> {
                                    if (!output.mkdirs() && !output.isDirectory) {
                                        throw IOException("Não foi possível criar uma pasta do runtime.")
                                    }
                                }

                                entry.isSymbolicLink -> {
                                    val target = File(output.parentFile, entry.linkName)
                                    val targetPath = target.canonicalFile.toPath()
                                    if (!targetPath.startsWith(rootPath)) {
                                        throw IOException("Link simbólico fora da pasta do runtime.")
                                    }
                                    output.parentFile?.mkdirs()
                                    if (output.exists()) output.delete()
                                    Os.symlink(entry.linkName, output.absolutePath)
                                }

                                entry.isLink -> {
                                    val targetName = safeEntryName(entry.linkName)
                                    val target = File(destination, targetName)
                                    if (!target.canonicalFile.toPath().startsWith(rootPath) || !target.exists()) {
                                        throw IOException("Link interno inválido no runtime.")
                                    }
                                    output.parentFile?.mkdirs()
                                    if (output.exists()) output.delete()
                                    Os.link(target.absolutePath, output.absolutePath)
                                }

                                entry.isFile -> {
                                    output.parentFile?.mkdirs()
                                    FileOutputStream(output).use { fileOutput ->
                                        while (true) {
                                            val count = tar.read(buffer)
                                            if (count < 0) break
                                            totalBytes += count
                                            if (totalBytes > MAX_UNPACKED_BYTES) {
                                                throw IOException("O runtime excede o limite de extração.")
                                            }
                                            fileOutput.write(buffer, 0, count)
                                        }
                                    }
                                    if ((entry.mode and 0x49) != 0) {
                                        output.setExecutable(true, false)
                                    }
                                }
                            }
                        }

                        entry = tar.nextTarEntry
                    }
                }
            }
        }
    }

    private fun safeEntryName(rawName: String): String {
        val slashed = rawName.replace('\\', '/')
        if (slashed.startsWith("/")) {
            throw IOException("O arquivo contém um caminho absoluto.")
        }
        val normalized = slashed.removePrefix("./")
        if (normalized.isBlank() || normalized == ".") return ""
        if (normalized.split('/').any { it == ".." }) {
            throw IOException("O arquivo contém um caminho inseguro.")
        }
        return normalized
    }
}
