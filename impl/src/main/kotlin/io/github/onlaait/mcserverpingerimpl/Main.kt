package io.github.onlaait.mcserverpingerimpl

import io.github.onlaait.mcserverpingerimpl.pingresult.PingResult
import java.nio.file.attribute.FileTime
import kotlin.io.path.*

private const val CONSOLE_COOLDOWN: Long = 1000

private val servers = mutableListOf<Server>()

fun main() {
    Thread.setDefaultUncaughtExceptionHandler(DefaultExceptionHandler)

    Thread.ofVirtual().name("Printer").start { terminal() }
    server()
}

private fun terminal() {
    TerminalUtil.clear()
    TerminalUtil.hideCursor()
    var priorResults: List<PingResult>? = null
    while (true) {
        val results = servers.mapNotNull { it.result }
        if (priorResults != results) {
            val str =
                if (servers.isEmpty()) {
                    "Server list is empty"
                } else {
                    buildString {
                        appendLine()
                        results.forEach {
                            appendLine(it.encodeToString())
                        }
                    }
                }
            TerminalUtil.clear()
            TerminalUtil.print(str)
            priorResults = results
        }
        TerminalUtil.hideCursor()
        Thread.sleep(CONSOLE_COOLDOWN)
    }
}

private fun server() {
    val path = Path("servers.txt")
    if (!path.exists()) path.createFile()
    var priorModifiedTime: FileTime? = null
    while (true) {
        val lastModifiedTime = path.getLastModifiedTime()
        if (priorModifiedTime != lastModifiedTime) {
            val addr2Server = servers.associateByTo(mutableMapOf()) { it.address }
            servers.clear()
            for (line in path.readLines()) {
                if (line.isBlank()) continue
                val address = line.trim().lowercase()
                servers += addr2Server.getOrPut(address) { Server(address) }
            }
            for ((_, server) in addr2Server) {
                if (!servers.contains(server)) server.close()
            }
            priorModifiedTime = lastModifiedTime
        }
        Thread.sleep(500)
    }
}
