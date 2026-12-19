package com.example.kittykeyboard

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.io.File
import java.io.FileOutputStream

class MainActivity : AppCompatActivity() {

    private lateinit var adapter: EmojiAdapter
    private val emojiDir: File
        get() = File(filesDir, "custom_emojis").apply { mkdirs() }

    private val pickMedia = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            saveMediaAsSticker(uri)
            refreshList()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val recyclerView = findViewById<RecyclerView>(R.id.recycler_manage_emojis)
        recyclerView.layoutManager = GridLayoutManager(this, 3)

        adapter = EmojiAdapter(
            files = loadEmojiFiles(),
            onClick = { Toast.makeText(this, "Ready in keyboard!", Toast.LENGTH_SHORT).show() },
            onLongClick = { file ->
                file.delete()
                refreshList()
                Toast.makeText(this, "Emoji removed", Toast.LENGTH_SHORT).show()
            }
        )
        recyclerView.adapter = adapter

        findViewById<Button>(R.id.btn_upload_emoji).setOnClickListener {
            pickMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }

        findViewById<Button>(R.id.btn_enable_ime).setOnClickListener {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }

        findViewById<Button>(R.id.btn_select_ime).setOnClickListener {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        }
    }

    private fun saveMediaAsSticker(uri: Uri) {
        val mimeType = contentResolver.getType(uri) ?: ""
        val isGif = mimeType.equals("image/gif", ignoreCase = true) ||
            uri.toString().endsWith(".gif", ignoreCase = true)

        if (isGif) {
            // Copy raw GIF bytes directly so animation frames are preserved
            val outFile = File(emojiDir, "emoji_${System.currentTimeMillis()}.gif")
            contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { out ->
                    input.copyTo(out)
                }
            }
        } else {
            // Resize static images to max 512px PNG
            contentResolver.openInputStream(uri)?.use { input ->
                val original = BitmapFactory.decodeStream(input) ?: return
                val maxDim = 512
                val scale = minOf(maxDim.toFloat() / original.width, maxDim.toFloat() / original.height, 1f)
                val scaled = Bitmap.createScaledBitmap(
                    original,
                    (original.width * scale).toInt(),
                    (original.height * scale).toInt(),
                    true
                )
                val outFile = File(emojiDir, "emoji_${System.currentTimeMillis()}.png")
                FileOutputStream(outFile).use { out ->
                    scaled.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
            }
        }
    }

    private fun loadEmojiFiles(): List<File> =
        emojiDir.listFiles()?.sortedByDescending { it.lastModified() } ?: emptyList()

    private fun refreshList() {
        adapter.updateFiles(loadEmojiFiles())
    }
}
