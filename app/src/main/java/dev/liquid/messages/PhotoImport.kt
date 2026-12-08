package dev.liquid.messages

import java.io.Closeable
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.nio.file.Files

/**
 * Purpose: own a unique private photo until a local message accepts its completed contents.
 * Invocation: MessagesApp.importPhoto, using the existing Camera or picker encoder on IO.
 * Contract: createDirectories tolerates simultaneous first imports; createTempFile reserves a
 * distinct name in the private photos directory. A false
 * encoder result or stream failure is not success. The caller retains this owner outside
 * withContext so prompt cancellation cannot orphan an otherwise completed result. close deletes
 * only this operation's unpublished file; accepted photos and all pre-existing files survive.
 * This adds no cold-launch recovery or power-loss durability guarantee. No directory sweep occurs.
 * Visual: original JPEG quality, copied bytes, decoder, crop and error-dialog design are retained.
 * Verification: JVM tests exercise false/throwing writers, concurrent imports and acceptance.
 */
internal class PhotoImport(private val directory: File, private val suffix: String) : Closeable {
    @Volatile private var file: File? = null
    var accepted: Boolean = false
        private set

    fun write(writer: (OutputStream) -> Boolean): String {
        check(file == null) { "A photo import can only write once" }
        Files.createDirectories(directory.toPath())
        val target = File.createTempFile("photo-", suffix, directory)
        file = target
        target.outputStream().use { output ->
            if (!writer(output)) throw IOException("Photo encoder failed")
        }
        return target.absolutePath
    }

    fun accept() {
        check(file != null) { "No completed photo to accept" }
        accepted = true
    }

    override fun close() {
        if (!accepted) file?.let { Files.deleteIfExists(it.toPath()) }
    }
}
