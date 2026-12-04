package id.harmanibike.tatawatch

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min

class WatchFaceStudioActivity : Activity() {
    private lateinit var preview: WatchPreviewView
    private lateinit var colorLabel: TextView
    private lateinit var sizeLabel: TextView
    private var selectedColor = Color.rgb(72, 214, 190)
    private var analog = false
    private var showDate = true
    private var textScale = 1f
    private var backgroundUri: Uri? = null
    private val prefs by lazy { getSharedPreferences("watch_face_studio", MODE_PRIVATE) }

    private val photoRequestCode = 7001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        selectedColor = prefs.getInt("color", selectedColor)
        analog = prefs.getBoolean("analog", false)
        showDate = prefs.getBoolean("date", true)
        textScale = prefs.getFloat("scale", 1f)
        backgroundUri = prefs.getString("photo_uri", null)?.let { Uri.parse(it) }

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 18, 18, 24)
            setBackgroundColor(Color.rgb(15, 19, 25))
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val heading = TextView(this).apply {
            text = "Watch Face Studio"
            textSize = 25f
            setTextColor(Color.WHITE)
        }
        val subtitle = TextView(this).apply {
            text = "Rancang tampilan sendiri untuk Aolon GT5 Pro"
            textSize = 13f
            setTextColor(Color.LTGRAY)
            setPadding(0, 4, 0, 14)
        }
        preview = WatchPreviewView(this).apply {
            setAccent(selectedColor)
            setAnalog(analog)
            setShowDate(showDate)
            setScale(textScale)
            backgroundUri?.let { setPhoto(it) }
        }
        content.addView(heading)
        content.addView(subtitle)
        content.addView(preview, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(310)
        ).apply { bottomMargin = dp(16) })

        section(content, "Gaya tampilan")
        val styleRow = row()
        styleRow.addView(actionButton("Digital") { analog = false; preview.setAnalog(false) }, weighted())
        styleRow.addView(actionButton("Analog") { analog = true; preview.setAnalog(true) }, weighted())
        content.addView(styleRow)

        section(content, "Warna aksen")
        colorLabel = TextView(this).apply {
            text = "Warna dipilih"
            textSize = 12f
            setTextColor(Color.LTGRAY)
            setPadding(0, 3, 0, 6)
        }
        content.addView(colorLabel)
        val palette = row()
        listOf(
            Color.rgb(72, 214, 190), Color.rgb(80, 160, 255),
            Color.rgb(255, 190, 70), Color.rgb(255, 100, 130),
            Color.WHITE, Color.rgb(190, 140, 255)
        ).forEach { color ->
            palette.addView(actionButton("●") {
                selectedColor = color
                preview.setAccent(color)
                colorLabel.text = "Warna aksen diperbarui"
            }.apply { setTextColor(color) }, weighted())
        }
        content.addView(palette)

        section(content, "Foto latar")
        val photoRow = row()
        photoRow.addView(actionButton("Pilih foto") {
            val pick = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {\n                addCategory(Intent.CATEGORY_OPENABLE)\n                type = "image/*"\n                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)\n            }\n            startActivityForResult(pick, photoRequestCode)
        }, weighted())
        photoRow.addView(actionButton("Hapus foto") {
            backgroundUri = null
            preview.setPhoto(null)
        }, weighted())
        content.addView(photoRow)

        section(content, "Elemen jam")
        val dateCheck = CheckBox(this).apply {
            text = "Tampilkan tanggal"
            setTextColor(Color.WHITE)
            isChecked = showDate
            buttonTintList = android.content.res.ColorStateList.valueOf(selectedColor)
            setOnCheckedChangeListener { _, checked ->
                showDate = checked
                preview.setShowDate(checked)
            }
        }
        content.addView(dateCheck)

        section(content, "Ukuran angka")
        sizeLabel = TextView(this).apply {
            text = "Ukuran: ${(textScale * 100).toInt()}%"
            setTextColor(Color.LTGRAY)
            textSize = 12f
        }
        content.addView(sizeLabel)
        content.addView(SeekBar(this).apply {
            max = 100
            progress = ((textScale - 0.7f) / 0.8f * 100).toInt().coerceIn(0, 100)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    textScale = 0.7f + progress / 100f * 0.8f
                    sizeLabel.text = "Ukuran: ${(textScale * 100).toInt()}%"
                    preview.setScale(textScale)
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        })

        section(content, "Desain tersimpan")
        content.addView(actionButton("Simpan desain di HP") { saveDesign() })
        content.addView(actionButton("Pulihkan desain tersimpan") { restoreDesign() })
        content.addView(actionButton("Kirim ke jam") {
            Toast.makeText(this, "Editor dan pratinjau siap. Pengiriman ke Aolon GT5 Pro menunggu format watch face dan perintah Bluetooth yang valid.", Toast.LENGTH_LONG).show()
        })
        val note = TextView(this).apply {
            text = "Catatan: perubahan saat ini berlaku pada pratinjau dan desain lokal di HP. Pengiriman ke jam belum diaktifkan karena format watch face Aolon GT5 Pro belum teridentifikasi."
            textSize = 12f
            setTextColor(Color.rgb(190, 198, 210))
            setPadding(4, dp(12), 4, dp(8))
        }
        content.addView(note)
        content.addView(actionButton("Kembali") { finish() })

        scroll.addView(content)
        page.addView(scroll)
        setContentView(page)
    }

    @Deprecated("Deprecated in Android API; retained for broad device compatibility")\n    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {\n        super.onActivityResult(requestCode, resultCode, data)\n        if (requestCode == photoRequestCode && resultCode == RESULT_OK) {\n            val uri = data?.data ?: return\n            try {\n                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)\n                backgroundUri = uri\n                preview.setPhoto(uri)\n                Toast.makeText(this, "Foto dipasang pada pratinjau.", Toast.LENGTH_SHORT).show()\n            } catch (e: Exception) {\n                Toast.makeText(this, "Foto tidak dapat dibuka: ${e.message}", Toast.LENGTH_LONG).show()\n            }\n        }\n    }\n\n    private fun saveDesign() {
        prefs.edit()
            .putInt("color", selectedColor)
            .putBoolean("analog", analog)
            .putBoolean("date", showDate)
            .putFloat("scale", textScale)
            .putString("photo_uri", backgroundUri?.toString())
            .apply()
        Toast.makeText(this, "Desain disimpan di HP.", Toast.LENGTH_SHORT).show()
    }

    private fun restoreDesign() {
        selectedColor = prefs.getInt("color", Color.rgb(72, 214, 190))
        analog = prefs.getBoolean("analog", false)
        showDate = prefs.getBoolean("date", true)
        textScale = prefs.getFloat("scale", 1f)
        backgroundUri = prefs.getString("photo_uri", null)?.let { Uri.parse(it) }
        preview.setAccent(selectedColor)
        preview.setAnalog(analog)
        preview.setShowDate(showDate)
        preview.setScale(textScale)
        preview.setPhoto(backgroundUri)
        colorLabel.text = "Desain tersimpan dipulihkan"
        sizeLabel.text = "Ukuran: ${(textScale * 100).toInt()}%"
        Toast.makeText(this, "Desain dipulihkan.", Toast.LENGTH_SHORT).show()
    }

    private fun section(parent: LinearLayout, title: String) {
        parent.addView(TextView(this).apply {
            text = title
            textSize = 16f
            setTextColor(Color.WHITE)
            setPadding(0, dp(16), 0, dp(7))
        })
    }

    private fun row() = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
    private fun weighted() = LinearLayout.LayoutParams(0, dp(48), 1f).apply {
        marginEnd = dp(5)
        bottomMargin = dp(5)
    }
    private fun actionButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        setOnClickListener { action() }
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}

private class WatchPreviewView(context: android.content.Context) : View(context) {
    private val facePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
    }
    private val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var accent = Color.rgb(72, 214, 190)
    private var analog = false
    private var showDate = true
    private var scale = 1f
    private var photo: Bitmap? = null
    private val tickHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            invalidate()
            tickHandler.postDelayed(this, 1000)
        }
    }

    init { tickHandler.post(tick) }

    fun setAccent(value: Int) { accent = value; invalidate() }
    fun setAnalog(value: Boolean) { analog = value; invalidate() }
    fun setShowDate(value: Boolean) { showDate = value; invalidate() }
    fun setScale(value: Float) { scale = value; invalidate() }
    fun setPhoto(uri: Uri?) {
        photo = if (uri == null) null else try {
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
        } catch (_: Exception) { null }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val side = min(width.toFloat() - dp(12), height.toFloat() - dp(12))
        val cx = width / 2f
        val cy = height / 2f
        val bounds = RectF(cx - side / 2, cy - side / 2, cx + side / 2, cy + side / 2)
        facePaint.color = Color.rgb(5, 8, 13)
        canvas.drawOval(bounds, facePaint)
        val save = canvas.save()
        val clip = Path().apply { addOval(bounds, Path.Direction.CW) }
        canvas.clipPath(clip)
        photo?.let { bitmap ->
            val scaleFactor = maxOf(side / bitmap.width, side / bitmap.height)
            val w = bitmap.width * scaleFactor
            val h = bitmap.height * scaleFactor
            val dst = RectF(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2)
            canvas.drawBitmap(bitmap, null, dst, facePaint)
            facePaint.color = 0x66000000
            canvas.drawRect(bounds, facePaint)
        }
        accentPaint.color = accent
        accentPaint.style = Paint.Style.STROKE
        accentPaint.strokeWidth = dp(2).toFloat()
        canvas.drawOval(bounds, accentPaint)
        accentPaint.style = Paint.Style.FILL

        if (analog) drawAnalog(canvas, cx, cy, side) else drawDigital(canvas, cx, cy, side)
        canvas.restoreToCount(save)
        facePaint.color = Color.rgb(45, 53, 65)
        facePaint.style = Paint.Style.STROKE
        facePaint.strokeWidth = dp(1).toFloat()
        canvas.drawOval(bounds, facePaint)
        facePaint.style = Paint.Style.FILL
        tickHandler.removeCallbacks(tick)
        tickHandler.postDelayed(tick, 1000)
    }

    private fun drawDigital(canvas: Canvas, cx: Float, cy: Float, side: Float) {
        val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        textPaint.color = Color.WHITE
        textPaint.textSize = side * 0.205f * scale
        textPaint.typeface = android.graphics.Typeface.create("sans-serif-light", 0)
        canvas.drawText(time, cx, cy + side * 0.06f, textPaint)
        if (showDate) {
            textPaint.color = accent
            textPaint.textSize = side * 0.055f
            textPaint.typeface = android.graphics.Typeface.DEFAULT_BOLD
            val date = SimpleDateFormat("EEE, dd MMM", Locale.getDefault()).format(Date())
            canvas.drawText(date, cx, cy + side * 0.18f, textPaint)
        }
    }

    private fun drawAnalog(canvas: Canvas, cx: Float, cy: Float, side: Float) {
        val radius = side * 0.34f
        accentPaint.style = Paint.Style.STROKE
        accentPaint.strokeWidth = dp(1).toFloat()
        for (i in 0 until 60) {
            val angle = Math.toRadians(i * 6.0 - 90)
            val outer = radius
            val inner = radius - if (i % 5 == 0) side * 0.045f else side * 0.018f
            val p1x = cx + kotlin.math.cos(angle).toFloat() * inner
            val p1y = cy + kotlin.math.sin(angle).toFloat() * inner
            val p2x = cx + kotlin.math.cos(angle).toFloat() * outer
            val p2y = cy + kotlin.math.sin(angle).toFloat() * outer
            accentPaint.strokeWidth = if (i % 5 == 0) dp(2).toFloat() else dp(1).toFloat()
            canvas.drawLine(p1x, p1y, p2x, p2y, accentPaint)
        }
        accentPaint.style = Paint.Style.FILL
        val cal = java.util.Calendar.getInstance()
        val second = cal.get(java.util.Calendar.SECOND)
        val minute = cal.get(java.util.Calendar.MINUTE) + second / 60f
        val hour = cal.get(java.util.Calendar.HOUR) + minute / 60f
        drawHand(canvas, cx, cy, radius * 0.52f, hour / 12f * 360f, Color.WHITE, dp(4).toFloat())
        drawHand(canvas, cx, cy, radius * 0.78f, minute / 60f * 360f, Color.WHITE, dp(2).toFloat())
        drawHand(canvas, cx, cy, radius * 0.86f, second / 60f * 360f, accent, dp(1).toFloat())
        accentPaint.color = accent
        canvas.drawCircle(cx, cy, dp(4).toFloat(), accentPaint)
        if (showDate) {
            textPaint.color = accent
            textPaint.textSize = side * 0.05f
            canvas.drawText(SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date()), cx, cy + side * 0.25f, textPaint)
        }
    }

    private fun drawHand(canvas: Canvas, cx: Float, cy: Float, length: Float, degrees: Float, color: Int, stroke: Float) {
        val angle = Math.toRadians(degrees.toDouble() - 90)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(
            cx, cy,
            cx + kotlin.math.cos(angle).toFloat() * length,
            cy + kotlin.math.sin(angle).toFloat() * length,
            paint
        )
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt().toFloat()

    override fun onDetachedFromWindow() {
        tickHandler.removeCallbacks(tick)
        super.onDetachedFromWindow()
    }
}
