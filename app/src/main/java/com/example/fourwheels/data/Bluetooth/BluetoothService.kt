package com.example.fourwheels.data.Bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.IOException
import java.util.UUID
import com.example.fourwheels.data.comlib.ComFrame
import com.example.fourwheels.data.comlib.frameEncode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

//TODO:线程Thread改为协程
@RequiresApi(Build.VERSION_CODES.S)
@SuppressLint("MissingPermission")//一直...都不...喜欢你
class BluetoothService(private val context : Context){

    private val TAG ="BluetoothRepository"

    private val bluetoothManager =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager.adapter

    // devices 列表
    private val _devices = MutableStateFlow<List<BluetoothDevice>>(emptyList())
    val devices: StateFlow<List<BluetoothDevice>> = _devices

    private val _messages = MutableStateFlow("")
    val messages: StateFlow<String> = _messages

    private var socket: BluetoothSocket? = null

    companion object {
        val MY_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }

    private fun hasScanPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.BLUETOOTH_SCAN
        ) == PackageManager.PERMISSION_GRANTED


        private fun hasConnectPermission(): Boolean =
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED


    // 供 Activity 按需添加发现到的设备（避免 Repository 注册广播）
    fun addDevice(device: BluetoothDevice) {
        val list = _devices.value.toMutableList()
        if (list.none { it.address == device.address }) {
            list.add(device)
            _devices.value = list
        }
    }

    fun enableBluetooth(): Boolean {
        return bluetoothAdapter?.let {
            if (!it.isEnabled) it.enable() else true
        } ?: false
    }

    fun startDiscovery(): Boolean {
        if (bluetoothAdapter == null) {
            Log.w(TAG, "startDiscovery: bluetooth not supported")
            return false
        }
        if (!hasScanPermission()) {
            Log.w(TAG, "startDiscovery: missing scan permission")
            return false
        }
        return try {
            bluetoothAdapter.startDiscovery()
        } catch (se: SecurityException) {
            Log.e(TAG, "startDiscovery SecurityException", se)
            false
        } catch (e: Exception) {
            Log.e(TAG, "startDiscovery error", e)
            false
        }
    }

    fun cancelDiscovery() {
        try {
            bluetoothAdapter?.cancelDiscovery()
        } catch (e: Exception) {
            Log.w(TAG, "cancelDiscovery error: ${e.message}")
        }
    }

   suspend fun connect(device: BluetoothDevice) {
        if (bluetoothAdapter == null) {
            Log.w(TAG, "connect: bluetooth not supported")
            return
        }
        if (!hasConnectPermission()) {
            Log.w(TAG, "connect: missing BLUETOOTH_CONNECT permission")
            return
        }

        withContext(Dispatchers.IO) {
            try {
                // 取消扫描以加快连接
                try {
                    bluetoothAdapter.cancelDiscovery()
                } catch (_: Exception) {
                }

                val uuid = try {
                    device.uuids?.firstOrNull()?.uuid ?: MY_UUID
                } catch (_: Exception) {
                    MY_UUID
                }

                socket = device.createRfcommSocketToServiceRecord(uuid)
                socket?.connect()
                Log.d(TAG, "connect: connected to ${device.address}")
                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(context, "蓝牙连接成功！", Toast.LENGTH_SHORT).show()
                }
                listenForMessages()
            } catch (se: SecurityException) {
                Log.e(TAG, "connect SecurityException", se)
            } catch (io: IOException) {
                Log.e(TAG, "connect IOException", io)
                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(context, "蓝牙连接失败！", Toast.LENGTH_SHORT).show()
                }
                try {
                    socket?.close()
                } catch (_: Exception) {
                }
            } catch (e: Exception) {
                Log.e(TAG, "connect error", e)
            }
        }
    }

    suspend fun listenForMessages() {
        val inStream = try {
            socket?.inputStream
        } catch (se: SecurityException) {
            Log.e(TAG, "listen getInputStream SecurityException", se); null
        } catch (e: Exception) {
            Log.e(TAG, "listen getInputStream error", e); null
        }

        if (inStream == null) return

        withContext(Dispatchers.IO) {
            val buffer = ByteArray(1024)
            while (true) {
                try {
                    val bytes = inStream.read(buffer)
                    if (bytes > 0) {
                        val msg = String(buffer, 0, bytes)
                        _messages.value = msg
                    } else if (bytes == -1) {
                        Log.d(TAG, "listen: stream closed")
                        break
                    }
                } catch (se: SecurityException) {
                    Log.e(TAG, "listen SecurityException", se)
                    break
                } catch (io: IOException) {
                    Log.e(TAG, "listen IOException", io)
                    break
                } catch (e: Exception) {
                    Log.e(TAG, "listen error", e)
                    break
                }
            }
        }
    }

  suspend fun sendMessage(data: ByteArray ) {
       if (!hasConnectPermission()) {
           Log.w(TAG, "sendMessage: missing BLUETOOTH_CONNECT permission")
           return
       }
     withContext(Dispatchers.IO) {
         try {
             val frame = ComFrame(
                 length = data.size.toUByte(),
                 data = data
             )
             val sendBuf = frameEncode(frame)
             socket?.outputStream?.write(sendBuf)
             socket?.outputStream?.flush()
         } catch (se: SecurityException) {
             Log.e(TAG, "sendMessage SecurityException", se)
         } catch (e: Exception) {
             Log.e(TAG, "sendMessage error", e)
         }
     }
   }
   suspend fun sendText(msg:String ) {
        if (!hasConnectPermission()) {
            Log.w(TAG, "sendMessage: missing BLUETOOTH_CONNECT permission")
            return
        }
       withContext(Dispatchers.IO) {
           try {

               socket?.outputStream?.write(msg.toByteArray())
               socket?.outputStream?.flush()
           } catch (se: SecurityException) {
               Log.e(TAG, "sendMessage SecurityException", se)
           } catch (e: Exception) {
               Log.e(TAG, "sendMessage error", e)
           }
       }
    }
    fun close() {
        try {
            socket?.close()
        } catch (e: Exception) {
            Log.w(TAG, "socket close error: ${e.message}")
        } finally {
            socket = null
        }
    }

}