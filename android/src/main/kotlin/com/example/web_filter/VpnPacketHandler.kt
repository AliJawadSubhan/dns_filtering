package com.example.web_filter

import android.util.Log
import org.xbill.DNS.*
import org.xbill.DNS.Rcode
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.nio.ByteBuffer

class VpnPacketHandler(
    private val input: FileInputStream,
    private val output: FileOutputStream,
    private val blockedDomains: Set<String>
) : Runnable {

    private val TAG = "VPN_CORE"
    private val DNS_SERVER = "8.8.8.8"

    override fun run() {
        val buffer = ByteBuffer.allocate(16384)
        val socket = DatagramSocket()
        
        if (MyVpnService.protectSocket(socket) != true) {
            Log.e(TAG, "Could not protect socket. VPN will loop!")
        }
        
        socket.soTimeout = 2500 

        try {
            while (!Thread.interrupted()) {
                val read = input.read(buffer.array())
                if (read <= 0) continue

                val packet = buffer.array()
                val protocol = packet[9].toInt() and 0xFF
                
                if (protocol == 17) { // UDP
                    val destPort = ((packet[22].toInt() and 0xFF) shl 8) or (packet[23].toInt() and 0xFF)
                    if (destPort == 53) {
                        handleDnsPacket(packet, read, socket)
                    }
                }
                buffer.clear()
            }
        } catch (e: Exception) {
            Log.e(TAG, "VPN loop error: ${e.message}")
        } finally {
            socket.close()
        }
    }

    private fun handleDnsPacket(packet: ByteArray, length: Int, socket: DatagramSocket) {
        try {
            val clientIp = packet.copyOfRange(12, 16)
            val dnsServerIp = packet.copyOfRange(16, 20)
            val clientPort = packet.copyOfRange(20, 22)
            val dnsPort = packet.copyOfRange(22, 24)
            val dnsPayload = packet.copyOfRange(28, length)

            // 1. Parse DNS Message and check blocking
            val dnsMessage = Message(dnsPayload)
            val domain = dnsMessage.question?.name?.toString(true)?.lowercase()?.removeSuffix(".") ?: ""
            
            // Check if domain or its parent (e.g. www.bad.com -> bad.com) is in list
            val isBlocked = blockedDomains.any { blocked -> 
                domain == blocked || domain.endsWith(".$blocked") 
            }

            if (isBlocked) {
                Log.i(TAG, "🚫 BLOCKED: $domain")
                sendErrorResponse(dnsServerIp, clientIp, dnsPort, clientPort, dnsMessage)
                return
            }

            Log.i(TAG, "📡 ALLOWED: $domain")

            // 2. Forward to real upstream DNS
            val address = InetAddress.getByName(DNS_SERVER)
            val outPacket = DatagramPacket(dnsPayload, dnsPayload.size, address, 53)
            socket.send(outPacket)

            // 3. Receive Response
            val responseBuffer = ByteArray(1024)
            val inPacket = DatagramPacket(responseBuffer, responseBuffer.size)
            socket.receive(inPacket)

            // 4. Wrap and send back to phone
            val dnsResponseData = inPacket.data.copyOfRange(0, inPacket.length)
            val fullIpPacket = buildResponsePacket(dnsServerIp, clientIp, dnsPort, clientPort, dnsResponseData)
            output.write(fullIpPacket)
            output.flush()
            
        } catch (e: Exception) {
            Log.e(TAG, "DNS Forwarding Error: ${e.message}")
        }
    }

    /**
     * Sends a DNS REFUSED response back to the client immediately.
     */
    private fun sendErrorResponse(srcIp: ByteArray, dstIp: ByteArray, srcPort: ByteArray, dstPort: ByteArray, request: Message) {
        val response = Message(request.header.id)
        response.header.setFlag(Flags.QR.toInt()) 
        response.header.setFlag(Flags.RA.toInt()) 
        response.addRecord(request.question, Section.QUESTION)
        response.header.rcode = Rcode.REFUSED 

        val dnsData = response.toWire()
        val fullIpPacket = buildResponsePacket(srcIp, dstIp, srcPort, dstPort, dnsData)
        output.write(fullIpPacket)
        output.flush()
    }

    private fun buildResponsePacket(srcIp: ByteArray, dstIp: ByteArray, srcPort: ByteArray, dstPort: ByteArray, payload: ByteArray): ByteArray {
        val totalLen = 20 + 8 + payload.size
        val buffer = ByteBuffer.allocate(totalLen)

        // IP Header
        buffer.put(0x45.toByte())
        buffer.put(0x00.toByte())
        buffer.putShort(totalLen.toShort())
        buffer.putShort(0.toShort())
        buffer.putShort(0x4000.toShort())
        buffer.put(64.toByte())
        buffer.put(17.toByte())
        buffer.putShort(0.toShort())
        buffer.put(srcIp)
        buffer.put(dstIp)

        val checksum = calculateChecksum(buffer.array(), 0, 20)
        buffer.putShort(10, checksum)

        // UDP Header
        buffer.put(srcPort)
        buffer.put(dstPort)
        buffer.putShort((8 + payload.size).toShort())
        buffer.putShort(0.toShort())

        // Payload
        buffer.put(payload)

        return buffer.array()
    }

    private fun calculateChecksum(buf: ByteArray, offset: Int, length: Int): Short {
        var sum = 0
        var i = offset
        while (i < offset + length) {
            val word = ((buf[i].toInt() and 0xFF) shl 8) or (buf[i + 1].toInt() and 0xFF)
            sum += word
            i += 2
        }
        while (sum shr 16 != 0) {
            sum = (sum and 0xFFFF) + (sum shr 16)
        }
        return (sum.inv()).toShort()
    }
}