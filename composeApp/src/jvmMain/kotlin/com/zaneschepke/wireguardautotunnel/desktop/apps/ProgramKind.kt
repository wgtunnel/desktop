package com.zaneschepke.wireguardautotunnel.desktop.apps

sealed interface ProgramKind {
    data object Native : ProgramKind

    /** Runs other programs (python3, bash, electron), so matching it matches all of them. */
    data object Interpreter : ProgramKind

    /** A script: what runs is its interpreter, so the file itself never matches. */
    data object Script : ProgramKind

    data object NotAProgram : ProgramKind
}
