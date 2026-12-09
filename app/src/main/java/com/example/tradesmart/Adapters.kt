package com.example.tradesmart

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.tradesmart.databinding.ItemRowBinding

/** One adapter used by every RecyclerView in the app */
class RowAdapter(
    private val onClick: ((Row) -> Unit)? = null,
    private val onLongClick: ((Row) -> Unit)? = null
) : RecyclerView.Adapter<RowAdapter.VH>() {

    private var items: List<Row> = emptyList()

    fun submit(newItems: List<Row>) {
        items = newItems
        notifyDataSetChanged()
    }

    class VH(val b: ItemRowBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemRowBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val row = items[position]
        holder.b.tvTitle.text = row.title
        holder.b.tvSubtitle.text = row.subtitle
        holder.b.root.setOnClickListener { onClick?.invoke(row) }
        holder.b.root.setOnLongClickListener { onLongClick?.invoke(row); true }
    }

    override fun getItemCount() = items.size
}

/** SharedPreferences wrapper */
object Prefs {
    private fun sp(c: Context) = c.getSharedPreferences("stockapp_prefs", Context.MODE_PRIVATE)

    fun saveUsername(c: Context, name: String) = sp(c).edit().putString("username", name).apply()
    fun username(c: Context): String = sp(c).getString("username", "") ?: ""

    fun setDarkMode(c: Context, on: Boolean) = sp(c).edit().putBoolean("dark", on).apply()
    fun darkMode(c: Context): Boolean = sp(c).getBoolean("dark", false)
}
