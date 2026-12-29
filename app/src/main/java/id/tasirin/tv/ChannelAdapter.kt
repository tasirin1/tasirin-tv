package id.tasirin.tv

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide

class ChannelAdapter(
    private val onClick: (Channel) -> Unit,
    private val onLongClick: (Channel) -> Unit,
) : RecyclerView.Adapter<ChannelAdapter.Holder>() {

    private var items: List<Channel> = emptyList()
    private var favorites: Set<String> = emptySet()
    private var selectedKey: String? = null

    fun submit(
        channels: List<Channel>,
        favoriteKeys: Set<String>,
        selected: String? = null,
    ) {
        items = channels
        favorites = favoriteKeys
        selectedKey = selected
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_channel, parent, false)
        return Holder(view)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val channel = items[position]
        holder.name.text = channel.name
        holder.itemView.isSelected = channel.key == selectedKey
        holder.star.visibility =
            if (channel.key in favorites) View.VISIBLE else View.GONE
        if (channel.logoUrl.isNotEmpty()) {
            Glide.with(holder.logo)
                .load(channel.logoUrl)
                .placeholder(R.drawable.bg_logo)
                .error(R.drawable.bg_logo)
                .into(holder.logo)
        } else {
            Glide.with(holder.logo).clear(holder.logo)
            holder.logo.setImageDrawable(null)
        }
        holder.itemView.setOnClickListener { onClick(channel) }
        holder.itemView.setOnLongClickListener {
            onLongClick(channel)
            true
        }
    }

    override fun getItemCount(): Int = items.size

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val logo: ImageView = view.findViewById(R.id.logo)
        val name: TextView = view.findViewById(R.id.name)
        val star: TextView = view.findViewById(R.id.favStar)
    }
}
