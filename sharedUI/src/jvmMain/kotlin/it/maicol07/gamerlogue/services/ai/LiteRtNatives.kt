package it.maicol07.gamerlogue.services.ai

import com.google.ai.edge.litertlm.Engine
import it.maicol07.gamerlogue.BuildConfig
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.zip.ZipFile

/** The native code LiteRT-LM runs on, kept under [directory]. */
internal class LiteRtNatives(private val downloader: FileDownloader, private val directory: File) {
    private val downloadLock = Mutex()
    private var loaded = false

    /** The library's resource for this OS and architecture; null where it ships none (Intel Macs). */
    private val resource = "$RESOURCE_ROOT/$platform/$libraryName".takeIf { classLoader.getResource(it) != null }

    val isSupported: Boolean get() = resource != null

    /** Downloads what the GPU needs beyond the library: on Windows, Microsoft's shader compiler. */
    suspend fun download() {
        if (!isWindows || shaderCompiler.exists()) return
        downloadLock.withLock {
            if (shaderCompiler.exists()) return
            val archive = File(directory, "dxc.zip")
            downloader.download(SHADER_COMPILER_ARCHIVE, archive, onProgress = {})
            ZipFile(archive).use { zip ->
                val entry = zip.getEntry(SHADER_COMPILER_ENTRY) ?: throw IOException("$SHADER_COMPILER_ENTRY isn't in the archive")
                zip.getInputStream(entry).use { it.copyTo(shaderCompiler) }
            }
            Files.delete(archive.toPath())
        }
    }

    /**
     * Loads the native code before LiteRT-LM does: its own loader extracts the library to a new temporary folder at
     * every start, which Windows can't delete while the library is in use, leaving 60 MB behind each time.
     */
    @Synchronized
    fun load() {
        if (loaded) return
        // Looked up by name when the GPU starts: found because it is already loaded, wherever it is on the disk.
        if (isWindows && shaderCompiler.exists()) System.load(shaderCompiler.absolutePath)
        val library = File(directory, "litertlm-${BuildConfig.LITERTLM_VERSION}/$libraryName")
        if (!library.exists()) {
            checkNotNull(classLoader.getResourceAsStream(checkNotNull(resource))).use { it.copyTo(library) }
        }
        System.load(library.absolutePath)
        loaded = true
    }

    private val shaderCompiler = File(directory, "dxc/dxcompiler.dll")

    /** Through a temporary name, so a file that exists is always whole. */
    private fun java.io.InputStream.copyTo(target: File) {
        Files.createDirectories(target.parentFile.toPath())
        val partial = File(target.path + ".tmp").toPath()
        Files.copy(this, partial, StandardCopyOption.REPLACE_EXISTING)
        Files.move(partial, target.toPath(), StandardCopyOption.REPLACE_EXISTING)
    }

    private companion object {
        const val RESOURCE_ROOT = "com/google/ai/edge/litertlm/jni"

        val classLoader: ClassLoader = Engine::class.java.classLoader

        val osName = System.getProperty("os.name").lowercase()
        val isWindows = osName.startsWith("windows")

        /** Named as in the library's jar. */
        val platform = run {
            val os = when {
                isWindows -> "windows"
                osName.startsWith("mac") -> "darwin"
                else -> "linux"
            }
            val arch = System.getProperty("os.arch").lowercase().let { if (it == "amd64") "x86_64" else it }
            "$os-$arch"
        }
        val libraryName = if (isWindows) "litertlm_jni.dll" else "liblitertlm_jni.so"

        // Downloaded from Microsoft with the first model rather than shipped: only the GPU on Windows needs it.
        val SHADER_COMPILER_ARCHIVE = RemoteFile(
            url = "https://github.com/microsoft/DirectXShaderCompiler/releases/download/v1.10.2611/dxc_2026_11_26.zip",
            size = 32_522_444,
            sha256 = "c3a3a2ae487b80907671eb2b141749a875fe316f50de228d1bf20eb96374f113",
        )

        /** The archive separates its folders with backslashes, against the zip format. */
        const val SHADER_COMPILER_ENTRY = """bin\x64\dxcompiler.dll"""
    }
}
