package life.andre.message487

import org.junit.Assert.*
import org.junit.Test

class RelayRulesTest {
    private val config = ForwardingSettings(url = "https://relay.example.test/webhook/notify-relay", authToken = "example")

    @Test fun onlyExactHttpsEndpointEnablesRelay() {
        assertTrue(usesRelayRules(config.url))
        assertFalse(usesRelayRules(config.url.replace("https:", "http:")))
        assertFalse(usesRelayRules("https://relay.example.test/webhook/other"))
        assertFalse(usesRelayRules("https://relay.example.test/?path=/webhook/notify-relay"))
    }

    @Test fun failedRefreshAndMissingRulesKeepNotifications() {
        var clock = 0L
        var fetches = 0
        val rules = RelayRules({ clock }) { _, _ ->
            if (++fetches > 1) error("receiver down")
            RelayPolicy(setOf("example.clear"))
        }
        assertTrue(rules.shouldClear(config, "example.clear"))
        assertFalse(rules.shouldClear(config, "example.keep"))
        assertEquals(1, fetches)
        clock = 15 * 60 * 1000L
        assertFalse(rules.shouldClear(config, "example.clear"))
        assertEquals(2, fetches)
    }

    @Test fun changedCredentialsCannotReuseClearRules() {
        val rules = RelayRules({ 1 }) { _, token ->
            RelayPolicy(if (token == config.authToken) setOf("example.clear") else emptySet())
        }
        assertTrue(rules.shouldClear(config, "example.clear"))
        assertFalse(rules.shouldClear(config.copy(authToken = "new.example"), "example.clear"))
    }

    @Test fun bluetoothSelectionWorksWithoutNetworkButIsScopedToReceiver() {
        var clock = 0L
        var fetches = 0
        val rules = RelayRules({ clock }) { _, _ ->
            when (++fetches) {
                1 -> RelayPolicy(emptySet(), setOf("Example stereo"))
                2 -> error("offline")
                else -> RelayPolicy(emptySet())
            }
        }
        assertEquals(setOf("Example stereo"), rules.bluetoothDevices(config))
        clock = 15 * 60 * 1000L
        assertEquals(setOf("Example stereo"), rules.bluetoothDevices(config, refreshNow = false))
        assertEquals(1, fetches)
        assertEquals(setOf("Example stereo"), rules.bluetoothDevices(config))
        assertTrue(rules.bluetoothDevices(config.copy(authToken = "different"), refreshNow = false).isEmpty())
        clock += 60 * 1000L
        assertTrue(rules.bluetoothDevices(config).isEmpty())
    }

    @Test fun bluetoothEventHasOriginalTimeAndNoNotificationData() {
        val event = MessageEvent("install", "phone", AppSource("android.bluetooth", "Bluetooth"),
            occurredAt = "2026-12-10T00:00:01.123Z", messageType = "bt",
            bluetooth = BluetoothTransition("connected", "Example stereo", "Device A"))
        val data = org.json.JSONObject(event.toJson())
        assertEquals("bt", data.getString("type"))
        assertEquals("connected", data.getString("event"))
        assertEquals(event.occurredAt, data.getString("at"))
        assertEquals(event.eventId, data.getString("event_id"))
        assertEquals("Device A", data.getString("source_device"))
        assertFalse(data.has("text"))
        assertEquals(setOf("Example stereo"), parseRelayPolicy(
            """{"version":1,"rules":{},"bluetooth_devices":["Example stereo"]}"""
        ).bluetoothDevices)
        assertNull(BluetoothLink.fromAction("android.bluetooth.adapter.action.STATE_CHANGED"))
        assertEquals(BluetoothLink.CONNECTED,
            BluetoothLink.fromAction(android.bluetooth.BluetoothDevice.ACTION_ACL_CONNECTED))
    }

    @Test fun dedupeTracksOriginAndPostedInstance() {
        val id = notificationEventId("device", "key", 1)
        assertEquals(id, notificationEventId("device", "key", 1))
        assertNotEquals(id, notificationEventId("device", "key", 2))
        assertNotEquals(id, notificationEventId("device", "other-key", 1))
        assertNotEquals(id, notificationEventId("other-device", "key", 1))
    }
}
