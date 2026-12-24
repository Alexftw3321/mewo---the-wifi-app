package com.example.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

data class AppUpdateRelease(
    val tagName: String,
    val versionCode: Int,
    val title: String,
    val notes: String,
    val downloadUrl: String,
    val releasePageUrl: String
)

sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data class UpToDate(val currentVersionCode: Int, val latestTag: String? = null) : UpdateCheckState
    data class UpdateAvailable(val release: AppUpdateRelease) : UpdateCheckState
    data object NoRepoConfigured : UpdateCheckState
    data class Error(val message: String) : UpdateCheckState
}

object AppUpdateParser {
    private val REPO_SEGMENT_REGEX = Regex("^[A-Za-z0-9._-]+$")
    private val TAG_VERSION_REGEX = Regex("^(?:[A-Za-z0-9_-]*?[vV])?(\\d+)(?:\\.\\d+)*$")

    fun normalizeRepo(raw: String): String? {
        var cleaned = raw.trim()
        if (cleaned.isEmpty()) return null

        cleaned = cleaned
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removePrefix("www.github.com/")
            .removePrefix("github.com/")
            .removeSuffix(".git")
            .trim('/')

        val parts = cleaned.split('/').filter { it.isNotBlank() }
        if (parts.size < 2) return null
        val owner = parts[0]
        val repo = parts[1]
        if (!REPO_SEGMENT_REGEX.matches(owner) || !REPO_SEGMENT_REGEX.matches(repo)) {
            return null
        }
        return "$owner/$repo"
    }

    fun parseVersionCodeFromTag(tag: String): Int? {
        val trimmed = tag.trim()
        if (trimmed.isEmpty()) return null
        val direct = TAG_VERSION_REGEX.matchEntire(trimmed)?.groupValues?.getOrNull(1)?.toIntOrNull()
        if (direct != null && direct > 0) return direct
        val fallback = Regex("(\\d+)").find(trimmed)?.groupValues?.getOrNull(1)?.toIntOrNull()
        return fallback?.takeIf { it > 0 }
    }

    fun sanitizeHttpsGitHubUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (!trimmed.startsWith("https://")) return null
        return runCatching {
            val host = URI(trimmed).host?.lowercase() ?: return null
            if (host == "github.com" || host.endsWith(".github.com") || host.endsWith(".githubusercontent.com")) {
                trimmed
            } else {
                null
            }
        }.getOrNull()
    }

    fun parseReleaseJson(json: String): AppUpdateRelease? {
        val tagName = extractTopLevelString(json, "tag_name")?.trim().orEmpty()
        if (tagName.isEmpty()) return null

        val versionCode = parseVersionCodeFromTag(tagName) ?: return null
        val rawTitle = extractTopLevelString(json, "name")?.trim().orEmpty()
        val title = rawTitle.ifEmpty { "Version $tagName" }
        val rawNotes = extractTopLevelString(json, "body").orEmpty().trim()
        val notes = formatReleaseNotes(rawNotes)

        val releasePageUrl = extractTopLevelString(json, "html_url")
            ?.let(::sanitizeHttpsGitHubUrl)
            .orEmpty()
        val apkAssetUrl = extractApkDownloadUrl(json)
            ?.let(::sanitizeHttpsGitHubUrl)

        val downloadUrl = apkAssetUrl ?: releasePageUrl
        if (downloadUrl.isEmpty()) return null

        return AppUpdateRelease(
            tagName = tagName,
            versionCode = versionCode,
            title = title,
            notes = notes,
            downloadUrl = downloadUrl,
            releasePageUrl = releasePageUrl.ifEmpty { downloadUrl }
        )
    }

    private fun formatReleaseNotes(raw: String): String {
        if (raw.isBlank()) return ""
        val singleSpaced = raw
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
        return if (singleSpaced.length > 360) {
            singleSpaced.take(357).trimEnd() + "…"
        } else {
            singleSpaced
        }
    }

    private fun extractApkDownloadUrl(json: String): String? {
        val assetsIndex = findTopLevelKeyValueStart(json, "assets") ?: return null
        if (assetsIndex >= json.length || json[assetsIndex] != '[') return null
        val arrayEnd = findMatchingBracket(json, assetsIndex, '[', ']') ?: return null
        val assetsSlice = json.substring(assetsIndex + 1, arrayEnd)

        var cursor = 0
        var firstApkUrl: String? = null
        while (cursor < assetsSlice.length) {
            val objStart = assetsSlice.indexOf('{', cursor)
            if (objStart == -1) break
            val objEnd = findMatchingBracket(assetsSlice, objStart, '{', '}') ?: break
            val objJson = assetsSlice.substring(objStart, objEnd + 1)
            val assetName = extractTopLevelString(objJson, "name")?.lowercase().orEmpty()
            val url = extractTopLevelString(objJson, "browser_download_url").orEmpty()
            if (url.isNotEmpty() && (assetName.endsWith(".apk") || url.lowercase().endsWith(".apk"))) {
                if (assetName.contains("debug")) {
                    return url
                }
                if (firstApkUrl == null) {
                    firstApkUrl = url
                }
            }
            cursor = objEnd + 1
        }
        return firstApkUrl
    }

    private fun extractTopLevelString(json: String, targetKey: String): String? {
        val valueStart = findTopLevelKeyValueStart(json, targetKey) ?: return null
        if (valueStart >= json.length || json[valueStart] != '"') return null
        return readJsonString(json, valueStart)?.first
    }

    private fun findTopLevelKeyValueStart(json: String, targetKey: String): Int? {
        val rootStart = json.indexOf('{')
        if (rootStart == -1) return null
        var i = rootStart + 1
        var depth = 0
        while (i < json.length) {
            when (val ch = json[i]) {
                '{', '[' -> {
                    depth++
                    i++
                }
                '}', ']' -> {
                    if (depth == 0) return null
                    depth--
                    i++
                }
                '"' -> {
                    val strResult = readJsonString(json, i) ?: return null
                    val token = strResult.first
                    val nextIdx = strResult.second
                    if (depth == 0) {
                        var ws = skipWhitespace(json, nextIdx)
                        if (ws < json.length && json[ws] == ':') {
                            ws = skipWhitespace(json, ws + 1)
                            if (token == targetKey) {
                                return ws
                            }
                            i = ws
                            continue
                        }
                    }
                    i = nextIdx
                }
                else -> i++
            }
        }
        return null
    }

    private fun skipWhitespace(text: String, start: Int): Int {
        var i = start
        while (i < text.length && text[i].isWhitespace()) {
            i++
        }
        return i
    }

    private fun findMatchingBracket(text: String, start: Int, open: Char, close: Char): Int? {
        var depth = 0
        var i = start
        while (i < text.length) {
            when (text[i]) {
                '"' -> {
                    val str = readJsonString(text, i) ?: return null
                    i = str.second
                    continue
                }
                open -> depth++
                close -> {
                    depth--
                    if (depth == 0) return i
                }
            }
            i++
        }
        return null
    }

    private fun readJsonString(text: String, startQuote: Int): Pair<String, Int>? {
        val sb = StringBuilder()
        var i = startQuote + 1
        while (i < text.length) {
            val ch = text[i]
            when (ch) {
                '\\' -> {
                    if (i + 1 >= text.length) return null
                    val esc = text[i + 1]
                    when (esc) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (i + 5 >= text.length) return null
                            val hex = text.substring(i + 2, i + 6)
                            val code = hex.toIntOrNull(16) ?: return null
                            sb.append(code.toChar())
                            i += 6
                            continue
                        }
                        else -> sb.append(esc)
                    }
                    i += 2
                }
                '"' -> return sb.toString() to (i + 1)
                else -> {
                    sb.append(ch)
                    i++
                }
            }
        }
        return null
    }
}

class AppUpdateChecker {
    suspend fun checkLatestRelease(
        rawRepo: String,
        currentVersionCode: Int
    ): UpdateCheckState = withContext(Dispatchers.IO) {
        val normalized = AppUpdateParser.normalizeRepo(rawRepo)
            ?: return@withContext UpdateCheckState.NoRepoConfigured

        var connection: HttpURLConnection? = null
        try {
            val endpoint = URL("https://api.github.com/repos/$normalized/releases/latest")
            connection = (endpoint.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "mewo-android-updater")
            }

            val code = connection.responseCode
            when (code) {
                HttpURLConnection.HTTP_OK -> {
                    val body = connection.inputStream.bufferedReader().use { it.readText() }
                    val release = AppUpdateParser.parseReleaseJson(body)
                        ?: return@withContext UpdateCheckState.Error("Couldn't read the latest GitHub Release.")
                    if (release.versionCode > currentVersionCode) {
                        UpdateCheckState.UpdateAvailable(release)
                    } else {
                        UpdateCheckState.UpToDate(currentVersionCode, release.tagName)
                    }
                }
                HttpURLConnection.HTTP_NOT_FOUND -> {
                    UpdateCheckState.Error("No published release found for $normalized yet.")
                }
                HttpURLConnection.HTTP_FORBIDDEN -> {
                    UpdateCheckState.Error("GitHub rate limit reached. Try again later.")
                }
                else -> {
                    UpdateCheckState.Error("Update check failed (HTTP $code).")
                }
            }
        } catch (_: IOException) {
            UpdateCheckState.Error("Couldn't reach GitHub. Check your internet connection.")
        } finally {
            connection?.disconnect()
        }
    }
}
