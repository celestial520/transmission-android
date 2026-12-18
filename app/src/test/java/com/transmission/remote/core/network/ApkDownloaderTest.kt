package com.transmission.remote.core.network

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import kotlin.io.path.createTempDirectory

class ApkDownloaderTest {

    private lateinit var mockServer: MockWebServer
    private lateinit var tempDir: File

    @Before
    fun setUp() {
        mockServer = MockWebServer()
        mockServer.start()
        tempDir = createTempDirectory("apk_dl_test").toFile()
    }

    @After
    fun tearDown() {
        mockServer.shutdown()
        tempDir.deleteRecursively()
    }

    @Test
    fun `download streams bytes with progress and writes complete file`() = runTest {
        val payload = ByteArray(40 * 1024) { (it % 127).toByte() }
        mockServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(okio.Buffer().write(payload))
                .addHeader("Content-Length", payload.size)
        )

        val events = ApkDownloader.download(
            url = mockServer.url("/Transmission-release.apk").toString(),
            targetDir = tempDir,
            fileName = "test.apk"
        ).toList()

        val progressEvents = events.filterIsInstance<ApkDownloadEvent.Progress>()
        assertTrue(progressEvents.isNotEmpty())
        assertEquals(1f, progressEvents.last().fraction, 0.0001f)

        val completed = events.filterIsInstance<ApkDownloadEvent.Completed>().single()
        assertTrue(completed.file.exists())
        assertEquals(payload.size.toLong(), completed.file.length())
    }

    @Test
    fun `download fails and cleans part file when size mismatches expectedSizeBytes`() = runTest {
        val truncatedPayload = ByteArray(512) { 1 }
        mockServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(okio.Buffer().write(truncatedPayload))
        )

        val events = ApkDownloader.download(
            url = mockServer.url("/Transmission-release.apk").toString(),
            targetDir = tempDir,
            fileName = "broken.apk",
            expectedSizeBytes = 2048L
        ).toList()

        val failed = events.filterIsInstance<ApkDownloadEvent.Failed>()
        assertTrue(failed.isNotEmpty())
        assertTrue(events.filterIsInstance<ApkDownloadEvent.Completed>().isEmpty())
        assertFalse(File(tempDir, "broken.apk").exists())
        assertFalse(File(tempDir, "broken.apk.part").exists())
    }

    @Test
    fun `preserves previous apk when new download fails`() = runTest {
        val existing = File(tempDir, "keep.apk").apply { writeBytes(ByteArray(128) { 7 }) }
        mockServer.enqueue(MockResponse().setResponseCode(500))

        val events = ApkDownloader.download(
            url = mockServer.url("/Transmission-release.apk").toString(),
            targetDir = tempDir,
            fileName = "keep.apk"
        ).toList()

        assertTrue(events.filterIsInstance<ApkDownloadEvent.Failed>().isNotEmpty())
        assertTrue(existing.exists())
        assertEquals(128L, existing.length())
    }
}
