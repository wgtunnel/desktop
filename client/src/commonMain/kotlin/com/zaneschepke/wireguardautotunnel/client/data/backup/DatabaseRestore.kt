package com.zaneschepke.wireguardautotunnel.client.data.backup

import co.touchlab.kermit.Logger
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Puts a staged restore in place before anything opens the database. */
object DatabaseRestore {
    private val log = Logger.withTag("DatabaseRestore")

    @Volatile private var checked = false

    fun stagedFile(dbFile: File): File = File(dbFile.parentFile, "${dbFile.name}.restore")

    /**
     * Left by an applied restore until the daemon has taken the restored settings. A file, so it
     * survives the app closing before the daemon is reachable.
     */
    fun resyncMarker(dbFile: File): File = File(dbFile.parentFile, "${dbFile.name}.resync")

    @Synchronized
    fun applyPending(dbFile: File) {
        if (checked) return
        checked = true
        deleteLeftoverScratchDirs(dbFile)
        // The old database's WAL would otherwise be replayed onto the restored file. Moved aside
        // rather than deleted, so a failed swap leaves the old database whole.
        val sideFiles =
            listOf("-wal", "-shm", "-journal").map {
                File(dbFile.path + it) to File(dbFile.path + it + ".old")
            }
        val staged = stagedFile(dbFile)
        if (!staged.exists()) {
            // Only left by a swap that finished
            sideFiles.forEach { (_, aside) -> aside.delete() }
            return
        }
        // A swap interrupted before the move, the old database still needs these
        sideFiles.forEach { (live, aside) ->
            if (aside.exists() && !live.exists()) {
                runCatching { move(aside, live) }
                    .onFailure { log.e(it) { "Could not put back $live" } }
            }
        }

        // Written first, so a crash right after the swap still resyncs
        val markerCreated = runCatching { resyncMarker(dbFile).createNewFile() }.getOrDefault(false)
        try {
            sideFiles.forEach { (live, aside) -> if (live.exists()) move(live, aside) }
            Files.move(
                staged.toPath(),
                dbFile.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE,
            )
        } catch (e: Exception) {
            // Tried again on the next start
            log.e(e) { "Failed to apply the restored database" }
            sideFiles.forEach { (live, aside) ->
                if (aside.exists())
                    runCatching { move(aside, live) }
                        .onFailure { log.e(it) { "Could not put back $live" } }
            }
            if (markerCreated) resyncMarker(dbFile).delete()
            return
        }
        sideFiles.forEach { (_, aside) -> aside.delete() }
        log.i { "Applied a restored database" }
    }

    /** Left by a backup or restore the app was closed or crashed during. */
    private fun deleteLeftoverScratchDirs(dbFile: File) {
        dbFile.parentFile
            ?.listFiles { file -> file.isDirectory && file.name.startsWith(SCRATCH_DIR_PREFIX) }
            ?.forEach { dir ->
                if (dir.deleteRecursively()) log.i { "Deleted a leftover backup folder" }
                else log.w { "Could not delete the leftover backup folder $dir" }
            }
    }

    private fun move(from: File, to: File) {
        Files.move(from.toPath(), to.toPath(), StandardCopyOption.REPLACE_EXISTING)
    }
}
