package com.mindera.lodge.appenders

// Dynamic, because kotlin.js.Console doesn't declare debug.
internal actual fun writeToConsole(level: ConsoleLevel, message: String) {
    console.asDynamic()[level.method](message)
}
