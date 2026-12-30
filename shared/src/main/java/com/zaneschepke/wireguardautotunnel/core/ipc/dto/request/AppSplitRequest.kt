package com.zaneschepke.wireguardautotunnel.core.ipc.dto.request

import com.zaneschepke.wireguardautotunnel.core.ipc.dto.AppSplitDto
import kotlinx.serialization.Serializable

@Serializable data class AppSplitRequest(val appSplit: AppSplitDto?)
