package com.piroman.elara.data.update

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser

object GitHubReleaseParser {

    const val API_URL: String = "https://api.github.com/repos/Piroman09/Elara/releases/latest"

    private val DIGEST_REGEX = Regex("^sha256:([0-9a-fA-F]{64})$")

    private data class Asset(
        val name: String,
        val url: String,
        val sizeBytes: Long,
        val sha256: String?
    )

    fun parse(json: String): GitHubRelease? {
        val root = runCatching { JsonParser.parseString(json) }.getOrNull() ?: return null
        if (!root.isJsonObject) return null
        return runCatching { parseRelease(root.asJsonObject) }.getOrNull()
    }

    private fun parseRelease(root: JsonObject): GitHubRelease? {
        val tagName = root.optString("tag_name")?.trim()
        if (tagName.isNullOrEmpty()) return null

        val assets = readAssets(root)
        val chosen = assets.firstOrNull { it.name == "Elara-$tagName.apk" } ?: assets.firstOrNull()
            ?: return null

        return GitHubRelease(
            tagName = tagName,
            versionName = stripLeadingV(tagName),
            title = root.optString("name")?.takeIf { it.isNotBlank() } ?: tagName,
            notes = root.optString("body").orEmpty(),
            htmlUrl = root.optString("html_url").orEmpty(),
            assetName = chosen.name,
            assetUrl = chosen.url,
            assetSizeBytes = chosen.sizeBytes,
            assetSha256 = chosen.sha256
        )
    }

    private fun readAssets(root: JsonObject): List<Asset> {
        val array = root.assetsArray() ?: return emptyList()
        val assets = ArrayList<Asset>()
        for (element in array) {
            if (!element.isJsonObject) continue
            val asset = readAsset(element.asJsonObject) ?: continue
            assets += asset
        }
        return assets
    }

    private fun readAsset(asset: JsonObject): Asset? {
        val name = asset.optString("name")?.takeIf { it.isNotBlank() && it.endsWith(".apk", ignoreCase = true) }
            ?: return null
        val url = asset.optString("browser_download_url")?.takeIf { it.isNotBlank() && it.startsWith("https://") }
            ?: return null
        return Asset(
            name = name,
            url = url,
            sizeBytes = asset.sizeBytes(),
            sha256 = asset.sha256Digest()
        )
    }

    private fun stripLeadingV(tag: String): String =
        if (tag.startsWith("v") || tag.startsWith("V")) tag.substring(1) else tag

    /** The `assets` array, or `null` when the key is absent or is not a JSON array. */
    private fun JsonObject.assetsArray(): JsonArray? {
        val element = get("assets") ?: return null
        return if (element.isJsonArray) element.asJsonArray else null
    }

    /** The value as a [String] only when it is a JSON string primitive. */
    private fun JsonObject.optString(key: String): String? {
        val element = get(key) ?: return null
        if (!element.isJsonPrimitive) return null
        val primitive = element.asJsonPrimitive
        return if (primitive.isString) primitive.asString else null
    }

    private fun JsonObject.sizeBytes(): Long {
        val element = get("size") ?: return 0L
        if (!element.isJsonPrimitive) return 0L
        val primitive = element.asJsonPrimitive
        if (!primitive.isNumber) return 0L
        val size = runCatching { primitive.asLong }.getOrNull() ?: return 0L
        return size.coerceAtLeast(0L)
    }

    private fun JsonObject.sha256Digest(): String? {
        val digest = optString("digest") ?: return null
        return DIGEST_REGEX.matchEntire(digest)?.groupValues?.getOrNull(1)?.lowercase()
    }
}
