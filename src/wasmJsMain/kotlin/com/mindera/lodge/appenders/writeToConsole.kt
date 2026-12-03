package com.mindera.lodge.appenders

internal actual fun writeToConsole(level: ConsoleLevel, message: String) {
    when (level) {
        ConsoleLevel.DEBUG -> consoleDebug(message)
        ConsoleLevel.INFO -> consoleInfo(message)
        ConsoleLevel.WARN -> consoleWarn(message)
        ConsoleLevel.ERROR -> consoleError(message)
    }
}

@JsFun("(message) => console.debug(message)")
private external fun consoleDebug(message: String)

@JsFun("(message) => console.info(message)")
private external fun consoleInfo(message: String)

@JsFun("(message) => console.warn(message)")
private external fun consoleWarn(message: String)

@JsFun("(message) => console.error(message)")
private external fun consoleError(message: String)
