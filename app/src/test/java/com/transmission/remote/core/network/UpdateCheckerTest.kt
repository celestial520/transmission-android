package com.transmission.remote.core.network

import com.transmission.remote.core.model.DownloadMirror
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

    @Test
    fun `isNewerVersion compares semantic versions accurately`() {
        assertTrue(UpdateChecker.isNewerVersion("v1.0.7", "1.0.6"))
        assertTrue(UpdateChecker.isNewerVersion("v1.1.0", "1.0.9"))
        assertTrue(UpdateChecker.isNewerVersion("v1.0.10", "1.0.9"))
        assertTrue(UpdateChecker.isNewerVersion("2.0.0", "1.9.9"))

        assertFalse(UpdateChecker.isNewerVersion("v1.0.6", "1.0.6"))
        assertFalse(UpdateChecker.isNewerVersion("1.0.5", "1.0.6"))
        assertFalse(UpdateChecker.isNewerVersion("v1.0.6-rc1", "1.0.6"))
    }

    @Test
    fun `parseReleaseJson selects release apk and detects update`() {
        val sampleJson = """
            {
              "tag_name": "v1.0.7",
              "name": "Transmission v1.0.7",
              "body": "新增关于页面与手动检查更新",
              "html_url": "https://github.com/celestial520/transmission-android/releases/tag/v1.0.7",
              "assets": [
                {
                  "name": "app-debug.apk",
                  "size": 18900000,
                  "browser_download_url": "https://example.com/app-debug.apk"
                },
                {
                  "name": "Transmission-release.apk",
                  "size": 2050000,
                  "browser_download_url": "https://example.com/Transmission-release.apk"
                }
              ]
            }
        """.trimIndent()

        val info = UpdateChecker.parseReleaseJson(sampleJson, "1.0.6")
        assertTrue(info.hasUpdate)
        assertEquals("v1.0.7", info.tagName)
        assertEquals("https://example.com/Transmission-release.apk", info.apkDownloadUrl)
        assertEquals(2050000L, info.apkSizeBytes)
    }

    @Test
    fun `download mirror includes all 8 routes and defaults to edgeOne`() {
        val githubUrl = "https://github.com/celestial520/transmission-android/releases/download/v1.0.12/Transmission-release.apk"
        val nonGithubUrl = "https://example.com/Transmission-release.apk"

        assertEquals(8, DownloadMirror.entries.size)
        assertEquals(DownloadMirror.GH_PROXY_EDGEONE, DownloadMirror.fromName(null))
        assertEquals(DownloadMirror.GH_PROXY_EDGEONE, DownloadMirror.fromName("UNKNOWN"))
        assertEquals(DownloadMirror.DIRECT, DownloadMirror.fromName(DownloadMirror.DIRECT.name))
        assertEquals(DownloadMirror.GH_PROXY, DownloadMirror.fromName(DownloadMirror.GH_PROXY.name))
        assertEquals(DownloadMirror.GH_PROXY_ORG, DownloadMirror.fromName(DownloadMirror.GH_PROXY_ORG.name))
        assertEquals(DownloadMirror.GH_PROXY_HK, DownloadMirror.fromName(DownloadMirror.GH_PROXY_HK.name))
        assertEquals(DownloadMirror.WGET_LA, DownloadMirror.fromName(DownloadMirror.WGET_LA.name))
        assertEquals(DownloadMirror.GHFILE_GEEKER, DownloadMirror.fromName(DownloadMirror.GHFILE_GEEKER.name))

        assertEquals(githubUrl, DownloadMirror.DIRECT.resolveUrl(githubUrl))
        assertEquals("https://ghfast.top/$githubUrl", DownloadMirror.GH_FAST.resolveUrl(githubUrl))
        assertEquals("https://gh-proxy.com/$githubUrl", DownloadMirror.GH_PROXY.resolveUrl(githubUrl))
        assertEquals("https://gh-proxy.org/$githubUrl", DownloadMirror.GH_PROXY_ORG.resolveUrl(githubUrl))
        assertEquals("https://hk.gh-proxy.com/$githubUrl", DownloadMirror.GH_PROXY_HK.resolveUrl(githubUrl))
        assertEquals("https://edgeone.gh-proxy.com/$githubUrl", DownloadMirror.GH_PROXY_EDGEONE.resolveUrl(githubUrl))
        assertEquals("https://wget.la/$githubUrl", DownloadMirror.WGET_LA.resolveUrl(githubUrl))
        assertEquals("https://ghfile.geekertao.top/$githubUrl", DownloadMirror.GHFILE_GEEKER.resolveUrl(githubUrl))
        assertEquals(nonGithubUrl, DownloadMirror.GH_PROXY_EDGEONE.resolveUrl(nonGithubUrl))
    }
}
