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
            setOf("example.clear")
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
            if (token == config.authToken) setOf("example.clear") else emptySet()
        }
        assertTrue(rules.shouldClear(config, "example.clear"))
        assertFalse(rules.shouldClear(config.copy(authToken = "new.example"), "example.clear"))
    }

    @Test fun dedupeTracksOriginAndPostedInstance() {
        val id = notificationEventId("device", "key", 1)
        assertEquals(id, notificationEventId("device", "key", 1))
        assertNotEquals(id, notificationEventId("device", "key", 2))
        assertNotEquals(id, notificationEventId("device", "other-key", 1))
        assertNotEquals(id, notificationEventId("other-device", "key", 1))
    }
}
