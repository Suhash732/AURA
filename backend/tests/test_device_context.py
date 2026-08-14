import pytest
from app.capabilities.registry import registry
from app.context.models import DeviceContextSnapshot, BatterySnapshot, NetworkSnapshot, ConnectivitySnapshot, PowerModeSnapshot, ScreenSnapshot
from app.context.formatter import ContextFormatter
from app.context.models import ContextPackage


CONTEXT_CAPABILITY_IDS = [
    "DEVICE_BATTERY_READ",
    "DEVICE_NETWORK_READ",
    "DEVICE_CONNECTIVITY_READ",
    "DEVICE_POWER_MODE_READ",
    "DEVICE_SCREEN_STATE_READ",
    "DEVICE_LOCATION_READ",
]


class TestDeviceContextRegistry:
    def test_all_context_capabilities_registered(self):
        """All six device context capabilities must exist in the registry."""
        for cap_id in CONTEXT_CAPABILITY_IDS:
            cap = registry.get(cap_id)
            assert cap is not None, f"{cap_id} not registered"

    def test_all_context_capabilities_client_side(self):
        """Every device context capability MUST be client_side=True (backend never executes them)."""
        for cap_id in CONTEXT_CAPABILITY_IDS:
            cap = registry.get(cap_id)
            assert cap.client_side is True, f"{cap_id} must be client_side=True"

    def test_context_capabilities_enabled(self):
        for cap_id in CONTEXT_CAPABILITY_IDS:
            cap = registry.get(cap_id)
            assert cap.enabled is True

    def test_unknown_capability_returns_none(self):
        cap = registry.get("DEVICE_UNKNOWN_CAPABILITY")
        assert cap is None

    def test_list_capabilities_contains_context_ids(self):
        """list_capabilities() is used to generate the tool list sent to the LLM."""
        all_cap_ids = [entry["function"]["name"] for entry in registry.list_capabilities()]
        for cap_id in CONTEXT_CAPABILITY_IDS:
            assert cap_id in all_cap_ids


class TestDeviceContextSnapshotParsing:
    def test_full_snapshot_parsing(self):
        raw = {
            "timestamp": "2026-08-13T12:00:00Z",
            "battery": {"percentage": 85, "charging": True, "charging_type": "AC", "battery_saver_enabled": False},
            "network": {"transport": "WIFI", "wifi_connected": True, "cellular_connected": False, "validated": True, "metered": False},
            "connectivity": {"state": "ONLINE"},
            "power_mode": {"battery_saver_enabled": False},
            "screen": {"interactive": True, "screen_on": True},
        }
        snap = DeviceContextSnapshot(**raw)
        assert snap.battery.percentage == 85
        assert snap.battery.charging is True
        assert snap.battery.charging_type == "AC"
        assert snap.network.transport == "WIFI"
        assert snap.network.wifi_connected is True
        assert snap.connectivity.state == "ONLINE"
        assert snap.power_mode.battery_saver_enabled is False
        assert snap.screen.interactive is True

    def test_partial_snapshot_parsing(self):
        """Location is optional — a snapshot without it must still parse."""
        raw = {
            "timestamp": "2026-08-13T12:00:00Z",
            "battery": {"percentage": 18, "charging": False, "charging_type": "NONE", "battery_saver_enabled": False},
        }
        snap = DeviceContextSnapshot(**raw)
        assert snap.battery.percentage == 18
        assert snap.network is None
        assert snap.connectivity is None

    def test_missing_timestamp_raises(self):
        with pytest.raises(Exception):
            DeviceContextSnapshot(battery={"percentage": 50, "charging": False, "charging_type": "NONE"})

    def test_battery_saver_defaults_false(self):
        snap = BatterySnapshot(percentage=90, charging=True, charging_type="USB")
        assert snap.battery_saver_enabled is False

    def test_network_defaults(self):
        snap = NetworkSnapshot()
        assert snap.transport == "UNKNOWN"
        assert snap.wifi_connected is False

    def test_connectivity_state_unknown_default(self):
        snap = ConnectivitySnapshot()
        assert snap.state == "UNKNOWN"


class TestContextFormatterWithDeviceContext:
    def _make_package(self, snap: DeviceContextSnapshot) -> ContextPackage:
        return ContextPackage(
            request_id="test-123",
            user_id="u1",
            current_timestamp=1000.0,
            current_date="13 August 2026",
            current_time="12:00 PM",
            timezone="UTC",
            device_context=snap,
        )

    def test_battery_appears_in_formatted_context(self):
        snap = DeviceContextSnapshot(
            timestamp="2026-08-13T12:00:00Z",
            battery=BatterySnapshot(percentage=18, charging=False, charging_type="NONE"),
        )
        pkg = self._make_package(snap)
        formatted = ContextFormatter().format(pkg)
        assert "Device Context Snapshot:" in formatted
        assert "Battery: 18%" in formatted
        assert "Charging: False" in formatted

    def test_network_appears_in_formatted_context(self):
        snap = DeviceContextSnapshot(
            timestamp="2026-08-13T12:00:00Z",
            network=NetworkSnapshot(transport="CELLULAR", wifi_connected=False, cellular_connected=True, validated=True, metered=True),
        )
        pkg = self._make_package(snap)
        formatted = ContextFormatter().format(pkg)
        assert "CELLULAR" in formatted

    def test_connectivity_appears_in_formatted_context(self):
        snap = DeviceContextSnapshot(
            timestamp="2026-08-13T12:00:00Z",
            connectivity=ConnectivitySnapshot(state="ONLINE"),
        )
        pkg = self._make_package(snap)
        formatted = ContextFormatter().format(pkg)
        assert "Connectivity State: ONLINE" in formatted

    def test_power_mode_appears_in_formatted_context(self):
        snap = DeviceContextSnapshot(
            timestamp="2026-08-13T12:00:00Z",
            power_mode=PowerModeSnapshot(battery_saver_enabled=True),
        )
        pkg = self._make_package(snap)
        formatted = ContextFormatter().format(pkg)
        assert "Battery Saver Enabled = True" in formatted

    def test_screen_appears_in_formatted_context(self):
        snap = DeviceContextSnapshot(
            timestamp="2026-08-13T12:00:00Z",
            screen=ScreenSnapshot(interactive=False, screen_on=False),
        )
        pkg = self._make_package(snap)
        formatted = ContextFormatter().format(pkg)
        assert "Interactive = False" in formatted

    def test_no_device_context_omits_section(self):
        pkg = ContextPackage(
            request_id="test-456",
            user_id="u1",
            current_timestamp=1000.0,
            current_date="13 August 2026",
            current_time="12:00 PM",
            timezone="UTC",
        )
        formatted = ContextFormatter().format(pkg)
        assert "Device Context Snapshot" not in formatted
