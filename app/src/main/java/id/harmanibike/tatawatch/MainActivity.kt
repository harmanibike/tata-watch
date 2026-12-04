package id.harmanibike.tatawatch

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.widget.Button
import android.app.AlertDialog
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.UUID
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var results: LinearLayout
    private val seen = linkedMapOf<String, BluetoothDevice>()
    private val handler = Handler(Looper.getMainLooper())
    private var gatt: BluetoothGatt? = null
    private var scanRunning = false
    private val packetLog = mutableListOf<String>()
    private val scanDurationMs = 15_000L
    private val permissionRequest = 41
    private val cccdUuid = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    private val aolonNotifyUuid = UUID.fromString("0000ae02-0000-1000-8000-00805f9b34fb")

    private val scanner get() = (getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager)
        .adapter?.bluetoothLeScanner

    private fun requiredPermissions(): Array<String> =
        if (Build.VERSION.SDK_INT >= 31) arrayOf(
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.BLUETOOTH_CONNECT
        ) else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        requestMissingPermissions()
    }

    private fun requestMissingPermissions() {
        val missing = requiredPermissions().filter {
            checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) requestPermissions(missing.toTypedArray(), permissionRequest)
        else updateStatus("Siap. Nyalakan jam, lalu pindai Bluetooth.")
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 28, 22, 18)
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
            setPadding(0, 12, 0, 14)
        }
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(Button(this).apply {
            text = "Pindai BLE"
            setOnClickListener { startScan() }
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        actions.addView(Button(this).apply {
            text = "Perangkat tersimpan"
            setOnClickListener { showBondedDevices() }
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        actions.addView(Button(this).apply {
            text = "Putuskan"
            setOnClickListener { disconnect() }
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val logActions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        logActions.addView(Button(this).apply {
            text = "Riwayat paket"
            setOnClickListener { showPacketLog() }
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        logActions.addView(Button(this).apply {
            text = "Bersihkan log"
            setOnClickListener {
                packetLog.clear()
                updateStatus("Riwayat paket dibersihkan.")
            }
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val hint = TextView(this).apply {
            text = "Pilih Aolon GT5 Pro. Ketuk characteristic untuk READ; tekan lama untuk mengaktifkan NOTIFY bila tersedia."
            textSize = 13f
            setTextColor(0xFFD8DEE8.toInt())
            setPadding(0, 16, 0, 12)
        }
        results = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this).apply { addView(results) }
        root.addView(title)
        root.addView(status)
        root.addView(Button(this).apply {
            text = "Watch Face Studio • Buat tampilan sendiri"
            setOnClickListener { startActivity(Intent(this@MainActivity, WatchFaceStudioActivity::class.java)) }
        })
        root.addView(actions)
        root.addView(logActions)
        root.addView(Button(this).apply {
            text = "Aktifkan NOTIFY Aolon (AE02)"
            setOnClickListener { enableAolonNotify() }
        })
        root.addView(hint)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
    }

    private fun updateStatus(message: String) { status.text = message }

    private var lastSensorCandidate: Int? = null
    private val candidateHistory = mutableListOf<Int>()

    private fun recordPacket(characteristic: BluetoothGattCharacteristic, bytes: ByteArray) {
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        val hex = bytes.joinToString(" ") { "%02X".format(it) }
        val isAolonFrame = bytes.size == 21 &&
            bytes[0] == 0xFE.toByte() && bytes[1] == 0xDC.toByte() &&
            bytes[2] == 0xBA.toByte() && bytes[20] == 0xEF.toByte()
        var decoded = "Format belum dikenali"
        if (isAolonFrame) {
            // Byte index 18 changes in the supplied capture and is only a candidate
            // sensor value; do not label it as BPM until compared with the watch display.
            val candidate = bytes[18].toInt() and 0xFF
            lastSensorCandidate = candidate
            candidateHistory.add(candidate)
            while (candidateHistory.size > 30) candidateHistory.removeAt(0)
            val sequence = bytes[7].toInt() and 0xFF
            val counterHigh = bytes[16].toInt() and 0xFF
            val counterLow = bytes[17].toInt() and 0xFF
            val minCandidate = candidateHistory.minOrNull() ?: candidate
            val maxCandidate = candidateHistory.maxOrNull() ?: candidate
            val averageCandidate = candidateHistory.average()
            decoded = "Kandidat byte[18]=$candidate (0x%02X), seq=$sequence, counterBytes=%02X:%02X, " +
                "rentang ${candidateHistory.size} paket=$minCandidate-$maxCandidate, rata-rata=%.1f"
                .format(candidate, counterHigh, counterLow, averageCandidate)
        }
        packetLog.add("$time | ${characteristic.uuid} | ${bytes.size} byte(s)\n$hex\n$decoded")
        while (packetLog.size > 100) packetLog.removeAt(0)
        updateStatus(if (isAolonFrame) {
            "Paket Aolon dikenali • kandidat sensor: $lastSensorCandidate (belum dipastikan BPM) • ${packetLog.size} paket tersimpan."
        } else {
            "NOTIFY diterima: ${bytes.size} byte • format belum dikenali • ${packetLog.size} paket."
        })
    }

    private fun showPacketLog() {
        val content = if (packetLog.isEmpty()) "Belum ada paket NOTIFY yang diterima." else packetLog.joinToString("\n\n")
        AlertDialog.Builder(this)
            .setTitle("Riwayat paket (${packetLog.size}/100)")
            .setMessage(content)
            .setPositiveButton("Bagikan") { _, _ ->
                if (packetLog.isNotEmpty()) {
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "Tata Watch - Log BLE Aolon GT5 Pro")
                        putExtra(Intent.EXTRA_TEXT, content)
                    }
                    startActivity(Intent.createChooser(share, "Bagikan log paket"))
                }
            }
            .setNeutralButton("Tutup", null)
            .show()
    }

    private fun startScan() {
        if (requiredPermissions().any { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }) {
            requestMissingPermissions()
            return
        }
        val adapter = (getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
        if (adapter == null || !adapter.isEnabled) {
            updateStatus("Bluetooth belum aktif. Aktifkan Bluetooth lalu coba lagi.")
            return
        }
        val bleScanner = scanner
        if (bleScanner == null) {
            updateStatus("Pemindai BLE tidak tersedia pada perangkat ini.")
            return
        }
        stopScan()
        seen.clear()
        results.removeAllViews()
        scanRunning = true
        updateStatus("Memindai perangkat BLE selama 15 detik…")
        try {
            bleScanner.startScan(scanCallback)
            handler.postDelayed({
                stopScan()
                updateStatus("Pemindaian selesai. Ditemukan ${seen.size} perangkat.")
            }, scanDurationMs)
        } catch (e: SecurityException) {
            scanRunning = false
            updateStatus("Izin Bluetooth ditolak: ${e.message}")
        } catch (e: Exception) {
            scanRunning = false
            updateStatus("Tidak dapat memulai scan: ${e.message}")
        }
    }

    private fun stopScan() {
        handler.removeCallbacksAndMessages(null)
        if (scanRunning) {
            try { scanner?.stopScan(scanCallback) } catch (_: Exception) {}
            scanRunning = false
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
            runOnUiThread {
                scanRunning = false
                updateStatus("Scan gagal, kode: $errorCode")
            }
        }
    }

    private fun showBondedDevices() {
        if (Build.VERSION.SDK_INT >= 31 &&
            checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            requestMissingPermissions()
            return
        }
        try {
            val adapter = (getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
            val paired = adapter?.bondedDevices.orEmpty()
            results.removeAllViews()
            if (paired.isEmpty()) {
                updateStatus("Belum ada perangkat Bluetooth yang dipasangkan. Coba Pindai BLE.")
                return
            }
            updateStatus("Ditemukan ${paired.size} perangkat tersimpan. Pilih Aolon GT5 Pro.")
            paired.forEach { device ->
                val name = try { device.name ?: "Perangkat tanpa nama" } catch (_: SecurityException) { "Perangkat tersimpan" }
                val address = try { device.address } catch (_: SecurityException) { "Alamat disembunyikan" }
                val item = TextView(this).apply {
                    text = "PERANGKAT TERSIMPAN\\n$name\\n$address\\nKetuk untuk mencoba koneksi BLE"
                    textSize = 15f
                    setTextColor(0xFFFFFFFF.toInt())
                    setPadding(14, 17, 14, 17)
                    setOnClickListener { connect(device, name) }
                }
                results.addView(item)
            }
        } catch (e: SecurityException) {
            updateStatus("Tidak dapat membaca perangkat tersimpan: izin Bluetooth belum diberikan.")
        } catch (e: Exception) {
            updateStatus("Gagal memeriksa perangkat tersimpan: ${e.message}")
        }
    }

    private fun addDevice(device: BluetoothDevice, rssi: Int) {
        val name = try { device.name ?: "Perangkat tanpa nama" } catch (_: SecurityException) { "Perangkat BLE" }
        val address = try { device.address } catch (_: SecurityException) { "Alamat disembunyikan" }
        val isTarget = name.contains("Aolon", true) || name.contains("GT5", true) ||
            address.equals("75:9C:00:4F:DD:67", true)
        val item = TextView(this).apply {
            text = (if (isTarget) "★ KANDIDAT AOLON GT5 PRO\n" else "") +
                "$name\n$address  •  RSSI $rssi dBm\nKetuk untuk menghubungkan"
            textSize = 15f
            setTextColor(if (isTarget) 0xFF8FE3B0.toInt() else 0xFFFFFFFF.toInt())
            setPadding(14, 17, 14, 17)
            setOnClickListener { connect(device, name) }
        }
        results.addView(item)
        results.addView(TextView(this).apply {
            text = "────────────────────────"
            setTextColor(0xFF46505C.toInt())
        })
    }

    private fun connect(device: BluetoothDevice, name: String) {
        stopScan()
        try {
            gatt?.disconnect()
            gatt?.close()
            updateStatus("Menghubungkan ke $name…")
            gatt = device.connectGatt(this, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
        } catch (e: SecurityException) {
            updateStatus("Izin koneksi Bluetooth tidak tersedia.")
        } catch (e: Exception) {
            updateStatus("Koneksi gagal: ${e.message}")
        }
    }

    private fun disconnect() {
        try {
            gatt?.disconnect()
            gatt?.close()
        } catch (_: Exception) {}
        gatt = null
        updateStatus("Koneksi diputus.")
    }

    private fun showGattServices(g: BluetoothGatt) {
        results.removeAllViews()
        g.services.forEach { service ->
            results.addView(TextView(this).apply {
                text = "SERVICE\n${service.uuid}"
                textSize = 15f
                setTextColor(0xFF8ED6FF.toInt())
                setPadding(8, 13, 8, 5)
            })
            service.characteristics.forEach { characteristic ->
                val p = characteristic.properties
                val props = mutableListOf<String>()
                if (p and BluetoothGattCharacteristic.PROPERTY_READ != 0) props.add("READ")
                if (p and BluetoothGattCharacteristic.PROPERTY_WRITE != 0) props.add("WRITE")
                if (p and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE != 0) props.add("WRITE_NO_RESPONSE")
                if (p and BluetoothGattCharacteristic.PROPERTY_NOTIFY != 0) props.add("NOTIFY")
                if (p and BluetoothGattCharacteristic.PROPERTY_INDICATE != 0) props.add("INDICATE")
                val item = TextView(this).apply {
                    text = "Characteristic: ${characteristic.uuid}\nProperti: ${props.joinToString().ifBlank { "-" }}\nKetuk: baca • Tekan lama: notifikasi"
                    textSize = 13f
                    setTextColor(0xFFE4EAF2.toInt())
                    setPadding(14, 10, 8, 12)
                    setOnClickListener { readCharacteristic(characteristic) }
                    setOnLongClickListener {
                        enableNotifications(characteristic)
                        true
                    }
                }
                results.addView(item)
            }
        }
    }

    private fun readCharacteristic(characteristic: BluetoothGattCharacteristic) {
        val current = gatt ?: return
        if (characteristic.properties and BluetoothGattCharacteristic.PROPERTY_READ == 0) {
            Toast.makeText(this, "Characteristic ini tidak mendukung READ.", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val accepted = current.readCharacteristic(characteristic)
            updateStatus(if (accepted) "Meminta data characteristic…" else "Permintaan READ ditolak perangkat.")
        } catch (e: Exception) {
            updateStatus("READ gagal: ${e.message}")
        }
    }

    private fun enableAolonNotify() {
        val current = gatt
        if (current == null) {
            updateStatus("Hubungkan Aolon GT5 Pro terlebih dahulu.")
            return
        }
        val characteristic = current.getService(UUID.fromString("0000ae00-0000-1000-8000-00805f9b34fb"))
            ?.getCharacteristic(aolonNotifyUuid)
        if (characteristic == null) {
            updateStatus("Characteristic AE02 tidak ditemukan. Pastikan jam terhubung dan layanan GATT sudah terbaca.")
            return
        }
        updateStatus("Menyiapkan NOTIFY AE02…")
        enableNotifications(characteristic)
    }

    private fun enableNotifications(characteristic: BluetoothGattCharacteristic) {
        val current = gatt ?: return
        val p = characteristic.properties
        val enableValue = when {
            p and BluetoothGattCharacteristic.PROPERTY_NOTIFY != 0 -> BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
            p and BluetoothGattCharacteristic.PROPERTY_INDICATE != 0 -> BluetoothGattDescriptor.ENABLE_INDICATION_VALUE
            else -> null
        }
        if (enableValue == null) {
            Toast.makeText(this, "Characteristic tidak mendukung NOTIFY/INDICATE.", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val descriptor = characteristic.getDescriptor(cccdUuid)
            if (descriptor == null) {
                updateStatus("CCCD tidak ditemukan pada characteristic ini.")
                return
            }
            if (!current.setCharacteristicNotification(characteristic, true)) {
                updateStatus("Gagal mengaktifkan notifikasi lokal.")
                return
            }
            @Suppress("DEPRECATION")
            descriptor.value = enableValue
            @Suppress("DEPRECATION")
            val accepted = current.writeDescriptor(descriptor)
            updateStatus(if (accepted) "Mengaktifkan notifikasi BLE…" else "Penulisan descriptor ditolak.")
        } catch (e: Exception) {
            updateStatus("Aktivasi notifikasi gagal: ${e.message}")
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(g: BluetoothGatt, statusCode: Int, newState: Int) {
            runOnUiThread {
                if (newState == BluetoothProfile.STATE_CONNECTED) {
                    updateStatus("BLE tersambung. Meminta daftar layanan dari jam…")
                    try { g.discoverServices() } catch (e: Exception) {
                        updateStatus("Gagal meminta layanan: ${e.message}")
                    }
                } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                    updateStatus(if (statusCode == BluetoothGatt.GATT_SUCCESS) "Koneksi BLE terputus." else "Koneksi BLE gagal/terputus. Kode status: $statusCode. Jam mungkin masih terhubung ke Fundo Health.")
                }
            }
        }

        override fun onServicesDiscovered(g: BluetoothGatt, statusCode: Int) {
            runOnUiThread {
                if (statusCode != BluetoothGatt.GATT_SUCCESS) {
                    updateStatus("Gagal membaca layanan: $statusCode")
                    return@runOnUiThread
                }
                if (g.services.isEmpty()) {
                    updateStatus("BLE tersambung, tetapi jam tidak mengirim daftar service. Kemungkinan perlu sesi/protokol khusus Fundo Health.")
                    return@runOnUiThread
                }
                showGattServices(g)
                updateStatus("Berhasil membaca ${g.services.size} service. Ketuk characteristic untuk menguji READ atau tekan lama untuk NOTIFY.")
            }
        }

        @Suppress("DEPRECATION")
        override fun onCharacteristicRead(
            g: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            statusCode: Int
        ) {
            runOnUiThread {
                val bytes = characteristic.value ?: byteArrayOf()
                val hex = bytes.joinToString(" ") { "%02X".format(it) }
                updateStatus(if (statusCode == BluetoothGatt.GATT_SUCCESS)
                    "READ ${characteristic.uuid}: ${hex.ifBlank { "(data kosong)" }}"
                else "READ gagal, status: $statusCode")
            }
        }

        @Suppress("DEPRECATION")
        override fun onCharacteristicChanged(
            g: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            runOnUiThread {
                val bytes = characteristic.value?.copyOf() ?: byteArrayOf()
                recordPacket(characteristic, bytes)
            }
        }

        override fun onDescriptorWrite(
            g: BluetoothGatt,
            descriptor: BluetoothGattDescriptor,
            statusCode: Int
        ) {
            runOnUiThread {
                updateStatus(if (statusCode == BluetoothGatt.GATT_SUCCESS)
                    "Notifikasi aktif pada ${descriptor.characteristic.uuid}. Menunggu data…"
                else "Aktivasi notifikasi gagal, status: $statusCode")
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == permissionRequest) {
            if (grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                updateStatus("Izin diberikan. Tekan Pindai BLE.")
            } else updateStatus("Izin Bluetooth diperlukan untuk memindai dan menghubungkan jam.")
        }
    }

    override fun onDestroy() {
        stopScan()
        disconnect()
        super.onDestroy()
    }
}
