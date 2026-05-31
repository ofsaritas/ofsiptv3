package com.iptv.app

import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.iptv.app.databinding.ItemCategoryBinding

class CategoryAdapter(
    private val items: List<Category>,
    private val onSelect: (Category?) -> Unit
) : RecyclerView.Adapter<CategoryAdapter.VH>() {

    private var selectedPos = 0

    inner class VH(val b: ItemCategoryBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemCategoryBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount() = items.size

    override fun onBindViewHolder(h: VH, pos: Int) {
        val cat = items[pos]
        h.b.tvCategoryName.text = cat.categoryName
        h.b.tvCount.text = cat.channelCount.toString()

        val active = pos == selectedPos
        h.b.root.isActivated = active
        h.b.tvCategoryName.setTypeface(null, if (active) Typeface.BOLD else Typeface.NORMAL)
        h.b.tvCategoryName.setTextColor(
            h.b.root.context.getColor(if (active) R.color.accent else R.color.text_secondary)
        )
        h.b.tvCount.setTextColor(
            h.b.root.context.getColor(if (active) R.color.accent else R.color.text_secondary)
        )

        h.b.root.setOnClickListener {
            val prev = selectedPos
            selectedPos = h.adapterPosition
            notifyItemChanged(prev)
            notifyItemChanged(selectedPos)
            onSelect(if (pos == 0) null else cat)
        }

        // D-pad OK tuşu için
        h.b.root.setOnKeyListener { _, keyCode, event ->
            if (event.action == android.view.KeyEvent.ACTION_DOWN &&
                keyCode == android.view.KeyEvent.KEYCODE_DPAD_CENTER ||
                keyCode == android.view.KeyEvent.KEYCODE_ENTER) {
                h.b.root.performClick()
                true
            } else false
        }
    }
}
