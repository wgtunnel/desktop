package com.zaneschepke.wireguardautotunnel.client.data

import androidx.room3.RoomDatabase
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

class DatabaseCallback(private val databaseProvider: Lazy<AppDatabase>) : RoomDatabase.Callback() {
    override suspend fun onCreate(connection: SQLiteConnection) {
        super.onCreate(connection)
        connection.execSQL("INSERT INTO lockdown_settings DEFAULT VALUES")
        connection.execSQL("INSERT INTO general_settings DEFAULT VALUES")
        connection.execSQL("INSERT INTO display_settings DEFAULT VALUES")
        connection.execSQL("INSERT INTO dns_settings DEFAULT VALUES")
        connection.execSQL("INSERT INTO monitoring_settings DEFAULT VALUES")
        connection.execSQL("INSERT INTO proxy_settings DEFAULT VALUES")
        connection.execSQL("INSERT INTO auto_tunnel_settings DEFAULT VALUES")
    }
}
