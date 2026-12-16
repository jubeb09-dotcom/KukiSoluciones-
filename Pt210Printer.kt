package com.kukisoluciones.app

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.Context
import java.util.UUID

/**
 * Bluetooth Classic SPP helper for GOOJPRT PT-210_UB.
 * The printer self-test reports ESC command mode and Bluetooth name PT210_A834.
 */
object Pt210Printer {
    private val sppUuid: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    @SuppressLint("MissingPermission")
    fun printTest(context: Context): String {
        val adapter = BluetoothAdapter.getDefaultAdapter()
            ?: return "Este dispositivo no tiene Bluetooth."
        if (!adapter.isEnabled) return "Activa el Bluetooth del teléfono."
        val device = adapter.bondedDevices.firstOrNull {
            val n = it.name.orEmpty().uppercase()
            n.contains("PT210") || n.contains("PT-210")
        } ?: return "No encuentro PT210_A834. Vincula la impresora en Ajustes > Bluetooth usando PIN 0000."

        var socket: BluetoothSocket? = null
        return try {
            adapter.cancelDiscovery()
            socket = device.createRfcommSocketToServiceRecord(sppUuid)
            socket.connect()
            val out = socket.outputStream
            // ESC/POS-compatible basic ESC commands; no cutter command is sent.
            out.write(byteArrayOf(0x1B, 0x40)) // initialize
            out.write(byteArrayOf(0x1B, 0x61, 0x01)) // center
            out.write(byteArrayOf(0x1B, 0x45, 0x01)) // bold on
            out.write("KUKI SOLUCIONES\n".toByteArray(Charsets.US_ASCII))
            out.write(byteArrayOf(0x1B, 0x45, 0x00))
            out.write("PRUEBA DE IMPRESION\n".toByteArray(Charsets.US_ASCII))
            out.write("------------------------------\n".toByteArray(Charsets.US_ASCII))
            out.write(byteArrayOf(0x1B, 0x61, 0x00))
            out.write("Impresora: PT210_A834\n".toByteArray(Charsets.US_ASCII))
            out.write("Conexion Bluetooth OK\n".toByteArray(Charsets.US_ASCII))
            out.write("Comandos ESC detectados\n\n\n".toByteArray(Charsets.US_ASCII))
            out.flush()
            "Prueba enviada a ${device.name}."
        } catch (e: Exception) {
            "No se pudo imprimir: ${e.localizedMessage ?: "error Bluetooth"}"
        } finally {
            try { socket?.close() } catch (_: Exception) { }
        }
    }
}
