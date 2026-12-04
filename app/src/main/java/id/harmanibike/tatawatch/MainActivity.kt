package id.harmanibike.tatawatch

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.UUID

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var results: LinearLayout
    private val seen = linkedMapOf<String, BluetoothDevice>()
    private val handler = Handler(Looper.getMainLooper())
    private var gatt: BluetoothGatt? = null
    private val scanner get() = (getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager)
        .adapter?.bluetoothLeScanner

    private val permissionRequest = 41
    private fun requiredPermissions(): Array<String> = if (Build.VERSION.SDK_INT >= 31) arrayOf(
        Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT
    ) else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        if (requiredPermissions().any { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }) {
            requestPermissions(requiredPermissions(), permissionRequest)
        } else updateStatus("Siap. Tekan Pindai Bluetooth.")
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 20)
            setBackgroundColor(0xFF101318.toInt())
        }
        val title = TextView(this).apply {
            text = "Tata Watch"
            textSize = 28f
            setTextColor(0xFFFFFFFF.toInt())
        }
        status = TextView(this).apply {
            textSize = 14f
            setTextColor(0xFFB9C4D0.toInt())
            setPadding(0, 12, 0, 18)
        }
        val scan = Button(this).apply {
            text = "Pindai Bluetooth"
            setOnClickListener { startScan() }
        }
        val hint = TextView(this).apply {
            text = "Pilih Aolon GT5 Pro dari hasil pemindaian untuk membaca layanan BLE."
            textSize = 14f
            setTextColor(0xFFD8DEE8.toInt())
            setPadding(0, 18, 0, 12)
        }
        results = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this).apply { addView(results) }
        root.addView(title)
        root.addView(status)
        root.addView(scan)
        root.addView(hint)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
    }

    private fun updateStatus(message: String) { status.text = message }

    private fun startScan() {
        if (requiredPermissions().any { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }) {
            requestPermissions(requiredPermissions(), permissionRequest); return
        }
        val adapter = (getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
        if (adapter == null || !adapter.isEnabled) {
            updateStatus("Bluetooth belum aktif. Aktifkan Bluetooth lalu coba lagi."); return
        }
        val bleScanner = scanner
        if (bleScanner == null) { updateStatus("Pemindai BLE tidak tersedia."); return }
        seen.clear()
        results.removeAllViews()
        updateStatus("Memindai selama 12 detik…")
        try {
            bleScanner.startScan(scanCallback)
            handler.postDelayed({
                try { bleScanner.stopScan(scanCallback) } catch (_: SecurityException) {}
                updateStatus("Pemindaian selesai. Ditemukan ${seen.size} perangkat.")
            }, 12_000)
        } catch (e: SecurityException) {
            updateStatus("Izin Bluetooth ditolak: ${e.message}")
        }
    }

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device
            val key = try { device.address } catch (_: SecurityException) { device.hashCode().toString() }
            if (!seen.containsKey(key)) {
                seen[key] = device
                runOnUiThread { addDevice(device, result.rssi) }
            }
        }
        override fun onScanFailed(errorCode: Int) {
            runOnUiThread { updateStatus("Scan gagal, kode: $errorCode") }
        }
    }

    private fun addDevice(device: BluetoothDevice, rssi: Int) {
        val name = try { device.name ?: "Perangkat tanpa nama" } catch (_: SecurityException) { "Perangkat BLE" }
        val address = try { device.address } catch (_: SecurityException) { "Alamat disembunyikan" }
        val item = TextView(this).apply {
            text = "$name\n$address  •  RSSI $rssi dBm\nKetuk untuk koneksi dan membaca layanan"
            textSize = 15f
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(14, 18, 14, 18)
            setOnClickListener { connect(device, name) }
        }
        results.addView(item)
        val line = TextView(this).apply { text = "────────────────────────"; setTextColor(0xFF46505C.toInt()) }
        results.addView(line)
    }

    private fun connect(device: BluetoothDevice, name: String) {
        try {
            gatt?.close()
            updateStatus("Menghubungkan ke $name…")
            gatt = device.connectGatt(this, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
        } catch (e: SecurityException) {
            updateStatus("Tidak memiliki izin koneksi Bluetooth.")
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(g: BluetoothGatt, statusCode: Int, newState: Int) {
            runOnUiThread {
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    updateStatus("Terhubung. Membaca layanan BLE…")
                    try { g.discoverServices() } catch (_: SecurityException) {
                        updateStatus("Izin membaca layanan tidak tersedia.")
                    }
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    updateStatus("Terputus (status $statusCode).")
                }
            }
        }

        override fun onServicesDiscovered(g: BluetoothGatt, statusCode: Int) {
            runOnUiThread {
                if (statusCode != BluetoothGatt.GATT_SUCCESS) {
                    updateStatus("Gagal membaca layanan: $statusCode"); return@runOnUiThread
                }
                results.removeAllViews()
                g.services.forEach { service ->
                    val s = TextView(this@MainActivity).apply {
                        text = "SERVICE\n${service.uuid}"
                        textSize = 15f; setTextColor(0xFF8ED6FF.toInt()); setPadding(8, 12, 8, 4)
                    }
                    results.addView(s)
                    service.characteristics.forEach { characteristic ->
                        val props = mutableListOf<String>()
                        val p = characteristic.properties
                        if (p and 0x02 != 0) props.add("READ")
                        if (p and 0x04 != 0) props.add("WRITE_NO_RESPONSE")
                        if (p and 0x08 != 0) props.add("WRITE")
                        if (p and 0x10 != 0) props.add("NOTIFY")
                        if (p and 0x20 != 0) props.add("INDICATE")
                        val c = TextView(this@MainActivity).apply {
                            text = "  Characteristic: ${characteristic.uuid}\n  Properti: ${props.joinToString().ifBlank { "tidak diketahui" }}"
                            textSize = 13f; setTextColor(0xFFE4EAF2.toInt()); setPadding(12, 5, 8, 10)
                        }
                        results.addView(c)
                    }
                }
                updateStatus("Berhasil membaca ${g.services.size} service. Simpan screenshot hasil ini untuk analisis.")
            }
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == permissionRequest) {
            if (grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                updateStatus("Izin diberikan. Tekan Pindai Bluetooth.")
            } else updateStatus("Izin Bluetooth diperlukan untuk memindai dan menghubungkan jam.")
        }
    }

    override fun onDestroy() {
        try { scanner?.stopScan(scanCallback) } catch (_: Exception) {}
        gatt?.close()
        gatt = null
        super.onDestroy()
    }
}
