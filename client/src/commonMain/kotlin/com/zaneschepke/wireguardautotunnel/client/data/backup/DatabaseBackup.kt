package com.zaneschepke.wireguardautotunnel.client.data.backup

import androidx.room3.useWriterConnection
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import co.touchlab.kermit.Logger
import com.wgtunnel.backup.BackupArchive
import com.wgtunnel.backup.BackupManifest
import com.wgtunnel.backup.DecodedBackup
import com.zaneschepke.wireguardautotunnel.client.data.AppDatabase
import com.zaneschepke.wireguardautotunnel.client.data.ENCRYPTED_COLUMNS
import com.zaneschepke.wireguardautotunnel.core.crypto.Crypto
import java.io.File
import java.io.OutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.nio.file.attribute.PosixFilePermissions
import javax.crypto.SecretKey
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface RestoreStage {
    data object Staged : RestoreStage

    data object WrongPassword : RestoreStage

    data object InvalidFile : RestoreStage

    data object NewerVersion : RestoreStage

    data object WrongPlatform : RestoreStage

    data object Failed : RestoreStage
}

/** Scratch folders next to the database, holding tunnel private keys in the clear while in use. */
internal const val SCRATCH_DIR_PREFIX = "backup-"

/**
 * Backups hold the database with the keyring-encrypted columns decrypted, so a new install, with
 * its own keyring key, can restore them. The backup password is the only encryption on them.
 */
class DatabaseBackup(
    private val database: AppDatabase,
    private val secretKey: SecretKey,
    private val dbFile: File,
    private val appVersion: String,
) {
    private val log = Logger.withTag("DatabaseBackup")

    suspend fun write(out: OutputStream, password: String?) =
        withContext(Dispatchers.IO) {
            withScratchDir { dir ->
                val snapshot = File(dir, "snapshot.db")
                // A consistent copy of the live database, WAL included, without closing it
                database.useWriterConnection { connection ->
                    connection.usePrepared("VACUUM INTO ?") {
                        it.bindText(1, snapshot.absolutePath)
                        it.step()
                    }
                }
                BundledSQLiteDriver().open(snapshot.absolutePath).use { connection ->
                    connection.transformEncryptedColumns {
                        Crypto.decryptWithMasterKey(it, secretKey)
                    }
                }
                val bytes = snapshot.readBytes()
                val version =
                    checkNotNull(BackupArchive.sqliteUserVersion(bytes)) { "snapshot not SQLite" }
                val manifest =
                    BackupManifest(
                        platform = BackupArchive.PLATFORM_DESKTOP,
                        schemaVersion = version,
                        appVersionName = appVersion,
                        os = BackupOs.current,
                    )
                BackupArchive.write(out, bytes, manifest, password)
            }
        }

    /**
     * Checks a backup and stages it to replace the database on the next start (see
     * [DatabaseRestore.applyPending]). Its columns are encrypted with this app's key first.
     */
    suspend fun stage(bytes: ByteArray, displayName: String?, password: String?): RestoreStage =
        withContext(Dispatchers.IO) {
            val decoded =
                try {
                    BackupArchive.read(
                        bytes,
                        displayName,
                        password,
                        BackupArchive.PLATFORM_DESKTOP,
                        liveSchemaVersion(),
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    // Errors too, a file can ask for more KDF memory than the heap has
                    log.e(e) { "Reading the backup failed" }
                    return@withContext RestoreStage.Failed
                }
            val backup =
                when (decoded) {
                    is DecodedBackup.Ok -> decoded
                    DecodedBackup.WrongPassword -> return@withContext RestoreStage.WrongPassword
                    DecodedBackup.Invalid -> return@withContext RestoreStage.InvalidFile
                    DecodedBackup.NewerVersion -> return@withContext RestoreStage.NewerVersion
                    DecodedBackup.WrongPlatform -> return@withContext RestoreStage.WrongPlatform
                }
            val manifest = backup.manifest
            runCatching {
                withScratchDir { dir ->
                    val restored = File(dir, "restored.db")
                    restored.writeBytes(backup.database)
                    BundledSQLiteDriver().open(restored.absolutePath).use { connection ->
                        check(connection.quickCheck()) { "restored database is corrupt" }
                        if (!BackupOs.appRulesApply(manifest?.os)) {
                            log.i {
                                "Backup is from ${manifest?.os ?: "another system"}, clearing app rules"
                            }
                            connection.clearAppRules()
                        }
                        connection.transformEncryptedColumns {
                            Crypto.encryptWithMasterKey(it, secretKey)
                        }
                        connection.execSQL("PRAGMA journal_mode = DELETE")
                    }
                    // Copied next to the database first, so the final rename can't cross
                    // file systems and leave half a file behind
                    val staged = DatabaseRestore.stagedFile(dbFile)
                    val partial = File(staged.path + ".tmp")
                    try {
                        Files.copy(
                            restored.toPath(),
                            partial.toPath(),
                            StandardCopyOption.REPLACE_EXISTING,
                        )
                        Files.move(
                            partial.toPath(),
                            staged.toPath(),
                            StandardCopyOption.REPLACE_EXISTING,
                            StandardCopyOption.ATOMIC_MOVE,
                        )
                    } finally {
                        // Already gone after the move, only left over when it failed
                        partial.delete()
                    }
                }
                RestoreStage.Staged
            }
                .getOrElse {
                    log.e(it) { "Staging the restore failed" }
                    RestoreStage.Failed
                }
        }

    /** Drops a staged restore, for when stopping tunnels before the restart fails. */
    fun cancelStaged() {
        DatabaseRestore.stagedFile(dbFile).delete()
    }

    private suspend fun liveSchemaVersion(): Int = database.useWriterConnection { connection ->
        connection.usePrepared("PRAGMA user_version") {
            it.step()
            it.getInt(0)
        }
    }

    // The scratch copies hold tunnel private keys in the clear, so only the owner can read them
    private inline fun <T> withScratchDir(block: (File) -> T): T {
        val dir = runCatching {
            Files.createTempDirectory(
                dbFile.parentFile.toPath(),
                SCRATCH_DIR_PREFIX,
                PosixFilePermissions.asFileAttribute(
                    PosixFilePermissions.fromString("rwx------"),
                ),
            )
        }
        // Windows has no POSIX permissions, the app data folder is already per user
        .getOrElse { Files.createTempDirectory(dbFile.parentFile.toPath(), SCRATCH_DIR_PREFIX) }
            .toFile()
        try {
            return block(dir)
        } finally {
            dir.deleteRecursively()
        }
    }
}

private fun SQLiteConnection.quickCheck(): Boolean =
    prepare("PRAGMA quick_check").use { it.step() && it.getText(0) == "ok" }

private fun SQLiteConnection.transformEncryptedColumns(transform: (String) -> String) {
    execSQL("BEGIN IMMEDIATE")
    try {
        ENCRYPTED_COLUMNS.forEach { (table, column) ->
            // Older schemas may not have every column yet
            if (!hasColumn(table, column)) return@forEach
            val rows = buildList {
                prepare("SELECT rowid, $column FROM $table WHERE $column IS NOT NULL").use {
                    while (it.step()) add(it.getLong(0) to it.getText(1))
                }
            }
            prepare("UPDATE $table SET $column = ? WHERE rowid = ?").use { statement ->
                rows.forEach { [rowId, value] ->
                    statement.bindText(1, transform(value))
                    statement.bindLong(2, rowId)
                    statement.step()
                    statement.reset()
                }
            }
        }
        execSQL("COMMIT")
    } catch (error: Throwable) {
        execSQL("ROLLBACK")
        throw error
    }
}

/**
 * Turns split tunneling off for every tunnel and empties the block list, so every app uses the
 * tunnel. For backups from another system, whose app rules would never match a program here.
 */
internal fun SQLiteConnection.clearAppRules() {
    // Older schemas may not have app rules yet
    if (hasColumn("tunnel_config", "app_split_mode")) {
        execSQL("UPDATE tunnel_config SET app_split_mode = 0, app_split_apps = '[]'")
    }
    if (hasColumn("general_settings", "blocked_apps")) {
        execSQL("UPDATE general_settings SET blocked_apps = ''")
    }
}

private fun SQLiteConnection.hasColumn(table: String, column: String): Boolean =
    prepare("SELECT 1 FROM pragma_table_info(?) WHERE name = ?").use {
        it.bindText(1, table)
        it.bindText(2, column)
        it.step()
    }
