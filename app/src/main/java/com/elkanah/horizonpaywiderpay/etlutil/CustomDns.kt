package com.elkanah.horizonpaywiderpay.etlutil

import okhttp3.Dns
import java.net.InetAddress
import java.net.UnknownHostException

class CustomDns(private val fallbackDns: List<String>) : Dns {

    override fun lookup(hostname: String): List<InetAddress> {
        return try {
            // Try the system's default DNS resolution
            Dns.SYSTEM.lookup(hostname)
        } catch (e: UnknownHostException) {
            // Fallback to custom DNS if system DNS fails
            fallbackDns.flatMap { dnsServer ->
                try {
                    val inetAddress = InetAddress.getAllByName(dnsServer)
                    inetAddress.toList()
                } catch (e: Exception) {
                    emptyList()
                }
            }
        }
    }
}
