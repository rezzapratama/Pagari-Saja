package org.openparentalguard.agent.permission

import org.junit.Assert.assertEquals
import org.junit.Test
import uniffi.opg_core.HealthOverall
import uniffi.opg_core.PermissionStatus

class PermissionCatalogTest {
    private class FakeReader(private val map: Map<String, PermissionStatus>) : PermissionStatusReader {
        override fun read(capabilityId: String): PermissionStatus =
            map[capabilityId] ?: PermissionStatus.INACTIVE
    }

    private fun catalog(map: Map<String, PermissionStatus>) =
        PermissionCatalog(FakeReader(map), now = { 1UL })

    @Test
    fun states_cover_every_capability_once() {
        val states = catalog(emptyMap()).states()
        assertEquals(8, states.size)
        assertEquals(8, states.map { it.capabilityId }.toSet().size)
    }

    @Test
    fun snapshot_is_complete_when_core_is_active_or_unsupported() {
        val snap = catalog(
            mapOf(
                "accessibility" to PermissionStatus.ACTIVE,
                "app_limit" to PermissionStatus.ACTIVE,
                "usage_access" to PermissionStatus.UNSUPPORTED,
                "notification_access" to PermissionStatus.ACTIVE,
            ),
        ).snapshot("child-1", "1.0")
        assertEquals(HealthOverall.COMPLETE, snap.overall)
        assertEquals(1u, snap.schemaVersion)
        assertEquals("child-1", snap.childId)
    }

    @Test
    fun snapshot_is_partial_when_one_core_is_missing() {
        val snap = catalog(
            mapOf(
                "accessibility" to PermissionStatus.ACTIVE,
                "usage_access" to PermissionStatus.ACTIVE,
            ),
        ).snapshot("child-1", "1.0")
        assertEquals(HealthOverall.PARTIAL, snap.overall)
    }

    @Test
    fun unsupported_status_is_preserved() {
        val state = catalog(mapOf("location" to PermissionStatus.UNSUPPORTED))
            .states()
            .first { it.capabilityId == "location" }
        assertEquals(PermissionStatus.UNSUPPORTED, state.status)
    }

    @Test
    fun snapshot_is_none_without_active_capability() {
        val snap = catalog(emptyMap()).snapshot("child-1", "1.0")
        assertEquals(HealthOverall.NONE, snap.overall)
    }
}
