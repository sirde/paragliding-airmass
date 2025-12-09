package com.airmass.xctrack.ble

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattServer
import android.bluetooth.BluetoothGattServerCallback
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.BluetoothLeAdvertiser
import android.content.Context
import android.content.pm.PackageManager
import android.os.ParcelUuid
import android.util.Log
import androidx.core.app.ActivityCompat
import java.util.UUID

/**
 * BLE Peripheral service that emulates an atmospheric sensor for XCTrack
 */
@SuppressLint("MissingPermission")
class BlePeripheralService(private val context: Context) {

    companion object {
        private const val TAG = "BlePeripheralService"

        // Common UART-like BLE service used by many sensors
        val SERVICE_UUID: UUID = UUID.fromString("0000FFE0-0000-1000-8000-00805F9B34FB")
        val CHARACTERISTIC_UUID: UUID = UUID.fromString("0000FFE1-0000-1000-8000-00805F9B34FB")

        private const val DEVICE_NAME = "AirMass Sensor"
    }

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager.adapter
    private var bluetoothGattServer: BluetoothGattServer? = null
    private var bluetoothLeAdvertiser: BluetoothLeAdvertiser? = null

    private val subscribedDevices = mutableSetOf<BluetoothDevice>()

    var onConnectionStateChanged: ((Boolean) -> Unit)? = null

    private val gattServerCallback = object : BluetoothGattServerCallback() {

        override fun onConnectionStateChange(
            device: BluetoothDevice,
            status: Int,
            newState: Int
        ) {
            super.onConnectionStateChange(device, status, newState)

            when (newState) {
                BluetoothGatt.STATE_CONNECTED -> {
                    Log.d(TAG, "Device connected: ${device.address}")
                    onConnectionStateChanged?.invoke(true)
                }
                BluetoothGatt.STATE_DISCONNECTED -> {
                    Log.d(TAG, "Device disconnected: ${device.address}")
                    subscribedDevices.remove(device)
                    if (subscribedDevices.isEmpty()) {
                        onConnectionStateChanged?.invoke(false)
                    }
                }
            }
        }

        override fun onCharacteristicReadRequest(
            device: BluetoothDevice,
            requestId: Int,
            offset: Int,
            characteristic: BluetoothGattCharacteristic
        ) {
            super.onCharacteristicReadRequest(device, requestId, offset, characteristic)

            if (characteristic.uuid == CHARACTERISTIC_UUID) {
                bluetoothGattServer?.sendResponse(
                    device,
                    requestId,
                    BluetoothGatt.GATT_SUCCESS,
                    0,
                    "AirMass".toByteArray()
                )
            }
        }

        override fun onDescriptorWriteRequest(
            device: BluetoothDevice,
            requestId: Int,
            descriptor: android.bluetooth.BluetoothGattDescriptor,
            preparedWrite: Boolean,
            responseNeeded: Boolean,
            offset: Int,
            value: ByteArray?
        ) {
            super.onDescriptorWriteRequest(device, requestId, descriptor, preparedWrite, responseNeeded, offset, value)

            if (responseNeeded) {
                bluetoothGattServer?.sendResponse(
                    device,
                    requestId,
                    BluetoothGatt.GATT_SUCCESS,
                    0,
                    null
                )
            }

            // Check if device is subscribing to notifications
            val characteristic = descriptor.characteristic
            if (characteristic.uuid == CHARACTERISTIC_UUID) {
                val isSubscribing = value?.contentEquals(
                    BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                ) ?: false

                if (isSubscribing) {
                    subscribedDevices.add(device)
                    Log.d(TAG, "Device subscribed: ${device.address}")
                } else {
                    subscribedDevices.remove(device)
                    Log.d(TAG, "Device unsubscribed: ${device.address}")
                }
            }
        }
    }

    private val advertiseCallback = object : AdvertiseCallback() {
        override fun onStartSuccess(settingsInEffect: AdvertiseSettings) {
            super.onStartSuccess(settingsInEffect)
            Log.d(TAG, "BLE advertising started successfully")
        }

        override fun onStartFailure(errorCode: Int) {
            super.onStartFailure(errorCode)
            Log.e(TAG, "BLE advertising failed: $errorCode")
        }
    }

    /**
     * Check if device supports BLE peripheral mode
     */
    fun isSupported(): Boolean {
        return bluetoothAdapter != null &&
                context.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)
    }

    /**
     * Check if Bluetooth is enabled
     */
    fun isBluetoothEnabled(): Boolean {
        return bluetoothAdapter?.isEnabled == true
    }

    /**
     * Start BLE peripheral service
     */
    fun start(): Boolean {
        if (!isSupported() || !isBluetoothEnabled()) {
            Log.e(TAG, "BLE not supported or disabled")
            return false
        }

        // Check permissions
        if (ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_ADVERTISE
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            Log.e(TAG, "Missing BLUETOOTH_ADVERTISE permission")
            return false
        }

        try {
            // Setup GATT server
            bluetoothGattServer = bluetoothManager.openGattServer(context, gattServerCallback)

            // Create characteristic with notify property
            val characteristic = BluetoothGattCharacteristic(
                CHARACTERISTIC_UUID,
                BluetoothGattCharacteristic.PROPERTY_READ or
                        BluetoothGattCharacteristic.PROPERTY_NOTIFY,
                BluetoothGattCharacteristic.PERMISSION_READ
            )

            // Add descriptor for notifications
            val descriptor = android.bluetooth.BluetoothGattDescriptor(
                UUID.fromString("00002902-0000-1000-8000-00805f9b34fb"),
                android.bluetooth.BluetoothGattDescriptor.PERMISSION_WRITE
            )
            characteristic.addDescriptor(descriptor)

            // Create service
            val service = BluetoothGattService(
                SERVICE_UUID,
                BluetoothGattService.SERVICE_TYPE_PRIMARY
            )
            service.addCharacteristic(characteristic)

            // Add service to server
            bluetoothGattServer?.addService(service)

            // Start advertising
            startAdvertising()

            Log.d(TAG, "BLE peripheral service started")
            return true

        } catch (e: Exception) {
            Log.e(TAG, "Failed to start BLE service", e)
            return false
        }
    }

    /**
     * Start BLE advertising
     */
    private fun startAdvertising() {
        bluetoothLeAdvertiser = bluetoothAdapter?.bluetoothLeAdvertiser

        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_BALANCED)
            .setConnectable(true)
            .setTimeout(0)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_MEDIUM)
            .build()

        val data = AdvertiseData.Builder()
            .setIncludeDeviceName(true)
            .setIncludeTxPowerLevel(false)
            .addServiceUuid(ParcelUuid(SERVICE_UUID))
            .build()

        // Set device name
        bluetoothAdapter?.name = DEVICE_NAME

        bluetoothLeAdvertiser?.startAdvertising(settings, data, advertiseCallback)
    }

    /**
     * Send NMEA data to all subscribed devices
     */
    fun sendData(nmeaData: String): Boolean {
        if (subscribedDevices.isEmpty()) {
            return false
        }

        val characteristic = bluetoothGattServer
            ?.getService(SERVICE_UUID)
            ?.getCharacteristic(CHARACTERISTIC_UUID)
            ?: return false

        val data = nmeaData.toByteArray()
        characteristic.value = data

        var success = true
        subscribedDevices.forEach { device ->
            val result = bluetoothGattServer?.notifyCharacteristicChanged(
                device,
                characteristic,
                false
            ) ?: false

            if (!result) {
                Log.w(TAG, "Failed to notify device: ${device.address}")
                success = false
            }
        }

        return success
    }

    /**
     * Check if any device is connected
     */
    fun isConnected(): Boolean {
        return subscribedDevices.isNotEmpty()
    }

    /**
     * Stop BLE peripheral service
     */
    fun stop() {
        try {
            bluetoothLeAdvertiser?.stopAdvertising(advertiseCallback)
            bluetoothGattServer?.clearServices()
            bluetoothGattServer?.close()
            subscribedDevices.clear()
            onConnectionStateChanged?.invoke(false)
            Log.d(TAG, "BLE peripheral service stopped")
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping BLE service", e)
        }
    }
}
