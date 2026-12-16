package com.motionframe.app

import android.app.Activity
import android.content.ContentValues
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.Gravity
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.media3.common.MediaItem
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import java.io.File

class MainActivity : ComponentActivity() {
    private val photos = mutableListOf<Uri>()
    private lateinit var status: TextView
    private lateinit var exportButton: Button
    private var secondsPerPhoto = 3L

    private val picker = registerForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        photos.clear()
        photos.addAll(uris)
        status.text = if (photos.isEmpty()) "Nenhuma foto selecionada" else "${photos.size} foto(s) selecionada(s)"
        exportButton.isEnabled = photos.isNotEmpty()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(28, 36, 28, 24)
            setBackgroundColor(0xFF090B10.toInt())
        }
        val title = TextView(this).apply {
            text = "MOTIONFRAME"
            textSize = 26f
            setTextColor(0xFFF3F6FB.toInt())
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(this).apply {
            text = "Editor de fotos · Android nativo"
            textSize = 14f
            setTextColor(0xFF9AA8BB.toInt())
            gravity = Gravity.CENTER
        }
        val choose = Button(this).apply {
            text = "Adicionar fotos"
            setOnClickListener { picker.launch("image/*") }
        }
        val durationLabel = TextView(this).apply {
            text = "Duração de cada foto: 3 segundos"
            setTextColor(0xFFF3F6FB.toInt())
            textSize = 15f
        }
        val duration = SeekBar(this).apply {
            max = 7
            progress = 2
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, value: Int, fromUser: Boolean) {
                    secondsPerPhoto = (value + 1).toLong()
                    durationLabel.text = "Duração de cada foto: $secondsPerPhoto segundos"
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        status = TextView(this).apply {
            text = "Selecione fotos para criar um vídeo vertical."
            setTextColor(0xFFB8C2D3.toInt())
            textSize = 14f
            gravity = Gravity.CENTER
        }
        exportButton = Button(this).apply {
            text = "Exportar MP4"
            isEnabled = false
            setOnClickListener { exportSlideshow() }
        }
        val note = TextView(this).apply {
            text = "Versão alfa: exportação nativa de sequência de fotos. A animação panorâmica cinematográfica ainda não está incluída nesta compilação."
            setTextColor(0xFFFFD18A.toInt())
            textSize = 12f
            gravity = Gravity.CENTER
        }
        listOf(title, subtitle, choose, durationLabel, duration, status, exportButton, note).forEach {
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.topMargin = 18
            root.addView(it, lp)
        }
        setContentView(root)
    }

    private fun exportSlideshow() {
        if (photos.isEmpty()) return
        exportButton.isEnabled = false
        status.text = "Preparando vídeo…"
        Thread {
            try {
                val edited = photos.map { uri ->
                    val mediaItem = MediaItem.Builder()
                        .setUri(uri)
                        .setImageDurationMs(secondsPerPhoto * 1000)
                        .build()
                    EditedMediaItem.Builder(mediaItem).build()
                }
                val sequence = EditedMediaItemSequence.Builder(edited).build()
                val composition = Composition.Builder(sequence).build()
                val output = File(cacheDir, "motionframe-${System.currentTimeMillis()}.mp4")
                val transformer = Transformer.Builder(this)
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                            runOnUiThread {
                                try {
                                    val values = ContentValues().apply {
                                        put(MediaStore.Video.Media.DISPLAY_NAME, "MotionFrame-${System.currentTimeMillis()}.mp4")
                                        put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                                        put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/MotionFrame")
                                    }
                                    val dest = contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                                        ?: throw IllegalStateException("Não foi possível criar o arquivo na galeria")
                                    contentResolver.openOutputStream(dest)?.use { stream -> output.inputStream().use { it.copyTo(stream) } }
                                    output.delete()
                                    status.text = "Vídeo salvo em Filmes/MotionFrame."
                                    exportButton.isEnabled = true
                                } catch (e: Exception) {
                                    status.text = "Falha ao salvar: ${e.message}"
                                    exportButton.isEnabled = true
                                }
                            }
                        }
                        override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                            runOnUiThread {
                                status.text = "Falha na codificação: ${exportException.message}"
                                exportButton.isEnabled = true
                            }
                        }
                    }).build()
                runOnUiThread { status.text = "Codificando com o mecanismo nativo do Android…" }
                transformer.start(composition, output.absolutePath)
            } catch (e: Exception) {
                runOnUiThread {
                    status.text = "Erro: ${e.message}"
                    exportButton.isEnabled = true
                }
            }
        }.start()
    }
}
