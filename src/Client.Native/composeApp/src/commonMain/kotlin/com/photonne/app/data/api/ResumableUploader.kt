package com.photonne.app.data.api

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.io.Source
import kotlinx.serialization.Serializable

/** The file about to be sent in chunks (`POST /api/assets/uploads`, server 2.18+). */
@Serializable
internal data class CreateResumableUploadRequest(
    val fileName: String,
    val size: Long,
    val destination: String? = null,
    val deviceName: String? = null,
    val fileModifiedAt: String? = null,
    val fileCreatedAt: String? = null
)

/** A resumable upload on the server: how much of the file it has. */
@Serializable
internal data class ResumableUploadSession(
    val uploadId: String,
    val fileName: String = "",
    val size: Long = 0,
    val received: Long = 0,
    val maxChunkBytes: Int = 0
)

/** What the server answered to a chunk, or to completing the upload. */
internal sealed interface ResumableAnswer {
    /** Appended, or not where its copy ends: [received] is where to go on from. */
    data class At(val received: Long) : ResumableAnswer

    /** Completed: the asset, as the single-request upload answers it. */
    data class Done(val response: UploadAssetResponse) : ResumableAnswer

    /** The session isn't there any more (expired, or the server lost its temp folder). */
    data object Gone : ResumableAnswer
}

/** The calls behind a resumable upload, injected so [ResumableUploader] can be tested. */
internal interface ResumableTransport {
    /** Opens a session; null when the server has no resumable uploads (older than 2.18). */
    suspend fun open(request: CreateResumableUploadRequest): ResumableUploadSession?

    /** The session's state; null when it is gone. */
    suspend fun status(uploadId: String): ResumableUploadSession?

    suspend fun send(uploadId: String, offset: Long, bytes: ByteArray, onSent: (Long) -> Unit): ResumableAnswer

    suspend fun complete(uploadId: String): ResumableAnswer
}

/**
 * Sends a big file in chunks, each at the offset the server says it has, so
 * a dropped connection costs only the chunk in flight: the chunk is retried a
 * few times, waiting a second, two, four… between tries, and a later attempt
 * at the same file (a new [Source], same key) picks the session up where it
 * stopped, skipping what the server already has. Memory stays at one chunk.
 */
internal class ResumableUploader(
    private val transport: ResumableTransport,
    private val chunkBytes: Int = CHUNK_BYTES,
    private val retries: Int = CHUNK_RETRIES,
    private val wait: suspend (Long) -> Unit = { delay(it) }
) {
    private val sessions = mutableMapOf<String, String>()
    private val lock = Mutex()

    /**
     * Uploads [source] ([request].size bytes). Null when the server has no
     * resumable uploads: nothing was read from [source], so the caller can
     * still send it in one request.
     */
    suspend fun upload(
        key: String,
        request: CreateResumableUploadRequest,
        source: Source,
        onProgress: ((sent: Long, total: Long) -> Unit)?
    ): UploadAssetResponse? {
        val size = request.size
        var uploadId = lock.withLock { sessions[key] }
        var received = 0L
        if (uploadId != null) {
            val known = transport.status(uploadId)
            if (known == null) {
                forget(key)
                uploadId = null
            } else {
                received = known.received
            }
        }
        if (uploadId == null) {
            val opened = transport.open(request) ?: return null
            uploadId = opened.uploadId
            received = opened.received
            lock.withLock { sessions[key] = opened.uploadId }
        }
        val id = uploadId

        if (received > 0) source.skip(received)
        onProgress?.invoke(received, size)

        val buffer = ByteArray(minOf(chunkBytes.toLong(), size).toInt().coerceAtLeast(1))
        while (received < size) {
            val start = received
            val length = minOf(chunkBytes.toLong(), size - start).toInt()
            source.readChunk(buffer, length)
            var failures = 0
            while (received < start + length) {
                val from = (received - start).toInt()
                val sentBefore = received
                val answer = try {
                    transport.send(id, received, buffer.copyOfRange(from, length)) { sent ->
                        onProgress?.invoke(sentBefore + sent, size)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    if (!e.isRetryable() || ++failures > retries) throw e
                    wait(1000L shl (failures - 1))
                    transport.statusOrNull(id)?.let { received = it.received }
                    if (received < start || received > start + length) lost(key)
                    continue
                }
                when (answer) {
                    is ResumableAnswer.At -> {
                        received = answer.received
                        failures = 0
                        if (received < start || received > start + length) lost(key)
                    }
                    ResumableAnswer.Gone -> lost(key)
                    is ResumableAnswer.Done -> error("A chunk can't complete the upload")
                }
                onProgress?.invoke(received, size)
            }
        }

        var failures = 0
        while (true) {
            val answer = try {
                transport.complete(id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                if (!e.isRetryable() || ++failures > retries) throw e
                wait(1000L shl (failures - 1))
                continue
            }
            when (answer) {
                is ResumableAnswer.Done -> {
                    forget(key)
                    return answer.response
                }
                // Short of the size after all: only a new attempt can send it again.
                is ResumableAnswer.At, ResumableAnswer.Gone -> lost(key)
            }
        }
    }

    /** Forgets the session of [key], so the next attempt opens a new one. */
    private suspend fun forget(key: String) {
        lock.withLock { sessions.remove(key) }
    }

    private suspend fun lost(key: String): Nothing {
        forget(key)
        throw PhotonneApiException(404, "La subida se ha perdido en el servidor; se volverá a enviar desde el principio")
    }

    private suspend fun ResumableTransport.statusOrNull(uploadId: String): ResumableUploadSession? =
        try {
            status(uploadId)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            null
        }

    companion object {
        /** Files from this size go in chunks; smaller ones in one request, as always. */
        const val RESUMABLE_FROM: Long = 16L * 1024 * 1024

        /** What each chunk carries: small enough for any proxy's body limit. */
        const val CHUNK_BYTES: Int = 8 * 1024 * 1024

        /** Retries of a chunk after a dropped connection. */
        const val CHUNK_RETRIES: Int = 5

        /** No answer, a timeout or the server falling over: worth trying again. */
        internal fun Throwable.isRetryable(): Boolean =
            this !is PhotonneApiException || status >= 500

        /** Fills [buffer] with exactly [length] bytes; the file can't be shorter than it said. */
        private fun Source.readChunk(buffer: ByteArray, length: Int) {
            var filled = 0
            while (filled < length) {
                val read = readAtMostTo(buffer, filled, length)
                if (read == -1) throw IllegalStateException("The file ended before its size")
                filled += read
            }
        }
    }
}
