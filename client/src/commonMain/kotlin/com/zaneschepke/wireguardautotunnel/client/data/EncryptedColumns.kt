package com.zaneschepke.wireguardautotunnel.client.data

// Every column stored with AppKeyringConverter. Add new ones here so the key guard and Start fresh
// cover them.
internal data class EncryptedColumn(val table: String, val column: String, val nullable: Boolean)

internal val ENCRYPTED_COLUMNS =
    listOf(
        EncryptedColumn("tunnel_config", "quick_config", nullable = false),
        EncryptedColumn("proxy_settings", "proxy_username", nullable = true),
        EncryptedColumn("proxy_settings", "proxy_password", nullable = true),
    )

internal val encryptedTables: Map<String, List<EncryptedColumn>> = ENCRYPTED_COLUMNS.groupBy {
    it.table
}

internal fun List<EncryptedColumn>.anySetCondition(): String =
    joinToString(" OR ") { "${it.column} IS NOT NULL" }
