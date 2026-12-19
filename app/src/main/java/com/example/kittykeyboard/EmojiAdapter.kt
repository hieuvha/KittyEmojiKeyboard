package com.example.kittykeyboard

import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import java.io.File

class EmojiAdapter(
    private var files: List<File>,
    private val onClick: (File) -> Unit,
    private val onLongClick: ((File) -> Unit)? = null
) : RecyclerView.Adapter<EmojiAdapter.ViewHolder>() {

    class ViewHolder(val imageView: ImageView) : RecyclerView.ViewHolder(imageView)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_emoji, parent, false) as ImageView
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val file = files[position]

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                val source = ImageDecoder.createSource(file)
                val drawable = ImageDecoder.decodeDrawable(source)
                holder.imageView.setImageDrawable(drawable)
                if (drawable is AnimatedImageDrawable) {
                    drawable.start()
                }
            } catch (e: Exception) {
                holder.imageView.setImageBitmap(BitmapFactory.decodeFile(file.absolutePath))
            }
        } else {
            holder.imageView.setImageBitmap(BitmapFactory.decodeFile(file.absolutePath))
        }

        holder.imageView.setOnClickListener { onClick(file) }
        holder.imageView.setOnLongClickListener {
            onLongClick?.invoke(file)
            onLongClick != null
        }
    }

    override fun getItemCount(): Int = files.size

    fun updateFiles(newFiles: List<File>) {
        files = newFiles
        notifyDataSetChanged()
    }
}
