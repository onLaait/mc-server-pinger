package io.github.onlaait.mcserverpingerimpl

import com.github.ajalt.mordant.rendering.AnsiLevel
import com.github.ajalt.mordant.terminal.Terminal

object TerminalUtils {

    private val clearFun =
        if (System.getProperty("os.name").contains("Windows")) {
            {
                ProcessBuilder("cmd", "/c", "cls").inheritIO().start().waitFor()
            }
        } else {
            {
                kotlin.io.print("\u001b[H\u001b[2J")
                System.out.flush()
            }
        }

    private val terminal = Terminal(AnsiLevel.TRUECOLOR)

    fun print(s: String) {
        terminal.print(s)
    }

    fun hideCursor() {
        terminal.cursor.hide()
    }

    fun clear() {
        clearFun()
    }
}