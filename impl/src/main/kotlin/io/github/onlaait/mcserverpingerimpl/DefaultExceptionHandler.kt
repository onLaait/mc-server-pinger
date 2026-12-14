package io.github.onlaait.mcserverpingerimpl

import kotlin.system.exitProcess

object DefaultExceptionHandler : Thread.UncaughtExceptionHandler {

    override fun uncaughtException(t: Thread, e: Throwable) {
        val stackTrace = e.stackTraceToString()
        logger.error(stackTrace)
        TerminalUtils.clear()
        println(stackTrace)
        exitProcess(1)
    }
}