package com.zaneschepke.wireguardautotunnel.client.service

interface PingService {
    /**
     * Pings each host from the daemon. Maps a host to its average round trip in milliseconds, or to
     * null when it was unreachable.
     */
    suspend fun ping(hosts: List<String>): Result<Map<String, Double?>>
}
