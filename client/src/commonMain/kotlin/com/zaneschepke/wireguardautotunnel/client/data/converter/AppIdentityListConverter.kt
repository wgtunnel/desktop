package com.zaneschepke.wireguardautotunnel.client.data.converter

import androidx.room3.ColumnTypeConverter
import co.touchlab.kermit.Logger
import com.zaneschepke.wireguardautotunnel.client.domain.model.AppIdentity
import kotlinx.serialization.json.Json

class AppIdentityListConverter {
    @ColumnTypeConverter fun toColumn(value: List<AppIdentity>): String = json.encodeToString(value)

    @ColumnTypeConverter
    fun fromColumn(value: String): List<AppIdentity> {
        if (value.isBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<AppIdentity>>(value) }
            .onFailure { Logger.withTag("AppIdentityList").e(it) { "Unreadable app list" } }
            .getOrDefault(emptyList())
    }

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
    }
}
