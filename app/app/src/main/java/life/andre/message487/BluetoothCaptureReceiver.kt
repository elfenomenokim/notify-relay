package life.andre.message487

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build

internal enum class BluetoothLink(val wire: String) {
    CONNECTED("connected"), DISCONNECTED("disconnected");

    companion object {
        fun fromAction(action: String?): BluetoothLink? = when (action) {
            BluetoothDevice.ACTION_ACL_CONNECTED -> CONNECTED
            BluetoothDevice.ACTION_ACL_DISCONNECTED -> DISCONNECTED
            else -> null
        }
    }
}

data class BluetoothTransition(val event: String, val deviceName: String, val sourceDevice: String)

class BluetoothCaptureReceiver : BroadcastReceiver() {
    @SuppressLint("MissingPermission") // Guarded on Android 12+; BLUETOOTH is a legacy install permission.
    override fun onReceive(context: Context, intent: Intent) {
        val link = BluetoothLink.fromAction(intent.action) ?: return
        if (Build.VERSION.SDK_INT >= 31 &&
            context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) return
        val at = System.currentTimeMillis()
        val graph = MessageGraph.get(context)
        runBroadcast(context.applicationContext, goAsync(), graph.smsExecutor, graph::captureFailed) {
            try {
                @Suppress("DEPRECATION")
                val device = if (Build.VERSION.SDK_INT >= 33) {
                    intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                } else {
                    intent.getParcelableExtra<BluetoothDevice>(BluetoothDevice.EXTRA_DEVICE)
                }
                val name = device?.name ?: return@runBroadcast
                graph.captureBluetooth(BluetoothTransition(link.wire, name, Build.MODEL), at)
            } catch (_: SecurityException) {
                // Nearby Devices access can be revoked between receipt and the name lookup.
            } catch (error: Exception) {
                graph.captureFailed(error)
            }
        }
    }
}
