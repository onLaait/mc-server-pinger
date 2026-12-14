package io.github.onlaait.mcserverpinger.address

import io.github.onlaait.mcserverpinger.logger
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.UnknownHostException

object AddressResolver {

    fun resolve(address: ServerAddress): List<InetSocketAddress>? {
        try {
            val inetAddresses = InetAddress.getAllByName(address.address)
            return inetAddresses.map { InetSocketAddress(it, address.port) }
        } catch (_: UnknownHostException) {
            logger.debug("Couldn't resolve server ${address.address} address")
            return null
        }
    }
}