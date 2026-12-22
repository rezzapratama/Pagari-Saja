package org.openparentalguard.agent.permission

import uniffi.opg_core.PermissionStatus

/** Shim tipis: hanya membaca status izin sistem operasi. */
interface PermissionStatusReader {
    fun read(capabilityId: String): PermissionStatus
}
