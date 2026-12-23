package com.acsoundboard.quest

import android.app.Activity
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.AudioManager
import android.media.ToneGenerator
import android.media.AudioTrack
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioTrack.MODE_STATIC
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import java.io.File
import java.io.FileOutputStream
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.sin

class MainActivity : Activity() {
    private var player: MediaPlayer? = null
    private var currentTrack: AudioTrack? = null
    private var volume = 1.0f
    private var micMode = false
    private lateinit var micButton: Button
    private val imported = mutableListOf<Pair<String, Uri>>()
    private lateinit var status: TextView
    private lateinit var soundList: LinearLayout

    private fun bg(color: Int, radius: Float = 16f): GradientDrawable =
        GradientDrawable().apply { setColor(color); cornerRadius = radius }

    private fun label(text: String, size: Float, color: Int = Color.WHITE): TextView =
        TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(color)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(8, 10, 22)
        window.navigationBarColor = Color.rgb(8, 10, 22)

        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 22, 28, 22)
            setBackgroundColor(Color.rgb(8, 10, 22))
        }
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        header.addView(label("AC // SOUNDBOARD", 27f, Color.rgb(92, 225, 255)),
            LinearLayout.LayoutParams(0, -2, 1f))
        val import = makeButton("+ IMPORT AUDIO", Color.rgb(31, 56, 91))
        import.setOnClickListener { pickAudio() }
        header.addView(import)
        outer.addView(header)

        status = label("READY  •  Audio output follows the Quest's selected audio device", 14f, Color.rgb(180, 194, 218))
        status.setPadding(0, 16, 0, 16)
        outer.addView(status)

        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val stop = makeButton("■  STOP ALL", Color.rgb(112, 35, 64))
        stop.setOnClickListener { stopAudio(); status.text = "STOPPED" }
        controls.addView(stop)

        micButton = makeButton("MIC MODE: OFF", Color.rgb(31, 56, 91))
        micButton.setOnClickListener {
            micMode = !micMode
            micButton.text = if (micMode) "MIC MODE: ON" else "MIC MODE: OFF"
            micButton.setBackgroundColor(
                if (micMode) Color.rgb(20, 115, 90) else Color.rgb(31, 56, 91)
            )
            applyMicRoute()
            status.text = if (micMode) {
                "MIC MODE ON • Attempting headset speaker output"
            } else {
                "MIC MODE OFF • Default audio output"
            }
        }
        controls.addView(micButton)

        val volLabel = label("  VOLUME", 14f, Color.rgb(92, 225, 255))
        controls.addView(volLabel)
        val slider = SeekBar(this).apply { max = 200; progress = 100 }
        slider.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) { volume = (p / 100f).coerceIn(0f, 2f)
                volLabel.text = "  VOLUME ${p}%" }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
        controls.addView(slider, LinearLayout.LayoutParams(0, 48, 1f))
        outer.addView(controls)

        val scroll = ScrollView(this)
        soundList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, 18, 0, 0) }
        scroll.addView(soundList)
        outer.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        addToneButton("AIR HORN", 880.0, 500)
        addToneButton("BEEP", 1200.0, 180)
        addToneButton("LOW ALERT", 220.0, 700)
        addToneButton("DOUBLE BEEP", 740.0, 140, true)
        setContentView(outer)
    }

    private fun applyMicRoute() {
        val speaker = getSystemService(AudioManager::class.java)
            .getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            .firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }

        player?.setPreferredDevice(if (micMode) speaker else null)
        currentTrack?.setPreferredDevice(if (micMode) speaker else null)
    }

    private fun makeButton(text: String, color: Int): Button =
        Button(this).apply {
            this.text = text
            textSize = 14f
            setTextColor(Color.WHITE)
            isAllCaps = false
            background = bg(color, 14f)
            setPadding(20, 10, 20, 10)
        }

    private fun addToneButton(name: String, frequency: Double, duration: Int, double: Boolean = false) {
        val b = makeButton("▶  $name", Color.rgb(22, 34, 60))
        b.textSize = 19f
        b.gravity = Gravity.CENTER
        b.setOnClickListener {
            stopAudio()
            playTone(frequency, duration, double)
            status.text = "PLAYING  •  $name"
        }
        soundList.addView(b, LinearLayout.LayoutParams(-1, 82).apply { bottomMargin = 12 })
    }

    private fun pickAudio() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "audio/*"
        }
        startActivityForResult(intent, 44)
    }

    @Deprecated("Deprecated in Android API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 44 && resultCode == Activity.RESULT_OK) {
            val uri = data?.data ?: return
            val name = uri.lastPathSegment?.substringAfterLast('/') ?: "Imported sound"
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            imported.add(name to uri)
            val b = makeButton("▶  $name", Color.rgb(35, 48, 75))
            b.textSize = 17f
            b.setOnClickListener { playUri(uri, name) }
            soundList.addView(b, LinearLayout.LayoutParams(-1, 82).apply { bottomMargin = 12 })
            status.text = "ADDED  •  $name"
        }
    }

    private fun playUri(uri: Uri, name: String) {
        stopAudio()
        try {
            player = MediaPlayer().apply {
                setAudioAttributes(AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                setDataSource(this@MainActivity, uri)
                if (micMode) applyMicRoute()
                setVolume(volume.coerceAtMost(1f), volume.coerceAtMost(1f))
                setOnCompletionListener { it.release(); player = null; status.text = "READY" }
                prepare()
                start()
            }
            status.text = "PLAYING  •  $name"
        } catch (e: Exception) {
            status.text = "COULD NOT PLAY FILE: ${e.message}"
        }
    }

    private fun playTone(freq: Double, duration: Int, double: Boolean) {
        thread {
            try {
                val sampleRate = 44100
                val segment = duration * sampleRate / 1000
                val total = if (double) segment * 2 + sampleRate / 8 else segment
                val samples = ShortArray(total)
                for (i in 0 until total) {
                    val inGap = double && i in segment until (segment + sampleRate / 8)
                    val t = if (double && i >= segment + sampleRate / 8) i - segment - sampleRate / 8 else i
                    samples[i] = if (inGap) 0 else (sin(2.0 * PI * freq * t / sampleRate) * 16000 * volume.coerceAtMost(2f)).toInt().toShort()
                }
                val track = AudioTrack.Builder()
                    .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                    .setAudioFormat(AudioFormat.Builder().setSampleRate(sampleRate).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(MODE_STATIC).build()
                currentTrack = track
                if (micMode) applyMicRoute()
                track.write(samples, 0, samples.size)
                track.play()
                Thread.sleep(if (double) duration * 2L + 150 else duration.toLong() + 100)
                track.release()
                if (currentTrack === track) currentTrack = null
                runOnUiThread { status.text = "READY" }
            } catch (_: Exception) { runOnUiThread { status.text = "AUDIO PLAYBACK ERROR" } }
        }
    }

    private fun stopAudio() {
        try { player?.stop() } catch (_: Exception) {}
        player?.release()
        player = null
        try { currentTrack?.pause(); currentTrack?.flush(); currentTrack?.release() } catch (_: Exception) {}
        currentTrack = null
    }

    override fun onDestroy() {
        stopAudio()
        super.onDestroy()
    }
}
