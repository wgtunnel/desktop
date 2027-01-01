package com.zaneschepke.wireguardautotunnel.client.data.service

import com.zaneschepke.wireguardautotunnel.client.service.PingService
import com.zaneschepke.wireguardautotunnel.core.ipc.Routes
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.PingResultsDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.request.PingRequest
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.http.*

class UdsPingService(private val client: HttpClient) : PingService {
    override suspend fun ping(hosts: List<String>): Result<Map<String, Double?>> = safeDaemonCall {
        client
            .post(Routes.BACKEND_PING) {
                contentType(ContentType.Application.Json)
                setBody(PingRequest(hosts))
            }
            .body<PingResultsDto>()
            .latencies
    }
}
