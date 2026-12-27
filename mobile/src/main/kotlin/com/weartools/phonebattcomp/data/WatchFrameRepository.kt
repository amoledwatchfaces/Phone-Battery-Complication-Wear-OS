package com.weartools.phonebattcomp.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

data class WatchFrameMatch(
    val manufacturers: List<String> = emptyList(),
    val models: List<String> = emptyList(),
    val devices: List<String> = emptyList(),
    val displayNamePatterns: List<String> = emptyList(),
    val minScreenWidthPx: Int = 0,
    val maxScreenWidthPx: Int = 0
)

data class WatchFrameVariant(
    val id: String,
    val label: String,
    val swatchColor: String = "",
    val url: String = "",
    val screenFraction: Float? = null,
    val offsetX: Float? = null,
    val offsetY: Float? = null,
    val outerStrokeColor: String = "",
    val outerStrokeFraction: Float? = null,
    val bandFade: Boolean? = null,
    val bandFadePercent: Float? = null,
    val screenOverlay: Boolean? = null,
    val screenOverlayColor: String = "",
    val screenOverlayPercent: Float? = null
)

data class WatchFrameSpec(
    val id: String = DEFAULT_LUNA_ID,
    val label: String = "Pixel Watch",
    val match: WatchFrameMatch = WatchFrameMatch(),
    val url: String = "",
    val screenFraction: Float = DEFAULT_SCREEN_FRACTION,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val outerStrokeColor: String = "",
    val outerStrokeFraction: Float = 0f,
    val bandFade: Boolean = false,
    val bandFadePercent: Float = 0f,
    val screenOverlay: Boolean = false,
    val screenOverlayColor: String = "#FFFFFF",
    val screenOverlayPercent: Float = 0f,
    val variants: List<WatchFrameVariant> = emptyList(),
    val activeVariantId: String = ""
) {
    val isDefaultLuna: Boolean
        get() = id == DEFAULT_LUNA_ID || url.isBlank()

    companion object {
        const val DEFAULT_LUNA_ID = "default_luna"
        const val DEFAULT_SCREEN_FRACTION = 0.7234f

        val DEFAULT_LUNA = WatchFrameSpec(
            id = DEFAULT_LUNA_ID,
            label = "Pixel Watch",
            screenFraction = DEFAULT_SCREEN_FRACTION
        )
    }
}

class WatchFrameRepository(private val context: Context) {

    private val manifestUrl = "https://amoledwatchfaces.com/data/watch_frames.json"
    private val cacheFile: File
        get() = File(context.filesDir, "watch_frames_cache.json")

    suspend fun loadCachedFrames(): List<WatchFrameSpec> = withContext(Dispatchers.IO) {
        readCacheFile()
    }

    suspend fun getFrames(forceRefresh: Boolean = false): List<WatchFrameSpec> = withContext(Dispatchers.IO) {
        val cached = readCacheFile()
        val cacheAgeMs = if (cacheFile.exists()) {
            System.currentTimeMillis() - cacheFile.lastModified()
        } else {
            Long.MAX_VALUE
        }
        if (!forceRefresh && cached.isNotEmpty() && cacheAgeMs in 0L until CACHE_TTL_MS) {
            return@withContext cached
        }

        fetchFromNetwork() ?: cached
    }

    private fun readCacheFile(): List<WatchFrameSpec> {
        return try {
            val file = cacheFile
            if (!file.exists()) return emptyList()
            val text = file.readText()
            if (text.isBlank()) return emptyList()
            parseManifest(text)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to read cached watch frames: ${e.message}")
            emptyList()
        }
    }

    private fun fetchFromNetwork(): List<WatchFrameSpec>? {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL("$manifestUrl?ts=${System.currentTimeMillis()}")
            connection = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 8_000
                useCaches = false
                setRequestProperty("Cache-Control", "no-cache")
            }
            if (connection.responseCode !in 200..299) {
                Log.d(TAG, "Watch frames manifest HTTP ${connection.responseCode}")
                return null
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            if (body.isBlank()) return null
            val frames = parseManifest(body)
            runCatching { cacheFile.writeText(body) }
            Log.i(TAG, "Loaded ${frames.size} watch frames from manifest.")
            frames
        } catch (e: Exception) {
            Log.w(TAG, "Failed to fetch watch frames manifest: ${e.message}")
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun parseManifest(text: String): List<WatchFrameSpec> {
        val root = JSONObject(text)
        val arr = root.optJSONArray("frames") ?: return emptyList()
        val result = ArrayList<WatchFrameSpec>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val matchObj = obj.optJSONObject("match")
            val match = WatchFrameMatch(
                manufacturers = matchObj.optStringList("manufacturers"),
                models = matchObj.optStringList("models"),
                devices = matchObj.optStringList("devices"),
                displayNamePatterns = matchObj.optStringList("displayNamePatterns"),
                minScreenWidthPx = matchObj?.optInt("minScreenWidthPx", 0) ?: 0,
                maxScreenWidthPx = matchObj?.optInt("maxScreenWidthPx", 0) ?: 0
            )
            val variantsArr = obj.optJSONArray("variants")
            val variants = if (variantsArr != null) {
                buildList(variantsArr.length()) {
                    for (v in 0 until variantsArr.length()) {
                        val vo = variantsArr.optJSONObject(v) ?: continue
                        add(
                            WatchFrameVariant(
                                id = vo.optString("id"),
                                label = vo.optString("label"),
                                swatchColor = vo.optString("swatchColor"),
                                url = vo.optString("url"),
                                screenFraction = vo.optNullableFloat("screenFraction"),
                                offsetX = vo.optNullableFloat("offsetX"),
                                offsetY = vo.optNullableFloat("offsetY"),
                                outerStrokeColor = vo.optString("outerStrokeColor"),
                                outerStrokeFraction = vo.optNullableFloat("outerStrokeFraction"),
                                bandFade = vo.optNullableBoolean("bandFade"),
                                bandFadePercent = vo.optNullableFloat("bandFadePercent"),
                                screenOverlay = vo.optNullableBoolean("screenOverlay"),
                                screenOverlayColor = vo.optString("screenOverlayColor"),
                                screenOverlayPercent = vo.optNullableFloat("screenOverlayPercent")
                            )
                        )
                    }
                }
            } else {
                emptyList()
            }
            result.add(
                WatchFrameSpec(
                    id = obj.optString("id", WatchFrameSpec.DEFAULT_LUNA_ID),
                    label = obj.optString("label", "Pixel Watch"),
                    match = match,
                    url = obj.optString("url"),
                    screenFraction = obj.optDouble("screenFraction", WatchFrameSpec.DEFAULT_SCREEN_FRACTION.toDouble()).toFloat(),
                    offsetX = obj.optDouble("offsetX", 0.0).toFloat(),
                    offsetY = obj.optDouble("offsetY", 0.0).toFloat(),
                    outerStrokeColor = obj.optString("outerStrokeColor"),
                    outerStrokeFraction = obj.optDouble("outerStrokeFraction", 0.0).toFloat(),
                    bandFade = obj.optBoolean("bandFade", false),
                    bandFadePercent = obj.optDouble("bandFadePercent", 0.0).toFloat(),
                    screenOverlay = obj.optBoolean("screenOverlay", false),
                    screenOverlayColor = obj.optString("screenOverlayColor", "#FFFFFF"),
                    screenOverlayPercent = obj.optDouble("screenOverlayPercent", 0.0).toFloat(),
                    variants = variants,
                    activeVariantId = obj.optString("activeVariantId")
                )
            )
        }
        return result
    }

    private fun JSONObject?.optStringList(key: String): List<String> {
        val arr: JSONArray = this?.optJSONArray(key) ?: return emptyList()
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val item = arr.optString(i)
                if (item.isNotBlank()) add(item)
            }
        }
    }

    private fun JSONObject.optNullableFloat(key: String): Float? =
        if (has(key) && !isNull(key)) optDouble(key).toFloat() else null

    private fun JSONObject.optNullableBoolean(key: String): Boolean? =
        if (has(key) && !isNull(key)) optBoolean(key) else null

    companion object {
        private const val TAG = "WatchFrameRepository"
        private val CACHE_TTL_MS = TimeUnit.HOURS.toMillis(72)
    }
}

/**
 * Resolves the best matching [WatchFrameSpec] for a connected Wear OS device.
 * Matches hardware model/device when available, falling back to Node.displayName regexes
 * and finally [WatchFrameSpec.DEFAULT_LUNA].
 */
fun resolveWatchFrame(
    frames: List<WatchFrameSpec>,
    manufacturer: String = "",
    model: String = "",
    device: String = "",
    screenWidthPx: Int = 0,
    displayName: String = ""
): WatchFrameSpec {
    if (frames.isEmpty()) return WatchFrameSpec.DEFAULT_LUNA

    val normManufacturer = manufacturer.trim()
    val normModel = model.trim()
    val normDevice = device.trim()
    val normDisplayName = displayName.trim()

    if (normModel.isNotEmpty() || normDevice.isNotEmpty()) {
        val hardwareMatch = frames.firstOrNull { spec ->
            val m = spec.match
            val hasHardwareRules = m.models.isNotEmpty() || m.devices.isNotEmpty()
            if (!hasHardwareRules) return@firstOrNull false
            if (!matchesScreenWidth(m, screenWidthPx)) return@firstOrNull false
            if (m.manufacturers.isNotEmpty() && normManufacturer.isNotEmpty()) {
                if (m.manufacturers.none { matchesGlob(normManufacturer, it) }) return@firstOrNull false
            }
            val modelHit = normModel.isNotEmpty() && m.models.any { matchesGlob(normModel, it) }
            val deviceHit = normDevice.isNotEmpty() && m.devices.any { matchesGlob(normDevice, it) }
            modelHit || deviceHit
        }
        if (hardwareMatch != null) return hardwareMatch
    }

    if (normDisplayName.isNotEmpty()) {
        val nameMatch = frames.firstOrNull { spec ->
            val m = spec.match
            if (m.displayNamePatterns.isEmpty()) return@firstOrNull false
            if (!matchesScreenWidth(m, screenWidthPx)) return@firstOrNull false
            m.displayNamePatterns.any { pattern ->
                runCatching {
                    Regex(pattern, RegexOption.IGNORE_CASE).containsMatchIn(normDisplayName)
                }.getOrDefault(false)
            }
        }
        if (nameMatch != null) return nameMatch
    }

    return WatchFrameSpec.DEFAULT_LUNA
}

private fun matchesScreenWidth(match: WatchFrameMatch, screenWidthPx: Int): Boolean {
    if (screenWidthPx <= 0) return true
    if (match.minScreenWidthPx > 0 && screenWidthPx < match.minScreenWidthPx) return false
    if (match.maxScreenWidthPx > 0 && screenWidthPx > match.maxScreenWidthPx) return false
    return true
}

internal fun matchesGlob(value: String, pattern: String): Boolean {
    val trimmed = pattern.trim()
    if (trimmed.isEmpty()) return false
    if (!trimmed.contains('*') && !trimmed.contains('?')) {
        return value.equals(trimmed, ignoreCase = true)
    }
    val regexStr = buildString {
        append('^')
        for (ch in trimmed) {
            when (ch) {
                '*' -> append(".*")
                '?' -> append('.')
                else -> append(Regex.escape(ch.toString()))
            }
        }
        append('$')
    }
    return Regex(regexStr, RegexOption.IGNORE_CASE).matches(value)
}
