package com.zaneschepke.wireguardautotunnel.desktop.util

import com.wgtunnel.parser.Config
import com.zaneschepke.wireguardautotunnel.client.domain.model.TunnelConfig
import com.zaneschepke.wireguardautotunnel.client.domain.repository.TunnelRepository

sealed interface RenameResult {
    data class Renamed(val tunnel: TunnelConfig) : RenameResult

    data object Empty : RenameResult

    data class Taken(val name: String) : RenameResult
}

/** Saves a new name right away, keeping the config's name comment in step. */
suspend fun TunnelRepository.rename(id: Long, newName: String): RenameResult {
    val name = newName.trim()
    if (name.isEmpty()) return RenameResult.Empty
    val tunnel = getById(id) ?: return RenameResult.Empty
    if (name == tunnel.name) return RenameResult.Renamed(tunnel)
    val other = getTunnelByName(name)
    if (other != null && other.id != id) return RenameResult.Taken(name)
    val renamed = tunnel.copy(name = name, quickConfig = withNameComment(tunnel.quickConfig, name))
    save(renamed)
    return RenameResult.Renamed(renamed)
}

/** The config text with its name comment set, or unchanged if it doesn't parse. */
private fun withNameComment(quickConfig: String, name: String): String = runCatching {
    Config.parseQuickString(quickConfig).withName(name).asQuickString()
}
    .getOrDefault(quickConfig)

private val nameComment = Regex("""^(\s*#\s*Name\s*=\s*)(.*?)\s*$""", RegexOption.IGNORE_CASE)

/**
 * Swaps only the name comment line in text being edited, so an unsaved draft keeps its formatting.
 * A comment naming something else is left alone, as that's an edit of its own.
 */
fun replaceNameComment(text: String, oldName: String, newName: String): String =
    text.lines().joinToString("\n") { line ->
        val match = nameComment.matchEntire(line)
        if (match != null && match.groupValues[2] == oldName) match.groupValues[1] + newName
        else line
    }
