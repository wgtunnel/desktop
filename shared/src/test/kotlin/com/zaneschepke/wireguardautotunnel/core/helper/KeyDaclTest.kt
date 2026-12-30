package com.zaneschepke.wireguardautotunnel.core.helper

import com.wgtunnel.backend.system.WindowsSecurity.Ace
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class KeyDaclTest {
    private val user = "S-1-5-21-1004336348-1177238915-682003330-1001"

    private fun allow(sid: String, mask: Int, inherited: Boolean = false) =
        Ace(allow = true, inherited = inherited, flags = 0, mask = mask, sid = sid)

    // What the app gives a new key: SYSTEM and Administrators read, the user full control
    private val privateKey =
        listOf(
            allow(WindowsSid.SYSTEM, 0x120089),
            allow(WindowsSid.ADMINISTRATORS, 0x120089),
            allow(user, 0x1f01ff),
        )

    private val broadGroups =
        listOf(
            WindowsSid.USERS,
            WindowsSid.EVERYONE,
            WindowsSid.AUTHENTICATED_USERS,
            WindowsSid.GUESTS,
        )

    @Test
    fun privateKeyPasses() {
        assertNull(PermissionsHelper.keyDaclProblem(privateKey))
    }

    @Test
    fun readByABroadGroupFails() {
        for (sid in broadGroups) {
            assertNotNull(
                PermissionsHelper.keyDaclProblem(privateKey + allow(sid, 0x120089)),
                "$sid can read",
            )
            assertNotNull(
                PermissionsHelper.keyDaclProblem(privateKey + allow(sid, 0x120089, true)),
                "$sid can read through inheritance",
            )
        }
    }

    @Test
    fun writeByABroadGroupFails() {
        assertNotNull(PermissionsHelper.keyDaclProblem(privateKey + allow(WindowsSid.USERS, 0x2)))
    }

    @Test
    fun denyEntryForABroadGroupPasses() {
        val deny =
            Ace(
                allow = false,
                inherited = false,
                flags = 0,
                mask = 0x1f01ff,
                sid = WindowsSid.USERS,
            )
        assertNull(PermissionsHelper.keyDaclProblem(privateKey + deny))
    }

    @Test
    fun keyWithoutFullControlFails() {
        assertNotNull(PermissionsHelper.keyDaclProblem(privateKey.dropLast(1)))
    }
}
