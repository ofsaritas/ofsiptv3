package com.iptv.app

import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.iptv.app.databinding.ItemMediaBinding

data class MediaItem(
    val id: String,
    val name: String,
    val imageUrl: String,
    val tab: String,
    val ext: String = "",
    val subtitle: String = ""
)

class MediaAdapter(
    private var items: List<MediaItem>,
    private val favs: MutableSet<String>,
    private val onPlay: (MediaItem) -> Unit,
    private val onFav: (MediaItem, Boolean) -> Unit
) : RecyclerView.Adapter<MediaAdapter.VH>() {

    inner class VH(val b: ItemMediaBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemMediaBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount() = items.size

    override fun onBindViewHolder(h: VH, pos: Int) {
        val item = items[pos]
        h.b.tvName.text     = item.name
        h.b.tvSubtitle.text = item.subtitle

        val isFav = favs.contains(item.id)
        h.b.btnFav.setImageResource(if (isFav) android.R.drawable.btn_star_big_on else android.R.drawable.btn_star_big_off)

        if (item.imageUrl.isNotBlank()) {
            Glide.with(h.b.ivLogo).load(item.imageUrl)
                .placeholder(android.R.drawable.ic_menu_slideshow)
                .error(android.R.drawable.ic_menu_slideshow).into(h.b.ivLogo)
        } else {
            h.b.ivLogo.setImageResource(android.R.drawable.ic_menu_slideshow)
        }

        h.b.btnFav.setOnClickListener {
            val now = !favs.contains(item.id)
            if (now) favs.add(item.id) else favs.remove(item.id)
            h.b.btnFav.setImageResource(if (now) android.R.drawable.btn_star_big_on else android.R.drawable.btn_star_big_off)
            onFav(item, now)
        }

        h.b.root.setOnClickListener { onPlay(item) }
        h.b.btnPlay.setOnClickListener { onPlay(item) }

        h.b.root.setOnKeyListener { _, keyCode, event ->
            if (event.action == KeyEvent.ACTION_DOWN &&
                (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER)) {
                onPlay(item); true
            } else false
        }
    }

    fun update(list: List<MediaItem>, newFavs: Set<String> = favs) {
        items = list; favs.clear(); favs.addAll(newFavs); notifyDataSetChanged()
    }
}
