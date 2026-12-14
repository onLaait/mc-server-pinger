package io.github.onlaait.mcserverpingerimpl

import io.github.onlaait.mcserverpinger.ServerPinger
import io.github.onlaait.mcserverpingerimpl.pingresult.PingFailResult
import io.github.onlaait.mcserverpingerimpl.pingresult.PingResult
import io.github.onlaait.mcserverpingerimpl.pingresult.PingSuccessResult
import io.github.onlaait.mcserverpingerimpl.pingresult.PingSuccessResult.Players
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer
import java.io.IOException
import java.net.UnknownHostException
import java.util.concurrent.Executors
import kotlin.math.max

class Server(val address: String) : AutoCloseable {

    private companion object {
        const val PING_COOLDOWN: Long = 5000
        const val OFFLINE_PING_COOLDOWN: Long = 60000
        const val OFFLINE_TIME: Long = 5 * 60000

        val VALID_ONLINE_RANGE = 1..5000
        const val MODERATE_ONLINE = 50
        val USERNAME_RGX = Regex("""^(§[\da-fk-o])*\w{3,16}(§[\da-fk-o])*$""")
        val WHITESPACES_RGX = Regex("""\s+""")
    }

    private var thread: Thread? = null
    private val executor = Executors.newThreadPerTaskExecutor(
        Thread.ofVirtual().name("Server($address)-ping").factory()
    )
    private val pinger = ServerPinger(address)
    private val playersCache = mutableMapOf<String, Double>()
    var result: PingResult? = null
        private set
    private var lastOnlineTime: Long = 0

    init {
        thread = Thread.ofVirtual().name("Server($address)").start {
            lastOnlineTime = System.currentTimeMillis() - max(0, OFFLINE_TIME - 30000)
            try {
                while (true) {
                    executor.execute {
                        try {
                            ping()
                        } catch (_: InterruptedException) {
                        } catch (e: Exception) {
                            logger.error("Exception in ping", e)
                            result = PingFailResult(address = address, error = e::class)
                            close()
                        }
                    }
                    Thread.sleep(if (System.currentTimeMillis() - lastOnlineTime > OFFLINE_TIME) OFFLINE_PING_COOLDOWN else PING_COOLDOWN)
                }
            } catch (_: InterruptedException) {
            }
        }
    }

    private fun ping() {
        val res =
            try {
                pinger.ping()
            } catch (e: IOException) {
                result =
                    if (e is UnknownHostException) {
                        PingFailResult(address = address, error = e::class)
                    } else {
                        null
                    }
                return
            }
        lastOnlineTime = System.currentTimeMillis()

        val players = res.players
        val online = players.online
        val max = players.max
        val sample = players.sample
        val version = res.version.name
        val motd = res.description.let {
            if (it != null) {
                PlainTextComponentSerializer.plainText().serialize(it).replace(WHITESPACES_RGX, " ")
            } else {
                null
            }
        }

        val list =
            if (sample.isEmpty()) {
                emptyList()
            } else {
                val isOnlineValid = online in VALID_ONLINE_RANGE && sample.size <= online!!
                val pFail = 1.0 - sample.size / (if (isOnlineValid) online else MODERATE_ONLINE).toDouble()
                playersCache.entries.removeIf { e ->
                    e.setValue(e.value * pFail)
                    e.value < 0.01
                }
                val list = mutableListOf<String>()
                var nAnonymous = 0
                for (player in sample) {
                    val name = player.name
                    if (USERNAME_RGX.matches(name)) {
                        playersCache[name] = 1.0
                    } else {
                        if (name == "Anonymous Player") {
                            nAnonymous++
                        } else if (name.isNotBlank()) {
                            list += name
                        }
                    }
                }
                if (isOnlineValid) {
                    val excess = playersCache.size + nAnonymous - online
                    if (excess > 0) {
                        val oldPlayers = playersCache.filter { it.value != 1.0 }
                        for (r in 1..excess) {
                            val oldestPlayer = oldPlayers.minByOrNull { it.value } ?: break
                            playersCache -= oldestPlayer.key
                        }
                    }
                }
                list += playersCache.map { it.key }.sorted()
                list
            }

        result = PingSuccessResult(
            address = address,
            players = Players(
                max = max,
                online = online,
                list = list
            ),
            version = version,
            motd = motd
        )
    }

    override fun close() {
        thread?.interrupt()
        executor.shutdownNow()
    }
}