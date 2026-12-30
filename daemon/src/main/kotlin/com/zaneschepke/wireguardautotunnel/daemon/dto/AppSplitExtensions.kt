package com.zaneschepke.wireguardautotunnel.daemon.dto

import com.wgtunnel.backend.model.split.AppMatch
import com.wgtunnel.backend.model.split.AppSplit
import com.wgtunnel.backend.model.split.AppSplitSupport
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.AppMatchDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.AppSplitDto
import com.zaneschepke.wireguardautotunnel.core.ipc.dto.AppSplitSupportDto

fun AppSplitDto.toCore(): AppSplit =
    AppSplit(
        mode =
            when (mode) {
                AppSplitDto.Mode.INCLUDE -> AppSplit.Mode.INCLUDE
                AppSplitDto.Mode.EXCLUDE -> AppSplit.Mode.EXCLUDE
                null -> null
            },
        // A list without a mode would be refused, so it's dropped. The block list still applies
        apps =
            if (mode == null) emptyList()
            else
                apps.map { (val kind, val value) ->
                    AppMatch(
                        kind,
                        value,
                    )
                },
        block = block.map { (val kind, val value) -> AppMatch(kind, value) },
    )

fun AppSplit.toDto(): AppSplitDto =
    AppSplitDto(
        mode =
            when (mode) {
                AppSplit.Mode.INCLUDE -> AppSplitDto.Mode.INCLUDE
                AppSplit.Mode.EXCLUDE -> AppSplitDto.Mode.EXCLUDE
                null -> null
            },
        apps = apps.map { (val kind, val value) -> AppMatchDto(kind, value) },
        block = block.map { (val kind, val value) -> AppMatchDto(kind, value) },
    )

fun AppSplitSupport.toDto(): AppSplitSupportDto =
    AppSplitSupportDto(
        supported = supported,
        reason = reason?.name?.lowercase(),
    )
