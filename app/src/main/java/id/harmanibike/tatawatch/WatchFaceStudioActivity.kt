package id.harmanibike.tatawatch

import android.app.Activity
import android.app.AlertDialog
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
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

class WatchFaceStudioActivity : Activity() {
    private lateinit var preview: WatchPreviewView
    private lateinit var colorLabel: TextView
    private lateinit var sizeLabel: TextView
    private lateinit var positionLabel: TextView
    private var selectedColor = Color.rgb(72, 214, 190)
    private var digitalTimeColor = Color.WHITE
    private var dateTextColor = Color.rgb(72, 214, 190)
    private var dateScale = 1f
    private var dateBold = true
    private var timeBold = false
    private var timeFormat24 = true
    private var analog = false
    private var showDate = true
    private var showSeconds = false
    private var dateFormat = 0
    private var hourHandLength = 0.52f
    private var minuteHandLength = 0.78f
    private var secondHandLength = 0.86f
    private var hourHandColor = Color.WHITE
    private var minuteHandColor = Color.WHITE
    private var secondHandColor = Color.rgb(72, 214, 190)
    private var showBatteryWidget = true
    private var showStepsWidget = false
    private var showHeartWidget = false
    private var textScale = 1f
    private var selectedFont = 0
    private var selectedDateFont = 1
    private var selectedWidget = WatchPreviewView.Element.BATTERY
    private lateinit var widgetSizeBar: SeekBar
    private var widgetFormats = mutableMapOf(WatchPreviewView.Element.BATTERY to 0, WatchPreviewView.Element.STEPS to 0, WatchPreviewView.Element.HEART to 0)
    private var widgetScale = mutableMapOf(WatchPreviewView.Element.BATTERY to 1f, WatchPreviewView.Element.STEPS to 1f, WatchPreviewView.Element.HEART to 1f)
    private var widgetColors = mutableMapOf(WatchPreviewView.Element.BATTERY to Color.WHITE, WatchPreviewView.Element.STEPS to Color.WHITE, WatchPreviewView.Element.HEART to Color.WHITE)
    private var widgetBold = mutableMapOf(WatchPreviewView.Element.BATTERY to true, WatchPreviewView.Element.STEPS to true, WatchPreviewView.Element.HEART to true)
    private var widgetFontIndex = mutableMapOf(WatchPreviewView.Element.BATTERY to 0, WatchPreviewView.Element.STEPS to 0, WatchPreviewView.Element.HEART to 0)
    private var backgroundUri: Uri? = null
    private val prefs by lazy { getSharedPreferences("watch_face_studio", MODE_PRIVATE) }
    private val photoRequestCode = 7001
    private val fonts = listOf("sans-serif-light", "sans-serif", "serif", "monospace")
    private val dateFonts = listOf("sans-serif", "sans-serif-light", "serif", "monospace")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        selectedColor = prefs.getInt("color", selectedColor)
        digitalTimeColor = prefs.getInt("digital_time_color", Color.WHITE)
        dateTextColor = prefs.getInt("date_text_color", selectedColor)
        dateScale = prefs.getFloat("date_scale", 1f).coerceIn(0.6f, 1.8f)
        dateBold = prefs.getBoolean("date_bold", true)
        timeBold = prefs.getBoolean("time_bold", false)
        timeFormat24 = prefs.getBoolean("time_format_24", true)
        analog = prefs.getBoolean("analog", false)
        showDate = prefs.getBoolean("date", true)
        showSeconds = prefs.getBoolean("seconds", false)
        dateFormat = prefs.getInt("date_format", 0).coerceIn(0, 2)
        hourHandLength = prefs.getFloat("hour_hand_length", 0.52f).coerceIn(0.25f, 0.9f)
        minuteHandLength = prefs.getFloat("minute_hand_length", 0.78f).coerceIn(0.35f, 0.98f)
        secondHandLength = prefs.getFloat("second_hand_length", 0.86f).coerceIn(0.35f, 0.98f)
        hourHandColor = prefs.getInt("hour_hand_color", Color.WHITE)
        minuteHandColor = prefs.getInt("minute_hand_color", Color.WHITE)
        secondHandColor = prefs.getInt("second_hand_color", selectedColor)
        showBatteryWidget = prefs.getBoolean("widget_battery", true)
        showStepsWidget = prefs.getBoolean("widget_steps", false)
        showHeartWidget = prefs.getBoolean("widget_heart", false)
        textScale = prefs.getFloat("scale", 1f)
        selectedFont = prefs.getInt("font", 0).coerceIn(fonts.indices)
        selectedDateFont = prefs.getInt("date_font", 0).coerceIn(dateFonts.indices)
        widgetScale[WatchPreviewView.Element.BATTERY] = prefs.getFloat("battery_scale", 1f)
        widgetScale[WatchPreviewView.Element.STEPS] = prefs.getFloat("steps_scale", 1f)
        widgetScale[WatchPreviewView.Element.HEART] = prefs.getFloat("heart_scale", 1f)
        widgetColors[WatchPreviewView.Element.BATTERY] = prefs.getInt("battery_color", Color.WHITE)
        widgetColors[WatchPreviewView.Element.STEPS] = prefs.getInt("steps_color", Color.WHITE)
        widgetColors[WatchPreviewView.Element.HEART] = prefs.getInt("heart_color", Color.WHITE)
        widgetFormats[WatchPreviewView.Element.BATTERY] = prefs.getInt("battery_format", 0)
        widgetFormats[WatchPreviewView.Element.STEPS] = prefs.getInt("steps_format", 0)
        widgetFormats[WatchPreviewView.Element.HEART] = prefs.getInt("heart_format", 0)
        widgetFontIndex[WatchPreviewView.Element.BATTERY] = prefs.getInt("battery_font", 0).coerceIn(fonts.indices)
        widgetFontIndex[WatchPreviewView.Element.STEPS] = prefs.getInt("steps_font", 0).coerceIn(fonts.indices)
        widgetFontIndex[WatchPreviewView.Element.HEART] = prefs.getInt("heart_font", 0).coerceIn(fonts.indices)
        backgroundUri = prefs.getString("photo_uri", null)?.let { Uri.parse(it) }

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(22))
            setBackgroundColor(Color.rgb(15, 19, 25))
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(TextView(this).apply {
            text = "Watch Face Studio"
            textSize = 25f
            setTextColor(Color.WHITE)
        })
        content.addView(TextView(this).apply {
            text = "Atur elemen langsung pada pratinjau. Sentuh lalu geser untuk memindahkan."
            textSize = 13f
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(4), 0, dp(12))
        })

        preview = WatchPreviewView(this).apply {
            setAccent(selectedColor)
            setDigitalTextColors(digitalTimeColor, dateTextColor)
            setDateTextStyle(dateScale, dateBold)
            setTimeBold(timeBold)
            setTimeFormat24(timeFormat24)
            setAnalog(analog)
            setShowDate(showDate)
            setShowSeconds(showSeconds)
            setAnalogHandStyle(hourHandLength, minuteHandLength, secondHandLength, hourHandColor, minuteHandColor, secondHandColor)
            setWidgets(showBatteryWidget, showStepsWidget, showHeartWidget)
            setScale(textScale)
            setFont(fonts[selectedFont])
            setWidgetStyle(widgetScale, widgetColors)
            setWidgetBold(widgetBold)
            setWidgetFonts(widgetFontIndex.mapValues { fonts[it.value] })
            setPositions(
                prefs.getFloat("time_x", 0.5f), prefs.getFloat("time_y", 0.47f),
                prefs.getFloat("date_x", 0.5f), prefs.getFloat("date_y", 0.65f)
            )
            setWidgetPositions(
                prefs.getFloat("battery_x", 0.5f), prefs.getFloat("battery_y", 0.78f),
                prefs.getFloat("steps_x", 0.28f), prefs.getFloat("steps_y", 0.72f),
                prefs.getFloat("heart_x", 0.72f), prefs.getFloat("heart_y", 0.72f)
            )
            backgroundUri?.let { setPhoto(it) }
        }
        content.addView(preview, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(320)
        ).apply { bottomMargin = dp(8) })
        positionLabel = TextView(this).apply {
            text = "Pilih elemen, lalu geser langsung di pratinjau."
            textSize = 12f
            setTextColor(Color.rgb(174, 190, 207))
            setPadding(0, 0, 0, dp(10))
        }
        content.addView(positionLabel)

        section(content, "Mode tampilan")
        val styleRow = row()
        styleRow.addView(actionButton("Digital") {
            analog = false
            preview.setAnalog(false)
            positionLabel.text = "Mode digital: jam dan tanggal bisa dipindahkan."
        }, weighted())
        styleRow.addView(actionButton("Analog") {
            analog = true
            preview.setAnalog(true)
            positionLabel.text = "Mode analog: tanggal bisa dipindahkan."
        }, weighted())
        content.addView(styleRow)

        section(content, "Pilih elemen untuk dipindahkan")
        val elementRow = row()
        elementRow.addView(actionButton("Jam") {
            preview.selectElement(WatchPreviewView.Element.TIME)
            positionLabel.text = "Elemen jam dipilih. Sentuh dan geser angka jam."
        }, weighted())
        elementRow.addView(actionButton("Tanggal") {
            preview.selectElement(WatchPreviewView.Element.DATE)
            positionLabel.text = "Elemen tanggal dipilih. Sentuh dan geser tanggal."
        }, weighted())
        elementRow.addView(actionButton("Atur ulang posisi") {
            preview.resetPositions()
            positionLabel.text = "Posisi jam, tanggal, dan semua widget dikembalikan ke posisi awal."
        }, weighted())
        content.addView(elementRow)

        section(content, "Warna aksen")
        colorLabel = TextView(this).apply {
            text = "Warna aksen"
            textSize = 12f
            setTextColor(Color.LTGRAY)
            setPadding(0, dp(3), 0, dp(6))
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

        section(content, "Warna teks jam dan tanggal")
        val textColors = listOf(Color.WHITE, Color.rgb(72, 214, 190), Color.rgb(80, 160, 255), Color.rgb(255, 190, 70), Color.rgb(255, 100, 130), Color.rgb(190, 140, 255))
        content.addView(TextView(this).apply { text = "Warna angka jam digital"; setTextColor(Color.LTGRAY); textSize = 12f })
        val timeTextPalette = row()
        textColors.forEach { color ->
            timeTextPalette.addView(actionButton("●") {
                digitalTimeColor = color
                preview.setDigitalTextColors(digitalTimeColor, dateTextColor)
                prefs.edit().putInt("digital_time_color", digitalTimeColor).apply()
            }.apply { setTextColor(color) }, weighted())
        }
        content.addView(timeTextPalette)
        content.addView(TextView(this).apply { text = "Warna tanggal"; setTextColor(Color.LTGRAY); textSize = 12f })
        val dateTextPalette = row()
        textColors.forEach { color ->
            dateTextPalette.addView(actionButton("●") {
                dateTextColor = color
                preview.setDigitalTextColors(digitalTimeColor, dateTextColor)
                prefs.edit().putInt("date_text_color", dateTextColor).apply()
            }.apply { setTextColor(color) }, weighted())
        }
        content.addView(dateTextPalette)

        section(content, "Format waktu")
        content.addView(CheckBox(this).apply {
            text = "Gunakan format 24 jam"
            setTextColor(Color.WHITE)
            isChecked = timeFormat24
            setOnCheckedChangeListener { _, checked ->
                timeFormat24 = checked
                preview.setTimeFormat24(checked)
                prefs.edit().putBoolean("time_format_24", checked).apply()
            }
        })

        section(content, "Ketebalan angka jam")
        content.addView(CheckBox(this).apply {
            text = "Angka jam tebal"
            setTextColor(Color.WHITE)
            isChecked = timeBold
            setOnCheckedChangeListener { _, checked ->
                timeBold = checked
                preview.setTimeBold(checked)
                prefs.edit().putBoolean("time_bold", checked).apply()
            }
        })

        section(content, "Ukuran dan gaya tanggal")
        val dateSizeLabel = TextView(this).apply { text = "Ukuran tanggal: ${(dateScale * 100).toInt()}%"; setTextColor(Color.LTGRAY); textSize = 12f }
        content.addView(dateSizeLabel)
        content.addView(SeekBar(this).apply {
            max = 100
            progress = ((dateScale - 0.6f) / 1.2f * 100).toInt().coerceIn(0, 100)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) {
                        dateScale = 0.6f + progress / 100f * 1.2f
                        dateSizeLabel.text = "Ukuran tanggal: ${(dateScale * 100).toInt()}%"
                        preview.setDateTextStyle(dateScale, dateBold)
                        prefs.edit().putFloat("date_scale", dateScale).apply()
                    }
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        })
        content.addView(CheckBox(this).apply {
            text = "Tanggal tebal"
            setTextColor(Color.WHITE)
            isChecked = dateBold
            setOnCheckedChangeListener { _, checked ->
                dateBold = checked
                preview.setDateTextStyle(dateScale, dateBold)
                prefs.edit().putBoolean("date_bold", dateBold).apply()
            }
        })

        section(content, "Foto latar")
        val photoRow = row()
        photoRow.addView(actionButton("Pilih foto") {
            val pick = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "image/*"
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
            }
            startActivityForResult(pick, photoRequestCode)
        }, weighted())
        photoRow.addView(actionButton("Hapus foto") {
            backgroundUri = null
            preview.setPhoto(null)
        }, weighted())
        content.addView(photoRow)

        section(content, "Elemen tambahan")
        content.addView(CheckBox(this).apply {
            text = "Tampilkan tanggal"
            setTextColor(Color.WHITE)
            isChecked = showDate
            buttonTintList = android.content.res.ColorStateList.valueOf(selectedColor)
            setOnCheckedChangeListener { _, checked ->
                showDate = checked
                preview.setShowDate(checked)
            }
        })
        content.addView(actionButton("Ganti format tanggal") {
            dateFormat = (dateFormat + 1) % 3
            preview.setDateFormat(dateFormat)
        preview.setAnalogHandStyle(hourHandLength, minuteHandLength, secondHandLength, hourHandColor, minuteHandColor, secondHandColor)
            prefs.edit().putInt("date_format", dateFormat).apply()
            val label = listOf("EEE, dd MMM", "dd/MM/yyyy", "dd MMMM yyyy")[dateFormat]
            Toast.makeText(this, "Format tanggal: $label", Toast.LENGTH_SHORT).show()
        })
        content.addView(CheckBox(this).apply {
            text = "Tampilkan detik (digital)"
            setTextColor(Color.WHITE)
            isChecked = showSeconds
            buttonTintList = android.content.res.ColorStateList.valueOf(selectedColor)
            setOnCheckedChangeListener { _, checked ->
                showSeconds = checked
                preview.setShowSeconds(checked)
            }
        })

        section(content, "Pengaturan jarum analog")
        fun handLengthControl(label: String, initial: Float, minimum: Float, update: (Float) -> Unit) {
            content.addView(TextView(this).apply { text = label + ": " + (initial * 100).toInt() + "%"; setTextColor(Color.LTGRAY); textSize = 12f })
            content.addView(SeekBar(this).apply {
                max = 100
                progress = ((initial - minimum) / (0.98f - minimum) * 100).toInt().coerceIn(0, 100)
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                        val value = minimum + progress / 100f * (0.98f - minimum)
                        update(value)
                        preview.setAnalogHandStyle(hourHandLength, minuteHandLength, secondHandLength, hourHandColor, minuteHandColor, secondHandColor)
                    }
                    override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                    override fun onStopTrackingTouch(seekBar: SeekBar?) {}
                })
            })
        }
        handLengthControl("Panjang jarum jam", hourHandLength, 0.25f) { hourHandLength = it }
        handLengthControl("Panjang jarum menit", minuteHandLength, 0.35f) { minuteHandLength = it }
        handLengthControl("Panjang jarum detik", secondHandLength, 0.35f) { secondHandLength = it }
        val handColors = listOf(Color.WHITE, Color.rgb(72, 214, 190), Color.rgb(80, 160, 255), Color.rgb(255, 190, 70), Color.rgb(255, 100, 130), Color.rgb(190, 140, 255))
        fun handColorRow(label: String, update: (Int) -> Unit) {
            content.addView(TextView(this).apply { text = label; setTextColor(Color.LTGRAY); textSize = 12f })
            val handRow = row()
            handColors.forEach { color ->
                handRow.addView(actionButton("●") {
                    update(color)
                    preview.setAnalogHandStyle(hourHandLength, minuteHandLength, secondHandLength, hourHandColor, minuteHandColor, secondHandColor)
                }.apply { setTextColor(color) }, weighted())
            }
            content.addView(handRow)
        }
        handColorRow("Warna jarum jam") { hourHandColor = it }
        handColorRow("Warna jarum menit") { minuteHandColor = it }
        handColorRow("Warna jarum detik") { secondHandColor = it }

        section(content, "Widget pada tampilan jam")
        content.addView(CheckBox(this).apply { text = "Baterai (data menunggu koneksi jam)"; setTextColor(Color.WHITE); isChecked = showBatteryWidget; setOnCheckedChangeListener { _, v -> showBatteryWidget = v; preview.setWidgets(showBatteryWidget, showStepsWidget, showHeartWidget) } })
        content.addView(CheckBox(this).apply { text = "Langkah (data belum tersedia)"; setTextColor(Color.WHITE); isChecked = showStepsWidget; setOnCheckedChangeListener { _, v -> showStepsWidget = v; preview.setWidgets(showBatteryWidget, showStepsWidget, showHeartWidget) } })
        content.addView(CheckBox(this).apply { text = "Detak jantung (data belum tersedia)"; setTextColor(Color.WHITE); isChecked = showHeartWidget; setOnCheckedChangeListener { _, v -> showHeartWidget = v; preview.setWidgets(showBatteryWidget, showStepsWidget, showHeartWidget) } })
        val widgetRow = row()
        widgetRow.addView(actionButton("Baterai") { preview.selectElement(WatchPreviewView.Element.BATTERY); positionLabel.text = "Geser widget baterai pada pratinjau." }, weighted())
        widgetRow.addView(actionButton("Langkah") { preview.selectElement(WatchPreviewView.Element.STEPS); positionLabel.text = "Geser widget langkah pada pratinjau." }, weighted())
        widgetRow.addView(actionButton("Detak") { preview.selectElement(WatchPreviewView.Element.HEART); positionLabel.text = "Geser widget detak pada pratinjau." }, weighted())
        content.addView(widgetRow)
        section(content, "Tampilan tiap widget")
        fun selectedWidgetPosition(): Pair<Float, Float> {
            val p = preview.getWidgetPositions()
            val index = when (selectedWidget) {
                WatchPreviewView.Element.BATTERY -> 0
                WatchPreviewView.Element.STEPS -> 2
                else -> 4
            }
            return p[index] to p[index + 1]
        }
        fun setSelectedWidgetPosition(horizontal: Boolean, progress: Int) {
            val p = preview.getWidgetPositions()
            val index = when (selectedWidget) {
                WatchPreviewView.Element.BATTERY -> 0
                WatchPreviewView.Element.STEPS -> 2
                else -> 4
            }
            val value = if (horizontal) 0.15f + progress / 100f * 0.70f else 0.20f + progress / 100f * 0.65f
            p[index + if (horizontal) 0 else 1] = value
            preview.setWidgetPositions(p[0], p[1], p[2], p[3], p[4], p[5])
            val keys = when (selectedWidget) {
                WatchPreviewView.Element.BATTERY -> Pair("battery_x", "battery_y")
                WatchPreviewView.Element.STEPS -> Pair("steps_x", "steps_y")
                else -> Pair("heart_x", "heart_y")
            }
            prefs.edit().putFloat(if (horizontal) keys.first else keys.second, value).apply()
        }
        val widgetXBar = SeekBar(this).apply {
            max = 100
            progress = (((selectedWidgetPosition().first - 0.15f) / 0.70f) * 100).toInt().coerceIn(0, 100)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) setSelectedWidgetPosition(true, progress)
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        val widgetYBar = SeekBar(this).apply {
            max = 100
            progress = (((selectedWidgetPosition().second - 0.20f) / 0.65f) * 100).toInt().coerceIn(0, 100)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) setSelectedWidgetPosition(false, progress)
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        fun syncSelectedWidgetControls() {
            widgetSizeBar.progress = (((widgetScale[selectedWidget] ?: 1f) - 0.7f) / 0.8f * 100).toInt().coerceIn(0, 100)
            val pos = selectedWidgetPosition()
            widgetXBar.progress = (((pos.first - 0.15f) / 0.70f) * 100).toInt().coerceIn(0, 100)
            widgetYBar.progress = (((pos.second - 0.20f) / 0.65f) * 100).toInt().coerceIn(0, 100)
        }
        val chooseWidgetRow = row()
        chooseWidgetRow.addView(actionButton("Baterai") { selectedWidget = WatchPreviewView.Element.BATTERY; preview.selectElement(selectedWidget); syncSelectedWidgetControls() }, weighted())
        chooseWidgetRow.addView(actionButton("Langkah") { selectedWidget = WatchPreviewView.Element.STEPS; preview.selectElement(selectedWidget); syncSelectedWidgetControls() }, weighted())
        chooseWidgetRow.addView(actionButton("Detak") { selectedWidget = WatchPreviewView.Element.HEART; preview.selectElement(selectedWidget); syncSelectedWidgetControls() }, weighted())
        content.addView(chooseWidgetRow)
        content.addView(TextView(this).apply { text = "Posisi horizontal widget terpilih"; setTextColor(Color.LTGRAY); textSize = 12f })
        content.addView(widgetXBar)
        content.addView(TextView(this).apply { text = "Posisi vertikal widget terpilih"; setTextColor(Color.LTGRAY); textSize = 12f })
        content.addView(widgetYBar)
        content.addView(TextView(this).apply { text = "Ukuran widget terpilih"; setTextColor(Color.LTGRAY); textSize = 12f })
        widgetSizeBar = SeekBar(this).apply {
            max = 100
            progress = (((widgetScale[selectedWidget] ?: 1f) - 0.7f) / 0.8f * 100).toInt().coerceIn(0, 100)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) { widgetScale[selectedWidget] = 0.7f + progress / 100f * 0.8f; preview.setWidgetStyle(widgetScale, widgetColors) }
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        content.addView(widgetSizeBar)
        content.addView(TextView(this).apply { text = "Warna widget terpilih"; setTextColor(Color.LTGRAY); textSize = 12f })
        val widgetPalette = row()
        listOf(Color.WHITE, Color.rgb(72, 214, 190), Color.rgb(80, 160, 255), Color.rgb(255, 190, 70), Color.rgb(255, 100, 130), Color.rgb(190, 140, 255)).forEach { color ->
            widgetPalette.addView(actionButton("●") { widgetColors[selectedWidget] = color; preview.setWidgetStyle(widgetScale, widgetColors) }.apply { setTextColor(color) }, weighted())
        }
        content.addView(widgetPalette)
        content.addView(actionButton("Ganti format widget terpilih") {
            widgetFormats[selectedWidget] = ((widgetFormats[selectedWidget] ?: 0) + 1) % 2
            preview.setWidgetFormats(widgetFormats)
        })
        content.addView(actionButton("Ubah ketebalan widget terpilih") {
            widgetBold[selectedWidget] = !(widgetBold[selectedWidget] ?: true)
            preview.setWidgetBold(widgetBold)
            prefs.edit().putBoolean(when (selectedWidget) { WatchPreviewView.Element.BATTERY -> "battery_bold"; WatchPreviewView.Element.STEPS -> "steps_bold"; else -> "heart_bold" }, widgetBold[selectedWidget] ?: true).apply()
            Toast.makeText(this, if (widgetBold[selectedWidget] == true) "Widget tebal" else "Widget normal", Toast.LENGTH_SHORT).show()
        })
        content.addView(actionButton("Ganti font widget terpilih") {
            widgetFontIndex[selectedWidget] = ((widgetFontIndex[selectedWidget] ?: 0) + 1) % fonts.size
            preview.setWidgetFonts(widgetFontIndex.mapValues { fonts[it.value] })
            val labels = listOf("Sans Light", "Sans", "Serif", "Monospace")
            prefs.edit().putInt(when (selectedWidget) { WatchPreviewView.Element.BATTERY -> "battery_font"; WatchPreviewView.Element.STEPS -> "steps_font"; else -> "heart_font" }, widgetFontIndex[selectedWidget] ?: 0).apply()
            Toast.makeText(this, "Font: ${labels[widgetFontIndex[selectedWidget] ?: 0]}", Toast.LENGTH_SHORT).show()
        })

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
        content.addView(actionButton("Ganti jenis font") {
            selectedFont = (selectedFont + 1) % fonts.size
            preview.setFont(fonts[selectedFont])
        preview.setDateFont(dateFonts[selectedDateFont])
            Toast.makeText(this, "Font jam: ${fonts[selectedFont]}", Toast.LENGTH_SHORT).show()
        })
        content.addView(actionButton("Ganti font tanggal") {
            selectedDateFont = (selectedDateFont + 1) % dateFonts.size
            preview.setDateFont(dateFonts[selectedDateFont])
            prefs.edit().putInt("date_font", selectedDateFont).apply()
            Toast.makeText(this, "Font tanggal: ${dateFonts[selectedDateFont]}", Toast.LENGTH_SHORT).show()
        })

        section(content, "Desain tersimpan")
        content.addView(actionButton("Simpan desain di HP") { saveDesign() })
        content.addView(actionButton("Buka desain tersimpan") { restoreDesign() })
        content.addView(actionButton("Hapus desain tersimpan") { deleteSavedDesign() })
        content.addView(actionButton("Kirim ke jam") {
            Toast.makeText(this, "Desain lokal siap. Pengiriman ke Aolon GT5 Pro belum tersedia karena format watch face belum diketahui.", Toast.LENGTH_LONG).show()
        })
        content.addView(TextView(this).apply {
            text = "Perubahan ini tersimpan sebagai desain lokal di HP. Pengiriman ke jam belum diaktifkan sampai format file dan perintah Bluetooth Aolon GT5 Pro diketahui."
            textSize = 12f
            setTextColor(Color.rgb(190, 198, 210))
            setPadding(dp(4), dp(12), dp(4), dp(8))
        })
        content.addView(actionButton("Kembali") { finish() })

        scroll.addView(content)
        page.addView(scroll)
        setContentView(page)
    }

    @Deprecated("Deprecated in Android API; retained for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == photoRequestCode && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            try {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                backgroundUri = uri
                preview.setPhoto(uri)
                Toast.makeText(this, "Foto dipasang pada pratinjau.", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this, "Foto tidak dapat dibuka: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun saveDesign() {
        val nameInput = EditText(this).apply {
            hint = "Contoh: Minimalis Hijau"
            setSingleLine(true)
        }
        AlertDialog.Builder(this)
            .setTitle("Simpan desain baru")
            .setMessage("Beri nama untuk desain watch face ini.")
            .setView(nameInput)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Simpan") { _, _ ->
                val name = nameInput.text.toString().trim().ifBlank {
                    "Desain ${SimpleDateFormat("dd-MM HH:mm", Locale.getDefault()).format(Date())}"
                }
                val designs = readDesigns()
                val snapshot = captureDesign()
                snapshot.put("name", name)
                snapshot.put("saved_at", System.currentTimeMillis())
                designs.put(snapshot)
                prefs.edit().putString("design_library", designs.toString()).apply()
                Toast.makeText(this, "Desain '$name' disimpan.", Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    private fun captureDesign() = org.json.JSONObject().apply {
        val pos = preview.getPositions()
        put("color", selectedColor)
        put("digital_time_color", digitalTimeColor)
        put("date_text_color", dateTextColor)
        put("date_scale", dateScale.toDouble())
        put("date_bold", dateBold)
        put("time_bold", timeBold)
        put("time_format_24", timeFormat24)
        put("date_font", selectedDateFont)
        put("analog", analog)
        put("date", showDate)
        put("seconds", showSeconds)
        put("date_format", dateFormat)
        put("hour_hand_length", hourHandLength.toDouble())
        put("minute_hand_length", minuteHandLength.toDouble())
        put("second_hand_length", secondHandLength.toDouble())
        put("hour_hand_color", hourHandColor)
        put("minute_hand_color", minuteHandColor)
        put("second_hand_color", secondHandColor)
        put("widget_battery", showBatteryWidget)
        put("widget_steps", showStepsWidget)
        put("widget_heart", showHeartWidget)
        put("scale", textScale.toDouble())
        put("font", selectedFont)
        put("battery_scale", widgetScale[WatchPreviewView.Element.BATTERY] ?: 1f)
        put("steps_scale", widgetScale[WatchPreviewView.Element.STEPS] ?: 1f)
        put("heart_scale", widgetScale[WatchPreviewView.Element.HEART] ?: 1f)
        put("battery_color", widgetColors[WatchPreviewView.Element.BATTERY] ?: Color.WHITE)
        put("steps_color", widgetColors[WatchPreviewView.Element.STEPS] ?: Color.WHITE)
        put("heart_color", widgetColors[WatchPreviewView.Element.HEART] ?: Color.WHITE)
        put("battery_format", widgetFormats[WatchPreviewView.Element.BATTERY] ?: 0)
        put("steps_format", widgetFormats[WatchPreviewView.Element.STEPS] ?: 0)
        put("heart_format", widgetFormats[WatchPreviewView.Element.HEART] ?: 0)
        put("battery_bold", widgetBold[WatchPreviewView.Element.BATTERY] ?: true)
        put("steps_bold", widgetBold[WatchPreviewView.Element.STEPS] ?: true)
        put("heart_bold", widgetBold[WatchPreviewView.Element.HEART] ?: true)
        put("battery_font", widgetFontIndex[WatchPreviewView.Element.BATTERY] ?: 0)
        put("steps_font", widgetFontIndex[WatchPreviewView.Element.STEPS] ?: 0)
        put("heart_font", widgetFontIndex[WatchPreviewView.Element.HEART] ?: 0)
        put("time_x", pos[0].toDouble())
        put("time_y", pos[1].toDouble())
        put("date_x", pos[2].toDouble())
        put("date_y", pos[3].toDouble())
        val widgetPos = preview.getWidgetPositions()
        put("battery_x", widgetPos[0].toDouble())
        put("battery_y", widgetPos[1].toDouble())
        put("steps_x", widgetPos[2].toDouble())
        put("steps_y", widgetPos[3].toDouble())
        put("heart_x", widgetPos[4].toDouble())
        put("heart_y", widgetPos[5].toDouble())
        put("photo_uri", backgroundUri?.toString() ?: "")
    }

    private fun readDesigns(): org.json.JSONArray {
        return try {
            org.json.JSONArray(prefs.getString("design_library", "[]"))
        } catch (_: Exception) {
            org.json.JSONArray()
        }
    }

    private fun restoreDesign() {
        val designs = readDesigns()
        if (designs.length() == 0) {
            Toast.makeText(this, "Belum ada desain tersimpan.", Toast.LENGTH_SHORT).show()
            return
        }
        val names = Array(designs.length()) { i ->
            designs.optJSONObject(i)?.optString("name", "Desain ${i + 1}") ?: "Desain ${i + 1}"
        }
        AlertDialog.Builder(this)
            .setTitle("Pilih desain")
            .setItems(names) { _, which ->
                val item = designs.optJSONObject(which) ?: return@setItems
                applyDesign(item)
                Toast.makeText(this, "Desain '${names[which]}' dibuka.", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Tutup", null)
            .show()
    }

    private fun deleteSavedDesign() {
        val designs = readDesigns()
        if (designs.length() == 0) {
            Toast.makeText(this, "Belum ada desain tersimpan.", Toast.LENGTH_SHORT).show()
            return
        }
        val names = Array(designs.length()) { i ->
            designs.optJSONObject(i)?.optString("name", "Desain ${i + 1}") ?: "Desain ${i + 1}"
        }
        AlertDialog.Builder(this)
            .setTitle("Pilih desain untuk dihapus")
            .setItems(names) { _, which ->
                AlertDialog.Builder(this)
                    .setMessage("Hapus desain '${names[which]}'?")
                    .setNegativeButton("Batal", null)
                    .setPositiveButton("Hapus") { _, _ ->
                        val updated = org.json.JSONArray()
                        for (i in 0 until designs.length()) {
                            if (i != which) updated.put(designs.getJSONObject(i))
                        }
                        prefs.edit().putString("design_library", updated.toString()).apply()
                        Toast.makeText(this, "Desain dihapus.", Toast.LENGTH_SHORT).show()
                    }
                    .show()
            }
            .setNegativeButton("Tutup", null)
            .show()
    }

    private fun applyDesign(item: org.json.JSONObject) {
        selectedColor = item.optInt("color", Color.rgb(72, 214, 190))
        digitalTimeColor = item.optInt("digital_time_color", Color.WHITE)
        dateTextColor = item.optInt("date_text_color", selectedColor)
        dateScale = item.optDouble("date_scale", 1.0).toFloat().coerceIn(0.6f, 1.8f)
        dateBold = item.optBoolean("date_bold", true)
        timeBold = item.optBoolean("time_bold", false)
        timeFormat24 = item.optBoolean("time_format_24", true)
        analog = item.optBoolean("analog", false)
        showDate = item.optBoolean("date", true)
        dateFormat = item.optInt("date_format", 0).coerceIn(0, 2)
        hourHandLength = item.optDouble("hour_hand_length", 0.52).toFloat().coerceIn(0.25f, 0.9f)
        minuteHandLength = item.optDouble("minute_hand_length", 0.78).toFloat().coerceIn(0.35f, 0.98f)
        secondHandLength = item.optDouble("second_hand_length", 0.86).toFloat().coerceIn(0.35f, 0.98f)
        hourHandColor = item.optInt("hour_hand_color", Color.WHITE)
        minuteHandColor = item.optInt("minute_hand_color", Color.WHITE)
        secondHandColor = item.optInt("second_hand_color", selectedColor)
        showSeconds = item.optBoolean("seconds", false)
        showBatteryWidget = item.optBoolean("widget_battery", true)
        showStepsWidget = item.optBoolean("widget_steps", false)
        showHeartWidget = item.optBoolean("widget_heart", false)
        textScale = item.optDouble("scale", 1.0).toFloat().coerceIn(0.7f, 1.5f)
        selectedFont = item.optInt("font", 0).coerceIn(fonts.indices)
        selectedDateFont = item.optInt("date_font", 0).coerceIn(dateFonts.indices)
        widgetScale[WatchPreviewView.Element.BATTERY] = item.optDouble("battery_scale", 1.0).toFloat().coerceIn(0.7f, 1.5f)
        widgetScale[WatchPreviewView.Element.STEPS] = item.optDouble("steps_scale", 1.0).toFloat().coerceIn(0.7f, 1.5f)
        widgetScale[WatchPreviewView.Element.HEART] = item.optDouble("heart_scale", 1.0).toFloat().coerceIn(0.7f, 1.5f)
        widgetColors[WatchPreviewView.Element.BATTERY] = item.optInt("battery_color", Color.WHITE)
        widgetColors[WatchPreviewView.Element.STEPS] = item.optInt("steps_color", Color.WHITE)
        widgetColors[WatchPreviewView.Element.HEART] = item.optInt("heart_color", Color.WHITE)
        widgetFormats[WatchPreviewView.Element.BATTERY] = item.optInt("battery_format", 0).coerceIn(0, 1)
        widgetFormats[WatchPreviewView.Element.STEPS] = item.optInt("steps_format", 0).coerceIn(0, 1)
        widgetFormats[WatchPreviewView.Element.HEART] = item.optInt("heart_format", 0).coerceIn(0, 1)
        widgetBold[WatchPreviewView.Element.BATTERY] = item.optBoolean("battery_bold", true)
        widgetBold[WatchPreviewView.Element.STEPS] = item.optBoolean("steps_bold", true)
        widgetBold[WatchPreviewView.Element.HEART] = item.optBoolean("heart_bold", true)
        widgetFontIndex[WatchPreviewView.Element.BATTERY] = item.optInt("battery_font", 0).coerceIn(fonts.indices)
        widgetFontIndex[WatchPreviewView.Element.STEPS] = item.optInt("steps_font", 0).coerceIn(fonts.indices)
        widgetFontIndex[WatchPreviewView.Element.HEART] = item.optInt("heart_font", 0).coerceIn(fonts.indices)
        backgroundUri = item.optString("photo_uri", "").takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
        preview.setAccent(selectedColor)
        preview.setDigitalTextColors(digitalTimeColor, dateTextColor)
        preview.setDateTextStyle(dateScale, dateBold)
        preview.setTimeBold(timeBold)
        preview.setTimeFormat24(timeFormat24)
        preview.setAnalog(analog)
        preview.setShowDate(showDate)
        preview.setDateFormat(dateFormat)
        preview.setShowSeconds(showSeconds)
        preview.setWidgets(showBatteryWidget, showStepsWidget, showHeartWidget)
        preview.setScale(textScale)
        preview.setFont(fonts[selectedFont])
        preview.setDateFont(dateFonts[selectedDateFont])
        preview.setWidgetStyle(widgetScale, widgetColors)
        preview.setWidgetFormats(widgetFormats)
        preview.setWidgetBold(widgetBold)
        preview.setWidgetFonts(widgetFontIndex.mapValues { fonts[it.value] })
        val timeX = item.optDouble("time_x", 0.5).toFloat()
        val timeY = item.optDouble("time_y", 0.47).toFloat()
        val dateX = item.optDouble("date_x", 0.5).toFloat()
        val dateY = item.optDouble("date_y", 0.65).toFloat()
        preview.setPositions(timeX, timeY, dateX, dateY)
        preview.setWidgetPositions(
            item.optDouble("battery_x", 0.5).toFloat(), item.optDouble("battery_y", 0.78).toFloat(),
            item.optDouble("steps_x", 0.28).toFloat(), item.optDouble("steps_y", 0.72).toFloat(),
            item.optDouble("heart_x", 0.72).toFloat(), item.optDouble("heart_y", 0.72).toFloat()
        )
        preview.setPhoto(backgroundUri)
        colorLabel.text = "Warna desain dipulihkan"
        sizeLabel.text = "Ukuran: ${(textScale * 100).toInt()}%"
        prefs.edit()
            .putInt("color", selectedColor)
            .putInt("digital_time_color", digitalTimeColor)
            .putInt("date_text_color", dateTextColor)
            .putFloat("date_scale", dateScale)
            .putBoolean("date_bold", dateBold)
            .putBoolean("time_bold", timeBold)
            .putBoolean("time_format_24", timeFormat24)
            .putBoolean("analog", analog)
            .putBoolean("date", showDate)
            .putInt("date_format", dateFormat)
            .putFloat("hour_hand_length", hourHandLength)
            .putFloat("minute_hand_length", minuteHandLength)
            .putFloat("second_hand_length", secondHandLength)
            .putInt("hour_hand_color", hourHandColor)
            .putInt("minute_hand_color", minuteHandColor)
            .putInt("second_hand_color", secondHandColor)
            .putBoolean("seconds", showSeconds)
            .putBoolean("widget_battery", showBatteryWidget)
            .putBoolean("widget_steps", showStepsWidget)
            .putBoolean("widget_heart", showHeartWidget)
            .putFloat("scale", textScale)
            .putInt("font", selectedFont)
            .putInt("date_font", selectedDateFont)
            .putFloat("battery_scale", widgetScale[WatchPreviewView.Element.BATTERY] ?: 1f)
            .putFloat("steps_scale", widgetScale[WatchPreviewView.Element.STEPS] ?: 1f)
            .putFloat("heart_scale", widgetScale[WatchPreviewView.Element.HEART] ?: 1f)
            .putInt("battery_color", widgetColors[WatchPreviewView.Element.BATTERY] ?: Color.WHITE)
            .putInt("steps_color", widgetColors[WatchPreviewView.Element.STEPS] ?: Color.WHITE)
            .putInt("heart_color", widgetColors[WatchPreviewView.Element.HEART] ?: Color.WHITE)
            .putInt("battery_format", widgetFormats[WatchPreviewView.Element.BATTERY] ?: 0)
            .putInt("steps_format", widgetFormats[WatchPreviewView.Element.STEPS] ?: 0)
            .putInt("heart_format", widgetFormats[WatchPreviewView.Element.HEART] ?: 0)
            .putFloat("time_x", timeX)
            .putFloat("time_y", timeY)
            .putFloat("date_x", dateX)
            .putFloat("date_y", dateY)
            .putFloat("battery_x", item.optDouble("battery_x", 0.5).toFloat())
            .putFloat("battery_y", item.optDouble("battery_y", 0.78).toFloat())
            .putFloat("steps_x", item.optDouble("steps_x", 0.28).toFloat())
            .putFloat("steps_y", item.optDouble("steps_y", 0.72).toFloat())
            .putFloat("heart_x", item.optDouble("heart_x", 0.72).toFloat())
            .putFloat("heart_y", item.optDouble("heart_y", 0.72).toFloat())
            .putString("photo_uri", backgroundUri?.toString())
            .apply()
    }

    private fun section(parent: LinearLayout, title: String) {
        parent.addView(TextView(this).apply {
            text = title
            textSize = 16f
            setTextColor(Color.WHITE)
            setPadding(0, dp(15), 0, dp(7))
        })
    }

    private fun row() = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
    private fun weighted() = LinearLayout.LayoutParams(0, dp(48), 1f).apply {
        marginEnd = dp(4)
        bottomMargin = dp(4)
    }
    private fun actionButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        setOnClickListener { action() }
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}

private class WatchPreviewView(context: android.content.Context) : View(context) {
    enum class Element { TIME, DATE, BATTERY, STEPS, HEART }

    private val facePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
    }
    private val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var accent = Color.rgb(72, 214, 190)
    private var digitalTimeTint = Color.WHITE
    private var dateTint = Color.rgb(72, 214, 190)
    private var dateTextScale = 1f
    private var dateTextBold = true
    private var digitalTimeBold = false
    private var dateFont = "sans-serif"
    private var use24HourTime = true
    private var analog = false
    private var showDate = true
    private var showSeconds = false
    private var dateFormat = 0
    private var hourHandLength = 0.52f
    private var minuteHandLength = 0.78f
    private var secondHandLength = 0.86f
    private var hourHandColor = Color.WHITE
    private var minuteHandColor = Color.WHITE
    private var secondHandColor = Color.rgb(72, 214, 190)
    private var showBatteryWidget = true
    private var showStepsWidget = false
    private var showHeartWidget = false
    private var batteryX = 0.5f
    private var batteryY = 0.78f
    private var stepsX = 0.28f
    private var stepsY = 0.72f
    private var heartX = 0.72f
    private var heartY = 0.72f
    private var widgetSizes = mutableMapOf(Element.BATTERY to 1f, Element.STEPS to 1f, Element.HEART to 1f)
    private var widgetTints = mutableMapOf(Element.BATTERY to Color.WHITE, Element.STEPS to Color.WHITE, Element.HEART to Color.WHITE)
    private var widgetStyles = mutableMapOf(Element.BATTERY to 0, Element.STEPS to 0, Element.HEART to 0)
    private var widgetWeights = mutableMapOf(Element.BATTERY to true, Element.STEPS to true, Element.HEART to true)
    private var widgetTypefaces = mutableMapOf(Element.BATTERY to "sans-serif-light", Element.STEPS to "sans-serif-light", Element.HEART to "sans-serif-light")
    private var scale = 1f
    private var font = "sans-serif-light"
    private var photo: Bitmap? = null
    private var timeX = 0.5f
    private var timeY = 0.47f
    private var dateX = 0.5f
    private var dateY = 0.65f
    private var selectedElement = Element.TIME
    private var dragging = false
    private var faceBounds = RectF()
    private val tickHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            invalidate()
            tickHandler.postDelayed(this, 1000)
        }
    }

    init { tickHandler.post(tick) }

    fun setAccent(value: Int) { accent = value; invalidate() }
    fun setDigitalTextColors(timeColor: Int, dateColor: Int) { digitalTimeTint = timeColor; dateTint = dateColor; invalidate() }
    fun setDateTextStyle(size: Float, bold: Boolean) { dateTextScale = size.coerceIn(0.6f, 1.8f); dateTextBold = bold; invalidate() }
    fun setTimeBold(bold: Boolean) { digitalTimeBold = bold; invalidate() }
    fun setTimeFormat24(enabled: Boolean) { use24HourTime = enabled; invalidate() }
    fun setAnalog(value: Boolean) { analog = value; invalidate() }
    fun setShowDate(value: Boolean) { showDate = value; invalidate() }
    fun setShowSeconds(value: Boolean) { showSeconds = value; invalidate() }
    fun setDateFormat(value: Int) { dateFormat = value.coerceIn(0, 2); invalidate() }
    fun setAnalogHandStyle(hourLength: Float, minuteLength: Float, secondLength: Float, hourColor: Int, minuteColor: Int, secondColor: Int) {
        hourHandLength = hourLength.coerceIn(0.25f, 0.9f)
        minuteHandLength = minuteLength.coerceIn(0.35f, 0.98f)
        secondHandLength = secondLength.coerceIn(0.35f, 0.98f)
        hourHandColor = hourColor; minuteHandColor = minuteColor; secondHandColor = secondColor
        invalidate()
    }
    fun setWidgets(battery: Boolean, steps: Boolean, heart: Boolean) { showBatteryWidget = battery; showStepsWidget = steps; showHeartWidget = heart; invalidate() }
    fun setWidgetStyle(sizes: Map<Element, Float>, colors: Map<Element, Int>) { widgetSizes = sizes.toMutableMap(); widgetTints = colors.toMutableMap(); invalidate() }
    fun setWidgetFormats(formats: Map<Element, Int>) { widgetStyles = formats.toMutableMap(); invalidate() }
    fun setWidgetBold(weights: Map<Element, Boolean>) { widgetWeights = weights.toMutableMap(); invalidate() }
    fun setWidgetFonts(typefaces: Map<Element, String>) { widgetTypefaces = typefaces.toMutableMap(); invalidate() }
    fun setScale(value: Float) { scale = value; invalidate() }
    fun setFont(value: String) { font = value; invalidate() }
    fun setDateFont(value: String) { dateFont = value; invalidate() }
    fun selectElement(value: Element) { selectedElement = value; invalidate() }
    fun setPositions(tx: Float, ty: Float, dx: Float, dy: Float) {
        timeX = tx.coerceIn(0.15f, 0.85f)
        timeY = ty.coerceIn(0.2f, 0.8f)
        dateX = dx.coerceIn(0.15f, 0.85f)
        dateY = dy.coerceIn(0.2f, 0.8f)
        invalidate()
    }
    fun getPositions() = floatArrayOf(timeX, timeY, dateX, dateY)
    fun getWidgetPositions() = floatArrayOf(batteryX, batteryY, stepsX, stepsY, heartX, heartY)
    fun setWidgetPositions(bx: Float, by: Float, sx: Float, sy: Float, hx: Float, hy: Float) {
        batteryX = bx.coerceIn(0.15f, 0.85f); batteryY = by.coerceIn(0.2f, 0.85f)
        stepsX = sx.coerceIn(0.15f, 0.85f); stepsY = sy.coerceIn(0.2f, 0.85f)
        heartX = hx.coerceIn(0.15f, 0.85f); heartY = hy.coerceIn(0.2f, 0.85f)
        invalidate()
    }
    fun resetPositions() {
        timeX = 0.5f; timeY = 0.47f
        dateX = 0.5f; dateY = 0.65f
        batteryX = 0.5f; batteryY = 0.78f
        stepsX = 0.28f; stepsY = 0.72f
        heartX = 0.72f; heartY = 0.72f
        invalidate()
    }
    fun setPhoto(uri: Uri?) {
        photo = if (uri == null) null else try {
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
        } catch (_: Exception) { null }
        invalidate()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val side = min(width.toFloat() - dp(12), height.toFloat() - dp(12))
        if (side <= 0f) return false
        val cx = width / 2f
        val cy = height / 2f
        val left = cx - side / 2f
        val top = cy - side / 2f
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val points = mutableListOf<Pair<Element, Float>>()
                points.add(Pair(Element.TIME, hypot(event.x - (left + timeX * side), event.y - (top + timeY * side))))
                if (showDate) points.add(Pair(Element.DATE, hypot(event.x - (left + dateX * side), event.y - (top + dateY * side))))
                if (showBatteryWidget) points.add(Pair(Element.BATTERY, hypot(event.x - (left + batteryX * side), event.y - (top + batteryY * side))))
                if (showStepsWidget) points.add(Pair(Element.STEPS, hypot(event.x - (left + stepsX * side), event.y - (top + stepsY * side))))
                if (showHeartWidget) points.add(Pair(Element.HEART, hypot(event.x - (left + heartX * side), event.y - (top + heartY * side))))
                selectedElement = points.minByOrNull { it.second }?.first ?: Element.TIME
                dragging = true
                moveSelected(event.x, event.y, left, top, side)
                parent?.requestDisallowInterceptTouchEvent(true)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (dragging) {
                    moveSelected(event.x, event.y, left, top, side)
                    return true
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                dragging = false
                parent?.requestDisallowInterceptTouchEvent(false)
                performClick()
                return true
            }
        }
        return true
    }

    private fun moveSelected(x: Float, y: Float, left: Float, top: Float, side: Float) {
        val nx = ((x - left) / side).coerceIn(0.15f, 0.85f)
        val ny = ((y - top) / side).coerceIn(0.2f, 0.8f)
        when (selectedElement) {
            Element.TIME -> if (!analog) { timeX = nx; timeY = ny }
            Element.DATE -> if (showDate) { dateX = nx; dateY = ny }
            Element.BATTERY -> if (showBatteryWidget) { batteryX = nx; batteryY = ny }
            Element.STEPS -> if (showStepsWidget) { stepsX = nx; stepsY = ny }
            Element.HEART -> if (showHeartWidget) { heartX = nx; heartY = ny }
        }
        invalidate()
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val side = min(width.toFloat() - dp(12), height.toFloat() - dp(12))
        val cx = width / 2f
        val cy = height / 2f
        faceBounds = RectF(cx - side / 2, cy - side / 2, cx + side / 2, cy + side / 2)
        facePaint.color = Color.rgb(5, 8, 13)
        canvas.drawOval(faceBounds, facePaint)
        val save = canvas.save()
        val clip = Path().apply { addOval(faceBounds, Path.Direction.CW) }
        canvas.clipPath(clip)
        photo?.let { bitmap ->
            val factor = max(side / bitmap.width, side / bitmap.height)
            val w = bitmap.width * factor
            val h = bitmap.height * factor
            canvas.drawBitmap(bitmap, null, RectF(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2), facePaint)
            facePaint.color = 0x66000000
            canvas.drawRect(faceBounds, facePaint)
        }
        accentPaint.color = accent
        accentPaint.style = Paint.Style.STROKE
        accentPaint.strokeWidth = dp(2)
        canvas.drawOval(faceBounds, accentPaint)
        accentPaint.style = Paint.Style.FILL
        if (analog) drawAnalog(canvas, cx, cy, side) else drawDigital(canvas, faceBounds.left, faceBounds.top, side)
        canvas.restoreToCount(save)
        facePaint.color = Color.rgb(45, 53, 65)
        facePaint.style = Paint.Style.STROKE
        facePaint.strokeWidth = dp(1)
        canvas.drawOval(faceBounds, facePaint)
        facePaint.style = Paint.Style.FILL
        tickHandler.removeCallbacks(tick)
        tickHandler.postDelayed(tick, 1000)
    }

    private fun drawDigital(canvas: Canvas, left: Float, top: Float, side: Float) {
        val timePattern = when {
            use24HourTime && showSeconds -> "HH:mm:ss"
            use24HourTime -> "HH:mm"
            showSeconds -> "hh:mm:ss a"
            else -> "hh:mm a"
        }
        val time = SimpleDateFormat(timePattern, Locale.getDefault()).format(Date())
        textPaint.color = digitalTimeTint
        textPaint.textSize = side * 0.205f * scale
        textPaint.typeface = android.graphics.Typeface.create(font, if (digitalTimeBold) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
        val tx = left + timeX * side
        val ty = top + timeY * side
        canvas.drawText(time, tx, ty, textPaint)
        if (showDate) {
            textPaint.color = dateTint
            textPaint.textSize = side * 0.055f * dateTextScale
            textPaint.typeface = android.graphics.Typeface.create(dateFont, if (dateTextBold) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
            val date = SimpleDateFormat(datePattern(), Locale.getDefault()).format(Date())
            canvas.drawText(date, left + dateX * side, top + dateY * side, textPaint)
        }
        if (selectedElement == Element.TIME || selectedElement == Element.DATE) {
            val x = if (selectedElement == Element.TIME) tx else left + dateX * side
            val y = if (selectedElement == Element.TIME) ty else top + dateY * side
            if (selectedElement == Element.TIME || showDate) drawSelection(canvas, x, y, side)
        }
        drawWidgets(canvas, left, top, side)
    }

    private fun datePattern() = when (dateFormat) { 1 -> "dd/MM/yyyy"; 2 -> "dd MMMM yyyy"; else -> "EEE, dd MMM" }

    private fun drawWidgets(canvas: Canvas, left: Float, top: Float, side: Float) {
        if (showBatteryWidget) {
            textPaint.typeface = android.graphics.Typeface.create(widgetTypefaces[Element.BATTERY] ?: "sans-serif-light", if (widgetWeights[Element.BATTERY] == false) android.graphics.Typeface.NORMAL else android.graphics.Typeface.BOLD)
            textPaint.textSize = side * 0.052f * (widgetSizes[Element.BATTERY] ?: 1f)
            textPaint.color = widgetTints[Element.BATTERY] ?: Color.WHITE
            val x = left + batteryX * side
            val y = top + batteryY * side
            canvas.drawText(if ((widgetStyles[Element.BATTERY] ?: 0) == 0) "BAT --%" else "🔋 --%", x, y, textPaint)
            if (selectedElement == Element.BATTERY) drawSelection(canvas, x, y, side)
        }
        if (showStepsWidget) {
            textPaint.typeface = android.graphics.Typeface.create(widgetTypefaces[Element.STEPS] ?: "sans-serif-light", if (widgetWeights[Element.STEPS] == false) android.graphics.Typeface.NORMAL else android.graphics.Typeface.BOLD)
            textPaint.textSize = side * 0.052f * (widgetSizes[Element.STEPS] ?: 1f)
            textPaint.color = widgetTints[Element.STEPS] ?: Color.WHITE
            val x = left + stepsX * side
            val y = top + stepsY * side
            canvas.drawText(if ((widgetStyles[Element.STEPS] ?: 0) == 0) "STEP --" else "👣 --", x, y, textPaint)
            if (selectedElement == Element.STEPS) drawSelection(canvas, x, y, side)
        }
        if (showHeartWidget) {
            textPaint.typeface = android.graphics.Typeface.create(widgetTypefaces[Element.HEART] ?: "sans-serif-light", if (widgetWeights[Element.HEART] == false) android.graphics.Typeface.NORMAL else android.graphics.Typeface.BOLD)
            textPaint.textSize = side * 0.052f * (widgetSizes[Element.HEART] ?: 1f)
            textPaint.color = widgetTints[Element.HEART] ?: Color.WHITE
            val x = left + heartX * side
            val y = top + heartY * side
            canvas.drawText(if ((widgetStyles[Element.HEART] ?: 0) == 0) "HR --" else "♥ --", x, y, textPaint)
            if (selectedElement == Element.HEART) drawSelection(canvas, x, y, side)
        }
    }

    private fun drawAnalog(canvas: Canvas, cx: Float, cy: Float, side: Float) {
        val radius = side * 0.34f
        accentPaint.style = Paint.Style.STROKE
        for (i in 0 until 60) {
            val angle = Math.toRadians(i * 6.0 - 90)
            val inner = radius - if (i % 5 == 0) side * 0.045f else side * 0.018f
            val x1 = cx + kotlin.math.cos(angle).toFloat() * inner
            val y1 = cy + kotlin.math.sin(angle).toFloat() * inner
            val x2 = cx + kotlin.math.cos(angle).toFloat() * radius
            val y2 = cy + kotlin.math.sin(angle).toFloat() * radius
            accentPaint.strokeWidth = if (i % 5 == 0) dp(2) else dp(1)
            canvas.drawLine(x1, y1, x2, y2, accentPaint)
        }
        accentPaint.style = Paint.Style.FILL
        val cal = java.util.Calendar.getInstance()
        val second = cal.get(java.util.Calendar.SECOND)
        val minute = cal.get(java.util.Calendar.MINUTE) + second / 60f
        val hour = cal.get(java.util.Calendar.HOUR) + minute / 60f
        drawHand(canvas, cx, cy, radius * hourHandLength, hour / 12f * 360f, hourHandColor, dp(4))
        drawHand(canvas, cx, cy, radius * minuteHandLength, minute / 60f * 360f, minuteHandColor, dp(2))
        drawHand(canvas, cx, cy, radius * secondHandLength, second / 60f * 360f, secondHandColor, dp(1))
        accentPaint.color = accent
        canvas.drawCircle(cx, cy, dp(4), accentPaint)
        if (showDate) {
            textPaint.color = dateTint
            textPaint.textSize = side * 0.05f * dateTextScale
            textPaint.typeface = android.graphics.Typeface.create(dateFont, if (dateTextBold) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
            canvas.drawText(
                SimpleDateFormat(datePattern(), Locale.getDefault()).format(Date()),
                faceBounds.left + dateX * side, faceBounds.top + dateY * side, textPaint
            )
            if (selectedElement == Element.DATE) drawSelection(
                canvas, faceBounds.left + dateX * side, faceBounds.top + dateY * side, side
            )
        }
        drawWidgets(canvas, faceBounds.left, faceBounds.top, side)
    }

    private fun drawSelection(canvas: Canvas, x: Float, y: Float, side: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            style = Paint.Style.STROKE
            strokeWidth = dp(1)
            pathEffect = android.graphics.DashPathEffect(floatArrayOf(dp(4), dp(3)), 0f)
        }
        canvas.drawRoundRect(RectF(x - side * 0.24f, y - side * 0.12f, x + side * 0.24f, y + side * 0.07f), dp(7), dp(7), paint)
    }

    private fun drawHand(canvas: Canvas, cx: Float, cy: Float, length: Float, degrees: Float, color: Int, stroke: Float) {
        val angle = Math.toRadians(degrees.toDouble() - 90)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(cx, cy, cx + kotlin.math.cos(angle).toFloat() * length,
            cy + kotlin.math.sin(angle).toFloat() * length, paint)
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt().toFloat()

    override fun onDetachedFromWindow() {
        tickHandler.removeCallbacks(tick)
        super.onDetachedFromWindow()
    }
}
