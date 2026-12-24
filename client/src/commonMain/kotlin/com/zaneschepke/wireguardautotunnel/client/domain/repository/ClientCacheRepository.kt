package com.zaneschepke.wireguardautotunnel.client.domain.repository

import com.zaneschepke.wireguardautotunnel.client.domain.model.WindowBounds

/**
 * Lightweight, ephemeral client app cache deliberately not stored in the Room as it should not be
 * backed up.
 */
interface ClientCacheRepository {
    suspend fun updateLastStartedTunnelId(id: Long)

    suspend fun getLastStartedTunnelId(): Long?

    /** After a restore the saved id can point at a different tunnel. */
    suspend fun clearLastStartedTunnelId()

    suspend fun updateWindowBounds(bounds: WindowBounds)

    suspend fun getWindowBounds(): WindowBounds?

    suspend fun updateLastSeenAppVersion(version: String)

    suspend fun getLastSeenAppVersion(): String?
}
