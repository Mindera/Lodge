package com.mindera.lodge.appenders

internal actual fun writeToConsole(level: ConsoleLevel, message: String) = consoleLog(level.method, message)

@JsFun("(method, message) => console[method](message)")
private external fun consoleLog(method: String, message: String)
