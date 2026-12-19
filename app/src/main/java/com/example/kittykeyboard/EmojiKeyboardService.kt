package com.example.kittykeyboard

import android.content.ClipDescription
import android.content.Context
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import androidx.core.content.FileProvider
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.io.File

class EmojiKeyboardService : InputMethodService() {

    private var adapter: EmojiAdapter? = null

    private fun getSavedEmojis(): List<File> {
        val dir = File(filesDir, "custom_emojis")
        return dir.listFiles()?.sortedByDescending { it.lastModified() } ?: emptyList()
    }

    override fun onCreateInputView(): View {
        val view = layoutInflater.inflate(R.layout.keyboard_view, null)
        val recycler = view.findViewById<RecyclerView>(R.id.recycler_keyboard_emojis)
        recycler.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)

        adapter = EmojiAdapter(
            files = getSavedEmojis(),
            onClick = { file -> sendSticker(file) }
        )
        recycler.adapter = adapter

        view.findViewById<Button>(R.id.btn_switch_ime).setOnClickListener {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
        }

        return view
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        adapter?.updateFiles(getSavedEmojis())
    }

    private fun sendSticker(file: File) {
        val ic = currentInputConnection ?: return
        val editorInfo = currentInputEditorInfo ?: return

        val isGif = file.extension.equals("gif", ignoreCase = true)
        val targetMimeType = if (isGif) "image/gif" else "image/png"

        val mimeTypes = EditorInfoCompat.getContentMimeTypes(editorInfo)
        val isSupported = mimeTypes.any { ClipDescription.compareMimeTypes(it, targetMimeType) }
        if (!isSupported) return

        val contentUri = FileProvider.getUriForFile(
            this,
            "${packageName}.fileprovider",
            file
        )

        val contentInfo = InputContentInfoCompat(
            contentUri,
            ClipDescription("Custom Emoji", arrayOf(targetMimeType)),
            null
        )

        var flags = 0
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
            flags = flags or InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION
        }

        InputConnectionCompat.commitContent(ic, editorInfo, contentInfo, flags, null)
    }
}
