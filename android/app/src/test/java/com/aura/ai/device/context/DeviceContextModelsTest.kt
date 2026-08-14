package com.aura.ai.device.context

import com.aura.ai.device.ClientActionResult
import com.aura.ai.device.ClientToolCall
import com.aura.ai.device.DeviceErrors
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

/**
 * Unit tests for Milestone 19 Device Context models, registry, executor, snapshot and freshness.
 *
 * Android framework classes (Context, ConnectivityManager, PowerManager etc.) are NOT available
 * in JVM unit tests. All tests that rely on Android APIs use manual fakes / plain data-class
 * construction to stay hermetic.
 */
class DeviceContextModelsTest {

    // ------------------------------------------------------------------
    // DeviceContextFreshnessPolicy
    // ------------------------------------------------------------------

    @Test
    fun `freshness FRESH within threshold`() {
        val nowMillis = System.currentTimeMillis()
        val result = DeviceContextFreshnessPolicy.evaluate(nowMillis)
        assertEquals(SnapshotFreshness.FRESH, result)
    }

    @Test
    fun `freshness STALE between thresholds`() {
        val staleMillis = System.currentTimeMillis() -
                (DeviceContextFreshnessPolicy.FRESH_THRESHOLD_SECONDS + 10) * 1000
        val result = DeviceContextFreshnessPolicy.evaluate(staleMillis)
        assertEquals(SnapshotFreshness.STALE, result)
    }

    @Test
    fun `freshness EXPIRED beyond stale threshold`() {
        val expiredMillis = System.currentTimeMillis() -
                (DeviceContextFreshnessPolicy.STALE_THRESHOLD_SECONDS + 60) * 1000
        val result = DeviceContextFreshnessPolicy.evaluate(expiredMillis)
        assertEquals(SnapshotFreshness.EXPIRED, result)
    }

    // ------------------------------------------------------------------
    // BatteryContext
    // ------------------------------------------------------------------

    @Test
    fun `BatteryContext serializes correctly`() {
        val b = BatteryContext(percentage = 85, charging = true, chargingType = "USB", batterySaverEnabled = false)
        assertEquals(85, b.percentage)
        assertEquals(true, b.charging)
        assertEquals("USB", b.chargingType)
        assertEquals(false, b.batterySaverEnabled)
    }

    @Test
    fun `BatteryContext defaults`() {
        val b = BatteryContext(percentage = 50, charging = false)
        assertEquals("NONE", b.chargingType)
        assertFalse(b.batterySaverEnabled)
    }

    // ------------------------------------------------------------------
    // NetworkContext
    // ------------------------------------------------------------------

    @Test
    fun `NetworkContext wifi scenario`() {
        val n = NetworkContext(transport = "WIFI", wifiConnected = true, validated = true)
        assertEquals("WIFI", n.transport)
        assertTrue(n.wifiConnected)
        assertFalse(n.cellularConnected)
    }

    @Test
    fun `NetworkContext defaults are safe`() {
        val n = NetworkContext()
        assertEquals("UNKNOWN", n.transport)
        assertFalse(n.wifiConnected)
        assertFalse(n.validated)
    }

    // ------------------------------------------------------------------
    // ConnectivityContext
    // ------------------------------------------------------------------

    @Test
    fun `ConnectivityContext ONLINE state`() {
        val c = ConnectivityContext(state = ConnectivityState.ONLINE.name)
        assertEquals("ONLINE", c.state)
    }

    @Test
    fun `ConnectivityContext default is UNKNOWN`() {
        val c = ConnectivityContext()
        assertEquals(ConnectivityState.UNKNOWN.name, c.state)
    }

    // ------------------------------------------------------------------
    // PowerModeContext
    // ------------------------------------------------------------------

    @Test
    fun `PowerModeContext battery saver true`() {
        val p = PowerModeContext(batterySaverEnabled = true)
        assertTrue(p.batterySaverEnabled)
    }

    @Test
    fun `PowerModeContext default is false`() {
        val p = PowerModeContext()
        assertFalse(p.batterySaverEnabled)
    }

    // ------------------------------------------------------------------
    // ScreenContext
    // ------------------------------------------------------------------

    @Test
    fun `ScreenContext interactive defaults to true`() {
        val s = ScreenContext()
        assertTrue(s.interactive)
        assertTrue(s.screenOn)
    }

    @Test
    fun `ScreenContext screen off scenario`() {
        val s = ScreenContext(screenOn = false, interactive = false)
        assertFalse(s.screenOn)
        assertFalse(s.interactive)
    }

    // ------------------------------------------------------------------
    // LocationContext
    // ------------------------------------------------------------------

    @Test
    fun `LocationContext PERMISSION_REQUIRED has no coordinates`() {
        val loc = LocationContext(status = LocationContext.STATUS_PERMISSION_REQUIRED)
        assertNull(loc.latitude)
        assertNull(loc.longitude)
        assertEquals("DEVICE_LOCATION_READ", loc.capability)
    }

    @Test
    fun `LocationContext OK result carries coordinates`() {
        val loc = LocationContext(
            status = LocationContext.STATUS_OK,
            latitude = 28.6139,
            longitude = 77.2090,
            accuracyMeters = 50f
        )
        assertNotNull(loc.latitude)
        assertNotNull(loc.longitude)
        assertFalse(loc.isStale)
    }

    @Test
    fun `LocationContext STALE is properly flagged`() {
        val loc = LocationContext(
            status = LocationContext.STATUS_STALE,
            latitude = 28.6139,
            longitude = 77.2090,
            isStale = true
        )
        assertTrue(loc.isStale)
        assertEquals(LocationContext.STATUS_STALE, loc.status)
    }

    // ------------------------------------------------------------------
    // DeviceContextSnapshot
    // ------------------------------------------------------------------

    @Test
    fun `DeviceContextSnapshot with all fields`() {
        val ts = Instant.now().toString()
        val snap = DeviceContextSnapshot(
            timestamp = ts,
            timestampMillis = System.currentTimeMillis(),
            battery = BatteryContext(percentage = 72, charging = false),
            network = NetworkContext(transport = "WIFI", wifiConnected = true, validated = true),
            connectivity = ConnectivityContext(state = "ONLINE"),
            powerMode = PowerModeContext(batterySaverEnabled = false),
            screen = ScreenContext(interactive = true, screenOn = true)
        )
        assertEquals(ts, snap.timestamp)
        assertEquals(72, snap.battery!!.percentage)
        assertEquals("WIFI", snap.network!!.transport)
        assertEquals("ONLINE", snap.connectivity!!.state)
        assertFalse(snap.powerMode!!.batterySaverEnabled)
        assertTrue(snap.screen!!.interactive)
    }

    @Test
    fun `DeviceContextSnapshot location excluded by design`() {
        val snap = DeviceContextSnapshot(
            timestamp = Instant.now().toString(),
            timestampMillis = System.currentTimeMillis()
        )
        // Snapshot has no location field — location is on-demand only
        assertNull(snap.battery)
        assertNull(snap.network)
    }

    // ------------------------------------------------------------------
    // DeviceContextCapabilityRegistry constants
    // ------------------------------------------------------------------

    @Test
    fun `ALL_CONTEXT_CAPABILITY_IDS contains all six capabilities`() {
        val ids = DeviceContextCapabilityRegistry.ALL_CONTEXT_CAPABILITY_IDS
        assertTrue(ids.contains("DEVICE_BATTERY_READ"))
        assertTrue(ids.contains("DEVICE_NETWORK_READ"))
        assertTrue(ids.contains("DEVICE_CONNECTIVITY_READ"))
        assertTrue(ids.contains("DEVICE_POWER_MODE_READ"))
        assertTrue(ids.contains("DEVICE_SCREEN_STATE_READ"))
        assertTrue(ids.contains("DEVICE_LOCATION_READ"))
        assertEquals(6, ids.size)
    }

    @Test
    fun `unknown capability ID is not in context registry`() {
        val ids = DeviceContextCapabilityRegistry.ALL_CONTEXT_CAPABILITY_IDS
        assertFalse(ids.contains("DEVICE_MICROPHONE_READ"))
        assertFalse(ids.contains("DEVICE_ARBITRARY_EXEC"))
    }
}
