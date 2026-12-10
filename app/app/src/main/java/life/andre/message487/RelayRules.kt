package life.andre.message487

import android.os.SystemClock
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URI

private const val RELAY_PATH = "/webhook/notify-relay"
private const val MAX_RULE_BYTES = 65_536
private const val REFRESH_MS = 15 * 60 * 1000L
private const val RETRY_MS = 60 * 1000L

internal fun usesRelayRules(url: String): Boolean = runCatching {
    val uri = URI(url)
    uri.scheme == "https" && uri.rawPath == RELAY_PATH && validWebhookUrl(url, false)
}.getOrDefault(false)

internal fun notificationEventId(deviceId: String, key: String, postedAt: Long): String =
    digest(JSONArray().put(deviceId).put(key).put(postedAt).toString())

/** Only the explicitly configured HTTPS receiver may provide dismiss rules. Failed refreshes mean keep. */
internal class RelayRules(
    private val clock: () -> Long = SystemClock::elapsedRealtime,
    private val fetch: (String, String) -> Set<String> = ::fetchRules,
) {
    private var endpoint = ""
    private var token = ""
    private var nextFetch = 0L
    private var clearPackages = emptySet<String>()

    @Synchronized
    fun refresh(config: ForwardingSettings) {
        if (!usesRelayRules(config.url) || !validAuthToken(config.authToken)) return
        val now = clock()
        if (endpoint == config.url && token == config.authToken && now < nextFetch) return
        endpoint = config.url
        token = config.authToken
        val rules = runCatching { fetch(endpoint, token) }.getOrNull()
        clearPackages = rules.orEmpty()
        nextFetch = clock() + if (rules == null) RETRY_MS else REFRESH_MS
    }

    @Synchronized
    fun shouldClear(config: ForwardingSettings, source: String): Boolean {
        if (!usesRelayRules(config.url) || !validAuthToken(config.authToken)) return false
        refresh(config)
        return source in clearPackages
    }
}

private fun fetchRules(url: String, token: String): Set<String> {
    val connection = URI(url).toURL().openConnection() as HttpURLConnection
    try {
        connection.instanceFollowRedirects = false
        connection.connectTimeout = 3_000
        connection.readTimeout = 3_000
        connection.setRequestProperty("Authorization", "Bearer $token")
        connection.setRequestProperty("Accept", "application/json")
        connection.useCaches = false
        check(connection.responseCode == 200)
        val body = connection.inputStream.use {
            val result = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(4096)
            while (true) {
                val read = it.read(buffer)
                if (read == -1) break
                check(result.size() + read <= MAX_RULE_BYTES)
                result.write(buffer, 0, read)
            }
            result.toString(Charsets.UTF_8.name())
        }
        val json = JSONObject(body)
        val rules = json.getJSONObject("rules")
        check(json.optInt("version") == 1 && rules.keys().asSequence().all { rules.getString(it) in setOf("keep", "clear") })
        return rules.keys().asSequence().filter { rules.getString(it) == "clear" }.toSet()
    } finally {
        connection.disconnect()
    }
}
