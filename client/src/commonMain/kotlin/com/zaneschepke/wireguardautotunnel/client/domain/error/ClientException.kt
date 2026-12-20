package com.zaneschepke.wireguardautotunnel.client.domain.error

import com.zaneschepke.wireguardautotunnel.core.ipc.dto.PortUnavailableDto

sealed class ClientException : Exception() {
    class BadRequestException(override val message: String) : ClientException()

    class ConflictException(override val message: String) : ClientException()

    class InternalServerError(override val message: String) : ClientException()

    class UnknownError(override val message: String) : ClientException()

    class UnauthorizedException(override val message: String) : ClientException()

    class DaemonCommsException : ClientException()

    /** Proxy mode was started with both the SOCKS5 and HTTP proxies disabled. */
    class ProxyBothDisabledException : ClientException()

    /** A proxy port the user set is taken by another app. */
    class PortUnavailableException(val portUnavailable: PortUnavailableDto) : ClientException()
}
