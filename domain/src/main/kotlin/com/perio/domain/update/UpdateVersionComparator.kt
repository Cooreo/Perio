package com.perio.domain.update

/**
 * Comparable semantic version extracted from an app versionName or APK filename
 * such as `perio-v1.2.0.apk`.
 */
data class SemanticVersion(
    val major: Int,
    val minor: Int,
    val patch: Int = 0,
) : Comparable<SemanticVersion> {

    override fun compareTo(other: SemanticVersion): Int {
        if (major != other.major) return major.compareTo(other.major)
        if (minor != other.minor) return minor.compareTo(other.minor)
        return patch.compareTo(other.patch)
    }

    override fun toString(): String = "$major.$minor.$patch"
}

/**
 * A file entry returned by the GitHub Contents API for the `releases/` directory.
 */
data class ReleaseFileEntry(
    val name: String,
    val downloadUrl: String,
)

/**
 * Resolved update candidate discovered from the repository's `releases/` folder.
 */
data class UpdateInfo(
    val versionName: String,
    val fileName: String,
    val downloadUrl: String,
    val sha256Url: String? = null,
    val releaseNotes: String = "",
)

/**
 * Pure Kotlin filename version extractor, semantic version comparator, daily throttle,
 * SHA-256 verifier, and GitHub Contents API parser.
 */
object UpdateVersionComparator {

    private val SHA256_REGEX = Regex("^[0-9a-fA-F]{64}$")
    private val SEMVER_REGEX = Regex("""(?:^|[^0-9])v?(\d+)\.(\d+)(?:\.(\d+))?(?:[^0-9]|$)""")

    /**
     * Parses a version string such as `"1.2.0"`, `"v1.2.0"`, or `"1.0.0-debug"`.
     */
    fun parseSemanticVersion(raw: String): SemanticVersion? {
        val match = SEMVER_REGEX.find(raw.trim()) ?: return null
        val major = match.groupValues[1].toIntOrNull() ?: return null
        val minor = match.groupValues[2].toIntOrNull() ?: return null
        val patch = match.groupValues[3].takeIf { it.isNotEmpty() }?.toIntOrNull() ?: 0
        return SemanticVersion(major, minor, patch)
    }

    /**
     * Extracts a [SemanticVersion] from an APK filename (e.g. `perio-v1.2.0.apk`).
     * Returns null for non-APK files such as `README.md` or `perio-v1.2.0.apk.sha256`.
     */
    fun extractVersionFromApkFilename(filename: String): SemanticVersion? {
        val trimmed = filename.trim()
        if (!trimmed.endsWith(".apk", ignoreCase = true)) return null
        val stem = trimmed.substring(0, trimmed.length - 4)
        return parseSemanticVersion(stem)
    }

    /**
     * Returns true when [candidateVersion] is strictly newer than [currentVersion].
     */
    fun isVersionNewer(currentVersion: String, candidateVersion: String): Boolean {
        val current = parseSemanticVersion(currentVersion) ?: return false
        val candidate = parseSemanticVersion(candidateVersion) ?: return false
        return candidate > current
    }

    /**
     * Scans the files in the repository's `releases/` folder and returns the newest APK
     * whose filename version is strictly newer than [currentVersionName], or null if up to date.
     */
    fun findLatestUpdateFromFiles(
        currentVersionName: String,
        files: List<ReleaseFileEntry>,
    ): UpdateInfo? {
        val current = parseSemanticVersion(currentVersionName) ?: return null

        val shaByApkName = files
            .filter {
                it.name.endsWith(".apk.sha256", ignoreCase = true) &&
                    it.downloadUrl.startsWith("https://", ignoreCase = true)
            }
            .associate { entry ->
                entry.name.removeSuffix(".sha256").lowercase() to entry.downloadUrl
            }

        var bestVersion: SemanticVersion? = null
        var bestEntry: ReleaseFileEntry? = null

        for (file in files) {
            if (!file.downloadUrl.startsWith("https://", ignoreCase = true)) continue
            val version = extractVersionFromApkFilename(file.name) ?: continue
            if (version > current && (bestVersion == null || version > bestVersion)) {
                bestVersion = version
                bestEntry = file
            }
        }

        val winnerVersion = bestVersion ?: return null
        val winnerFile = bestEntry ?: return null

        return UpdateInfo(
            versionName = winnerVersion.toString(),
            fileName = winnerFile.name,
            downloadUrl = winnerFile.downloadUrl,
            sha256Url = shaByApkName[winnerFile.name.lowercase()],
            releaseNotes = "Version $winnerVersion (${winnerFile.name}) is ready to install.",
        )
    }

    /**
     * Enforces at-most-once-per-day automatic launch checks.
     */
    fun shouldCheckForUpdate(lastCheckedEpochDay: Long?, todayEpochDay: Long): Boolean {
        if (lastCheckedEpochDay == null) return true
        return todayEpochDay > lastCheckedEpochDay
    }

    /**
     * Parses a `.sha256` file body (either raw 64-hex hash or `sha256sum` output `"<hex>  <filename>"`).
     */
    fun extractSha256Hex(rawChecksumText: String): String? {
        val token = rawChecksumText.trim().split(Regex("\\s+")).firstOrNull() ?: return null
        return if (SHA256_REGEX.matches(token)) token.lowercase() else null
    }

    /**
     * Constant-time-style case-insensitive SHA-256 hex digest comparison.
     */
    fun isChecksumValid(actualHex: String, expectedHex: String): Boolean {
        val a = actualHex.trim().lowercase()
        val b = expectedHex.trim().lowercase()
        if (!SHA256_REGEX.matches(a) || !SHA256_REGEX.matches(b)) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].code xor b[i].code)
        }
        return diff == 0
    }

    /**
     * Parses the JSON array returned by `GET /repos/{owner}/{repo}/contents/releases`
     * without external JSON libraries so `:domain` stays dependency-free.
     */
    fun parseGitHubContentsJson(rawJson: String): List<ReleaseFileEntry> {
        val trimmed = rawJson.trim()
        if (!trimmed.startsWith("[") || !trimmed.endsWith("]")) return emptyList()

        val objects = splitTopLevelJsonObjects(trimmed)
        return objects.mapNotNull { obj ->
            val type = extractStringField(obj, "type")
            if (type != null && type != "file") return@mapNotNull null
            val name = extractStringField(obj, "name") ?: return@mapNotNull null
            val downloadUrl = extractStringField(obj, "download_url") ?: return@mapNotNull null
            ReleaseFileEntry(name = name, downloadUrl = downloadUrl)
        }
    }

    private fun splitTopLevelJsonObjects(arrayJson: String): List<String> {
        val result = mutableListOf<String>()
        var depth = 0
        var inString = false
        var escaped = false
        var objStart = -1

        for (i in arrayJson.indices) {
            val ch = arrayJson[i]
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inString = false
                }
                continue
            }
            when (ch) {
                '"' -> inString = true
                '{' -> {
                    if (depth == 0) objStart = i
                    depth++
                }
                '}' -> {
                    depth--
                    if (depth == 0 && objStart >= 0) {
                        result.add(arrayJson.substring(objStart, i + 1))
                        objStart = -1
                    }
                }
            }
        }
        return result
    }

    private fun extractStringField(json: String, key: String): String? {
        val keyPattern = Regex("\"${Regex.escape(key)}\"\\s*:\\s*\"")
        val match = keyPattern.find(json) ?: return null
        var i = match.range.last + 1
        val sb = StringBuilder()
        while (i < json.length) {
            val ch = json[i]
            when (ch) {
                '\\' -> {
                    if (i + 1 >= json.length) return null
                    when (val next = json[i + 1]) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (i + 5 >= json.length) return null
                            val hex = json.substring(i + 2, i + 6)
                            val codePoint = hex.toIntOrNull(16) ?: return null
                            sb.append(codePoint.toChar())
                            i += 4
                        }
                        else -> sb.append(next)
                    }
                    i += 2
                }
                '"' -> return sb.toString()
                else -> {
                    sb.append(ch)
                    i++
                }
            }
        }
        return null
    }
}
