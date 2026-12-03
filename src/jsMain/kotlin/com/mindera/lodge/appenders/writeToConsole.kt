package com.mindera.lodge.appenders

internal actual fun writeToConsole(level: ConsoleLevel, message: String) {
    when (level) {
        // kotlin.js.Console doesn't declare debug.
        ConsoleLevel.DEBUG -> console.asDynamic().debug(message)
        ConsoleLevel.INFO -> console.info(message)
        ConsoleLevel.WARN -> console.warn(message)
        ConsoleLevel.ERROR -> console.error(message)
    }
}
