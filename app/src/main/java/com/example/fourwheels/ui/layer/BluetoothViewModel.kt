package com.example.fourwheels.ui.layer

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.fourwheels.data.Bluetooth.BluetoothService
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@RequiresApi(Build.VERSION_CODES.S)
@SuppressLint("MissingPermission")
class BluetoothViewModel(private val service: BluetoothService ) : ViewModel() {

    val devices: StateFlow<List<BluetoothDevice>> = service.devices
    val messages: StateFlow<String> = service.messages

    fun addDevice(device: BluetoothDevice) {
        service.addDevice(device)
    }

    fun enableBluetooth() = service.enableBluetooth()

    fun startDiscovery() {
        service.startDiscovery()
    }

    fun cancelDiscovery() = service.cancelDiscovery()

    fun connect(device: BluetoothDevice) {
        // repository.connect 已在内部创建线程
        viewModelScope.launch {
            service.connect(device)
        }
    }

    fun sendMessage(msg: ByteArray) {
        viewModelScope.launch {
            service.sendMessage(msg)
        }
    }
    fun sendText(msg: String) {
        viewModelScope.launch {
            service.sendText(msg)
        }
    }
    fun close() {
        service.close()
    }
}

@RequiresApi(Build.VERSION_CODES.S)
@SuppressLint("MissingPermission")//一直...都不...喜欢你
/** ViewModelFactory — 用于 by viewModels { BluetoothViewModelFactory(repo) } */
class BluetoothViewModelFactory(private val service: BluetoothService) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(BluetoothViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return BluetoothViewModel(service) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
