package com.zaneschepke.wireguardautotunnel.client.data

import androidx.room3.executeSQL
import androidx.room3.immediateTransaction
import androidx.room3.useWriterConnection

// Clears everything encrypted with the database key, for when that key is gone for good. With
// nothing left to protect, the next key lookup creates a new one. Other settings are kept.
class EncryptedDataReset(private val database: AppDatabase) {

    suspend fun clear() {
        database.useWriterConnection { connection ->
            connection.immediateTransaction {
                // A proxy that loses its credentials goes back to localhost, so it can't be left
                // open on the network it was bound to.
                executeSQL(
                    "UPDATE proxy_settings SET socks5_proxy_bind_address = NULL, " +
                        "http_proxy_bind_address = NULL WHERE " +
                        encryptedTables.getValue("proxy_settings").anySetCondition(),
                )
                ENCRYPTED_COLUMNS.forEach { column ->
                    executeSQL(
                        if (column.nullable) {
                            "UPDATE ${column.table} SET ${column.column} = NULL"
                        } else {
                            "DELETE FROM ${column.table}"
                        },
                    )
                }
                // Groups only hold tunnels, which are gone now.
                executeSQL("DELETE FROM tunnel_group")
            }
        }
    }
}
