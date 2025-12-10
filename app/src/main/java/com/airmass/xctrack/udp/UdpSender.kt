package com.airmass.xctrack.udp

import android.util.Log
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.util.concurrent.Executors

/**
 * UDP sender for transmitting NMEA data to XCTrack on localhost
 */
class UdpSender(private val port: Int) {

    companion object {
        private const val TAG = "UdpSender"
        private const val LOCALHOST = "127.0.0.1"
    }

    private var socket: DatagramSocket? = null
    private var targetAddress: InetAddress? = null
    private var isRunning = false
    private val executor = Executors.newSingleThreadExecutor()

    /**
     * Start UDP sender
     */
    fun start(): Boolean {
        return try {
            socket = DatagramSocket()
            targetAddress = InetAddress.getByName(LOCALHOST)
            isRunning = true
            Log.d(TAG, "UDP sender started on localhost:$port")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start UDP sender", e)
            false
        }
    }

    /**
     * Send NMEA data via UDP (runs on background thread)
     */
    fun sendData(data: String): Boolean {
        if (!isRunning || socket == null || targetAddress == null) {
            Log.w(TAG, "UDP sender not running")
            return false
        }

        executor.execute {
            try {
                val bytes = data.toByteArray()
                val packet = DatagramPacket(bytes, bytes.size, targetAddress, port)
                socket?.send(packet)
                Log.d(TAG, "Sent ${bytes.size} bytes to localhost:$port - Data: ${data.take(50)}...")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to send UDP data", e)
            }
        }
        return true
    }

    /**
     * Stop UDP sender
     */
    fun stop() {
        try {
            isRunning = false
            executor.shutdown()
            socket?.close()
            socket = null
            targetAddress = null
            Log.d(TAG, "UDP sender stopped")
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping UDP sender", e)
        }
    }

    /**
     * Check if UDP sender is running
     */
    fun isActive(): Boolean = isRunning && socket != null
}
