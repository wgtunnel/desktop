package com.zaneschepke.wireguardautotunnel.desktop.util

import co.touchlab.kermit.Logger
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.extension
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.nameWithoutExtension
import io.github.vinceglb.filekit.path
import io.github.vinceglb.filekit.readBytes
import io.github.vinceglb.filekit.readString

sealed interface ImportEntry {
    val label: String

    data class Config(override val label: String, val name: String?, val content: String) :
        ImportEntry

    data class Failed(override val label: String, val problem: ImportProblem) : ImportEntry
}

enum class ImportProblem {
    UNREADABLE,
    UNSUPPORTED_TYPE,
    EMPTY,
}

object ConfigImport {
    private val log = Logger.withTag("ConfigImport")

    suspend fun read(files: List<PlatformFile>): List<ImportEntry> = files.flatMap { read(it) }

    private suspend fun read(file: PlatformFile): List<ImportEntry> {
        val label = file.name
        return when (file.extension.lowercase()) {
            FileUtils.CONF_FILE_EXTENSION ->
                runCatching { file.readString() }
                    .fold(
                        onSuccess = { listOf(config(label, file.nameWithoutExtension, it)) },
                        onFailure = { listOf(unreadable(file, it)) },
                    )

            FileUtils.ZIP_FILE_EXTENSION ->
                runCatching { FileUtils.readConfigsFromZip(file.readBytes()) }
                    .fold(
                        onSuccess = { entries ->
                            entries
                                .map { (content, name) -> config("$label/$name", name, content) }
                                .ifEmpty { listOf(ImportEntry.Failed(label, ImportProblem.EMPTY)) }
                        },
                        onFailure = { listOf(unreadable(file, it)) },
                    )

            else -> {
                log.w { "Not importing ${file.path}: unsupported type" }
                listOf(ImportEntry.Failed(label, ImportProblem.UNSUPPORTED_TYPE))
            }
        }
    }

    fun fromText(label: String, text: String?): ImportEntry = config(label, null, text.orEmpty())

    private fun config(label: String, name: String?, content: String): ImportEntry =
        if (content.isBlank()) ImportEntry.Failed(label, ImportProblem.EMPTY)
        else ImportEntry.Config(label, name, content)

    private fun unreadable(file: PlatformFile, error: Throwable): ImportEntry {
        log.e(error) { "Could not read ${file.path}" }
        return ImportEntry.Failed(file.name, ImportProblem.UNREADABLE)
    }
}
