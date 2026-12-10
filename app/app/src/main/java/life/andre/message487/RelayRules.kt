package life.andre.message487

import android.content.SharedPreferences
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

internal data class RelayPolicy(val clearPackages: Set<String>, val bluetoothDevices: Set<String> = emptySet())

/** A failed refresh never authorizes dismissal; the last Bluetooth selection works offline. */
internal class RelayRules(
    private val clock: () -> Long = SystemClock::elapsedRealtime,
    openPreferences: () -> SharedPreferences? = { null },
    private val fetch: (String, String) -> RelayPolicy = ::fetchRules,
) {
    private val preferences by lazy(openPreferences)
    private var endpoint = ""
    private var token = ""
    private var nextFetch = 0L
    private var clearPackages = emptySet<String>()
    @Volatile private var bluetoothCache: Pair<String, Set<String>>? = null

    private fun scopeKey(config: ForwardingSettings) = digest(JSONArray().put(config.url).put(config.authToken).toString())

    @Synchronized
    fun refresh(config: ForwardingSettings) {
        if (!usesRelayRules(config.url) || !validAuthToken(config.authToken)) return
        val now = clock()
        if (endpoint == config.url && token == config.authToken && now < nextFetch) return
        endpoint = config.url
        token = config.authToken
        val rules = runCatching { fetch(endpoint, token) }.getOrNull()
        clearPackages = rules?.clearPackages.orEmpty()
        if (rules != null) {
            val key = scopeKey(config)
            val selectedBluetooth = rules.bluetoothDevices
            bluetoothCache = key to selectedBluetooth
            preferences?.let {
                if (it.getString("scope", null) != key || it.getStringSet("names", null) != selectedBluetooth) {
                    it.edit().putString("scope", key).putStringSet("names", selectedBluetooth).apply()
                }
            }
        }
        nextFetch = clock() + if (rules == null) RETRY_MS else REFRESH_MS
    }

    fun bluetoothDevices(config: ForwardingSettings, refreshNow: Boolean = true): Set<String> {
        if (!usesRelayRules(config.url) || !validAuthToken(config.authToken)) return emptySet()
        if (refreshNow) refresh(config)
        val key = scopeKey(config)
        bluetoothCache?.let { (cachedKey, names) -> if (cachedKey == key) return names }
        return if (preferences?.getString("scope", null) == key) {
            preferences?.getStringSet("names", emptySet()).orEmpty().toSet()
        } else emptySet()
    }

    @Synchronized
    fun shouldClear(config: ForwardingSettings, source: String): Boolean {
        if (!usesRelayRules(config.url) || !validAuthToken(config.authToken)) return false
        refresh(config)
        return source in clearPackages
    }
}

private fun fetchRules(url: String, token: String): RelayPolicy {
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
        return parseRelayPolicy(body)
    } finally {
        connection.disconnect()
    }
}

internal fun parseRelayPolicy(body: String): RelayPolicy {
    val json = JSONObject(body)
    val rules = json.getJSONObject("rules")
    check(json.optInt("version") == 1 && rules.keys().asSequence().all { rules.getString(it) in setOf("keep", "clear") })
    val names = if (json.has("bluetooth_devices")) json.getJSONArray("bluetooth_devices") else JSONArray()
    check(names.length() <= 100)
    val devices = (0 until names.length()).mapTo(mutableSetOf()) { index ->
        val name = names.get(index)
        check(name is String && name.isNotBlank() && name.codePointCount(0, name.length) <= 248)
        name
    }
    return RelayPolicy(rules.keys().asSequence().filter { rules.getString(it) == "clear" }.toSet(), devices)
}
