package com.example.qrmenuwaiter

import android.content.res.ColorStateList
import android.graphics.Typeface
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.style.StyleSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.qrmenuwaiter.data.Order
import com.example.qrmenuwaiter.data.OrderItem
import com.example.qrmenuwaiter.databinding.ItemOrderBinding
import java.util.Locale

class OrderAdapter(
    private val onAdvance: (Order) -> Unit,  // bouton principal (accepter, préparer…)
    private val onRefuse: (Order) -> Unit    // bouton "Refuser"
) : ListAdapter<Order, OrderAdapter.ViewHolder>(Diff) {

    // Un ViewHolder = une carte déjà construite, qu'on réutilise.
    class ViewHolder(val b: ItemOrderBinding) : RecyclerView.ViewHolder(b.root)

    // DiffUtil : seule la carte modifiée est redessinée (pas de clignotement à chaque actualisation).
    private object Diff : DiffUtil.ItemCallback<Order>() {
        override fun areItemsTheSame(old: Order, new: Order) = old.id == new.id
        override fun areContentsTheSame(old: Order, new: Order) = old == new
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val holder = ViewHolder(ItemOrderBinding.inflate(LayoutInflater.from(parent.context), parent, false))
        holder.b.btnAction.setOnClickListener {
            holder.bindingAdapterPosition.takeIf { it != RecyclerView.NO_POSITION }?.let { onAdvance(getItem(it)) }
        }
        holder.b.btnRefuse.setOnClickListener {
            holder.bindingAdapterPosition.takeIf { it != RecyclerView.NO_POSITION }?.let { onRefuse(getItem(it)) }
        }
        return holder
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val order = getItem(position)
        val b = holder.b
        val ctx = b.root.context
        val statusColor = ContextCompat.getColor(ctx, order.status.colorRes)

        b.tvTable.text = order.table
        b.tvTableLabel.text = ctx.getString(R.string.table_label, order.table)
        b.tvTime.text = ctx.getString(R.string.order_meta, order.id, order.time)
        b.tvItems.text = buildItems(order.items)
        b.tvTotal.text = ctx.getString(R.string.total_format, String.format(Locale.FRANCE, "%.3f", order.total))

        // Badge de statut : fond doux et texte contrasté selon le statut.
        b.tvStatus.text = order.status.label
        b.tvStatus.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(ctx, order.status.bgColorRes))
        b.tvStatus.setTextColor(ContextCompat.getColor(ctx, order.status.textColorRes))

        // Liseré coloré à gauche de la carte.
        b.statusStrip.setBackgroundColor(statusColor)

        // Les commandes terminées ou annulées sont légèrement atténuées.
        b.root.alpha = if (order.status.isActive) 1f else 0.7f

        // Note : visible seulement si elle existe.
        if (order.note.isNullOrBlank()) {
            b.tvNote.visibility = View.GONE
        } else {
            b.tvNote.visibility = View.VISIBLE
            b.tvNote.text = ctx.getString(R.string.note_format, order.note)
        }

        // Bouton principal : caché quand il n'y a plus d'action possible.
        val action = order.status.actionLabel
        if (order.status.next() == null || action == null) {
            b.btnAction.visibility = View.GONE
        } else {
            b.btnAction.visibility = View.VISIBLE
            b.btnAction.text = action
        }

        // "Refuser" : seulement pour une commande nouvelle.
        b.btnRefuse.visibility = if (order.status.canRefuse) View.VISIBLE else View.GONE
    }

    // "2×  Cappuccino" avec la quantité en gras, un article par ligne.
    private fun buildItems(items: List<OrderItem>): CharSequence {
        val sb = SpannableStringBuilder()
        items.forEachIndexed { index, item ->
            if (index > 0) sb.append('\n')
            val start = sb.length
            sb.append("${item.quantity}×")
            sb.setSpan(StyleSpan(Typeface.BOLD), start, sb.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.append("  ").append(item.name)
        }
        return sb
    }
}
