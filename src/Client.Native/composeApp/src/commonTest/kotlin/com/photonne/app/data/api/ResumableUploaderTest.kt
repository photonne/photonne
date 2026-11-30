package com.photonne.app.data.api

import kotlinx.coroutines.test.runTest
import kotlinx.io.Buffer
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * A server holding the bytes of one resumable upload: chunks append at the
 * offset it has (a wrong one answers where it is), and [dropNext] chunk
 * requests are lost before reaching it, as with a cut connection.
 */
private class FakeServer(val size: Long, var dropNext: Int = 0, val supported: Boolean = true) : ResumableTransport {
    val received = mutableListOf<Byte>()
    val offsets = mutableListOf<Long>()
    var opens = 0
    var gone = false

    override suspend fun open(request: CreateResumableUploadRequest): ResumableUploadSession? {
        if (!supported) return null
        opens++
        return ResumableUploadSession("up-$opens", request.fileName, request.size, 0)
    }

    override suspend fun status(uploadId: String) =
        if (gone) null else ResumableUploadSession(uploadId, size = size, received = received.size.toLong())

    override suspend fun send(uploadId: String, offset: Long, bytes: ByteArray, onSent: (Long) -> Unit): ResumableAnswer {
        if (gone) return ResumableAnswer.Gone
        if (dropNext > 0) {
            dropNext--
            throw IOException("connection reset")
        }
        if (offset != received.size.toLong()) return ResumableAnswer.At(received.size.toLong())
        offsets += offset
        received += bytes.toList()
        onSent(bytes.size.toLong())
        return ResumableAnswer.At(received.size.toLong())
    }

    override suspend fun complete(uploadId: String): ResumableAnswer =
        if (received.size.toLong() == size)
            ResumableAnswer.Done(UploadAssetResponse("Asset uploaded successfully", "asset-1"))
        else ResumableAnswer.At(received.size.toLong())
}

class ResumableUploaderTest {
    private val file = ByteArray(25) { it.toByte() }

    private fun request() = CreateResumableUploadRequest(fileName = "clip.mp4", size = file.size.toLong())
    private fun source() = Buffer().apply { write(file) }

    private fun uploader(server: ResumableTransport, waits: MutableList<Long> = mutableListOf()) =
        ResumableUploader(server, chunkBytes = 10, retries = 3, wait = { waits += it })

    @Test
    fun sendsTheFileChunkByChunk_andCompletesIt() = runTest {
        val server = FakeServer(file.size.toLong())
        val progress = mutableListOf<Long>()

        val response = uploader(server).upload("k", request(), source()) { sent, _ -> progress += sent }

        assertEquals("asset-1", response?.assetId)
        assertEquals(listOf(0L, 10L, 20L), server.offsets)
        assertContentEquals(file, server.received.toByteArray())
        assertEquals(25L, progress.last())
    }

    @Test
    fun retriesAChunkWhoseConnectionDropped() = runTest {
        val server = FakeServer(file.size.toLong(), dropNext = 2)
        val waits = mutableListOf<Long>()

        val response = uploader(server, waits).upload("k", request(), source(), null)

        assertEquals("asset-1", response?.assetId)
        assertEquals(listOf(1000L, 2000L), waits)
        assertContentEquals(file, server.received.toByteArray())
    }

    @Test
    fun givesUp_andTheNextAttemptResumesTheSameSession() = runTest {
        val server = FakeServer(file.size.toLong())
        // The first chunk goes; then the connection is gone for longer than the retries.
        val flaky = object : ResumableTransport by server {
            var calls = 0
            override suspend fun send(uploadId: String, offset: Long, bytes: ByteArray, onSent: (Long) -> Unit): ResumableAnswer {
                calls++
                if (calls in 2..5) throw IOException("offline")
                return server.send(uploadId, offset, bytes, onSent)
            }
        }
        val uploader = ResumableUploader(flaky, chunkBytes = 10, retries = 3, wait = {})

        assertFailsWith<IOException> { uploader.upload("k", request(), source(), null) }
        assertEquals(10, server.received.size)

        // A new attempt, with a fresh source: the same session, from byte 10.
        val response = uploader.upload("k", request(), source(), null)

        assertEquals("asset-1", response?.assetId)
        assertEquals(1, server.opens)
        assertEquals(listOf(0L, 10L, 20L), server.offsets)
        assertContentEquals(file, server.received.toByteArray())
    }

    @Test
    fun aChunkThatArrivedButWhoseAnswerWasLost_isNotSentTwice() = runTest {
        val server = FakeServer(file.size.toLong())
        var first = true
        val lossy = object : ResumableTransport by server {
            override suspend fun send(uploadId: String, offset: Long, bytes: ByteArray, onSent: (Long) -> Unit): ResumableAnswer {
                val answer = server.send(uploadId, offset, bytes, onSent)
                if (first) {
                    first = false
                    throw IOException("answer lost")
                }
                return answer
            }
        }

        val response = ResumableUploader(lossy, chunkBytes = 10, retries = 3, wait = {})
            .upload("k", request(), source(), null)

        assertEquals("asset-1", response?.assetId)
        assertEquals(listOf(0L, 10L, 20L), server.offsets)
        assertContentEquals(file, server.received.toByteArray())
    }

    @Test
    fun anOlderServer_getsNothingRead_soTheCallerCanSendItTheOldWay() = runTest {
        val source = source()

        val response = uploader(FakeServer(file.size.toLong(), supported = false)).upload("k", request(), source, null)

        assertNull(response)
        assertEquals(file.size.toLong(), source.size)
    }

    @Test
    fun aRefusalIsNotRetried() = runTest {
        val refusing = object : ResumableTransport by FakeServer(file.size.toLong()) {
            override suspend fun send(uploadId: String, offset: Long, bytes: ByteArray, onSent: (Long) -> Unit): ResumableAnswer =
                throw PhotonneApiException(409, "Has alcanzado el límite de almacenamiento asignado.")
        }
        val waits = mutableListOf<Long>()

        assertFailsWith<PhotonneApiException> {
            ResumableUploader(refusing, chunkBytes = 10, retries = 3, wait = { waits += it })
                .upload("k", request(), source(), null)
        }
        assertTrue(waits.isEmpty())
    }

    @Test
    fun aSessionGoneMidway_failsSoTheNextAttemptStartsOver() = runTest {
        val server = FakeServer(file.size.toLong())
        val vanishing = object : ResumableTransport by server {
            override suspend fun send(uploadId: String, offset: Long, bytes: ByteArray, onSent: (Long) -> Unit): ResumableAnswer {
                if (offset > 0) server.gone = true
                return server.send(uploadId, offset, bytes, onSent)
            }
        }
        val uploader = ResumableUploader(vanishing, chunkBytes = 10, retries = 3, wait = {})

        assertFailsWith<PhotonneApiException> { uploader.upload("k", request(), source(), null) }
        server.gone = false
        server.received.clear()
        server.offsets.clear()

        // Not resumed against a session that isn't there: a new one is opened.
        val retry = ResumableUploader(server, chunkBytes = 10, retries = 3, wait = {})
            .upload("k", request(), source(), null)
        assertEquals("asset-1", retry?.assetId)
    }
}
