package com.perio.domain.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateVersionComparatorTest {

    private val validSha = "a1b2c3d4e5f60718293a4b5c6d7e8f90a1b2c3d4e5f60718293a4b5c6d7e8f90"

    @Test
    fun `extractVersionFromApkFilename parses version from apk names and ignores non-apks`() {
        assertEquals(SemanticVersion(1, 2, 0), UpdateVersionComparator.extractVersionFromApkFilename("perio-v1.2.0.apk"))
        assertEquals(SemanticVersion(1, 10, 3), UpdateVersionComparator.extractVersionFromApkFilename("perio-1.10.3.apk"))
        assertEquals(SemanticVersion(2, 0, 0), UpdateVersionComparator.extractVersionFromApkFilename("Perio_v2.0.apk"))

        assertNull(UpdateVersionComparator.extractVersionFromApkFilename("perio-v1.2.0.apk.sha256"))
        assertNull(UpdateVersionComparator.extractVersionFromApkFilename("README.md"))
        assertNull(UpdateVersionComparator.extractVersionFromApkFilename("perio-release.apk"))
    }

    @Test
    fun `isVersionNewer compares semantic versions numerically`() {
        assertTrue(UpdateVersionComparator.isVersionNewer("1.0.0", "1.0.1"))
        assertTrue(UpdateVersionComparator.isVersionNewer("1.0.0", "1.1.0"))
        assertTrue(UpdateVersionComparator.isVersionNewer("1.2.0", "1.10.0"))
        assertTrue(UpdateVersionComparator.isVersionNewer("1.9.9", "2.0.0"))
        assertTrue(UpdateVersionComparator.isVersionNewer("1.0.0-debug", "1.0.1"))

        assertFalse(UpdateVersionComparator.isVersionNewer("1.2.0", "1.2.0"))
        assertFalse(UpdateVersionComparator.isVersionNewer("1.2.0", "1.1.9"))
        assertFalse(UpdateVersionComparator.isVersionNewer("2.0.0", "1.9.9"))
    }

    @Test
    fun `findLatestUpdateFromFiles picks highest newer apk and matches optional sha256`() {
        val files = listOf(
            ReleaseFileEntry("README.md", "https://raw.githubusercontent.com/Cooreo/Perio/main/releases/README.md"),
            ReleaseFileEntry("perio-v1.0.0.apk", "https://raw.githubusercontent.com/Cooreo/Perio/main/releases/perio-v1.0.0.apk"),
            ReleaseFileEntry("perio-v1.2.0.apk", "https://raw.githubusercontent.com/Cooreo/Perio/main/releases/perio-v1.2.0.apk"),
            ReleaseFileEntry("perio-v1.10.0.apk", "https://raw.githubusercontent.com/Cooreo/Perio/main/releases/perio-v1.10.0.apk"),
            ReleaseFileEntry("perio-v1.10.0.apk.sha256", "https://raw.githubusercontent.com/Cooreo/Perio/main/releases/perio-v1.10.0.apk.sha256"),
        )

        val update = UpdateVersionComparator.findLatestUpdateFromFiles("1.2.0", files)
        assertNotNull(update)
        assertEquals("1.10.0", update!!.versionName)
        assertEquals("perio-v1.10.0.apk", update.fileName)
        assertEquals("https://raw.githubusercontent.com/Cooreo/Perio/main/releases/perio-v1.10.0.apk", update.downloadUrl)
        assertEquals("https://raw.githubusercontent.com/Cooreo/Perio/main/releases/perio-v1.10.0.apk.sha256", update.sha256Url)

        // Already on latest -> null
        assertNull(UpdateVersionComparator.findLatestUpdateFromFiles("1.10.0", files))
        assertNull(UpdateVersionComparator.findLatestUpdateFromFiles("2.0.0", files))
    }

    @Test
    fun `findLatestUpdateFromFiles ignores insecure non-https download URLs`() {
        val files = listOf(
            ReleaseFileEntry("perio-v2.0.0.apk", "http://example.com/perio-v2.0.0.apk"),
        )
        assertNull(UpdateVersionComparator.findLatestUpdateFromFiles("1.0.0", files))
    }

    @Test
    fun `parseGitHubContentsJson parses real GitHub API array with nested objects`() {
        val json = """
            [
              {
                "name": "README.md",
                "path": "releases/README.md",
                "type": "file",
                "download_url": "https://raw.githubusercontent.com/Cooreo/Perio/main/releases/README.md",
                "_links": {
                  "self": "https://api.github.com/repos/Cooreo/Perio/contents/releases/README.md"
                }
              },
              {
                "name": "perio-v1.3.0.apk",
                "path": "releases/perio-v1.3.0.apk",
                "type": "file",
                "download_url": "https://raw.githubusercontent.com/Cooreo/Perio/main/releases/perio-v1.3.0.apk",
                "_links": {
                  "self": "https://api.github.com/repos/Cooreo/Perio/contents/releases/perio-v1.3.0.apk"
                }
              }
            ]
        """.trimIndent()

        val entries = UpdateVersionComparator.parseGitHubContentsJson(json)
        assertEquals(2, entries.size)
        assertEquals("perio-v1.3.0.apk", entries[1].name)

        val update = UpdateVersionComparator.findLatestUpdateFromFiles("1.0.0", entries)
        assertNotNull(update)
        assertEquals("1.3.0", update!!.versionName)
    }

    @Test
    fun `daily update check throttle permits at most once per day`() {
        assertTrue(UpdateVersionComparator.shouldCheckForUpdate(null, 20000L))
        assertFalse(UpdateVersionComparator.shouldCheckForUpdate(20000L, 20000L))
        assertFalse(UpdateVersionComparator.shouldCheckForUpdate(20001L, 20000L))
        assertTrue(UpdateVersionComparator.shouldCheckForUpdate(19999L, 20000L))
    }

    @Test
    fun `checksum extraction and verification handle sha256sum output and mismatches`() {
        val extracted = UpdateVersionComparator.extractSha256Hex("$validSha  perio-v1.1.0.apk\n")
        assertEquals(validSha, extracted)
        assertTrue(UpdateVersionComparator.isChecksumValid(validSha.uppercase(), extracted!!))

        val differentSha = "0" + validSha.substring(1)
        assertFalse(UpdateVersionComparator.isChecksumValid(differentSha, extracted))
        assertNull(UpdateVersionComparator.extractSha256Hex("not-a-hash"))
    }
}
