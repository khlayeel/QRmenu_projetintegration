package com.example.qrmenuwaiter.admin

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.qrmenuwaiter.R
import com.example.qrmenuwaiter.data.Category
import com.example.qrmenuwaiter.data.Product
import com.example.qrmenuwaiter.data.TableItem
import com.example.qrmenuwaiter.data.Waiter
import com.example.qrmenuwaiter.databinding.ItemCategoryBinding
import com.example.qrmenuwaiter.databinding.ItemProductBinding
import com.example.qrmenuwaiter.databinding.ItemTableBinding
import com.example.qrmenuwaiter.databinding.ItemWaiterBinding
import com.example.qrmenuwaiter.loadImage
import com.example.qrmenuwaiter.loadImage

// Les 4 adaptateurs de liste : ils affichent les cartes et préviennent l'écran des clics (jamais d'appel à l'API ici).

private fun <T : Any> diff(same: (T, T) -> Boolean) = object : DiffUtil.ItemCallback<T>() {
    override fun areItemsTheSame(old: T, new: T) = same(old, new)
    override fun areContentsTheSame(old: T, new: T) = old == new
}

// ---------------------------------------------------------------- Catégories
data class CategoryRow(val category: Category, val percent: Int)

class CategoryAdapter(
    private val onEdit: (Category) -> Unit,
    private val onDelete: (Category) -> Unit
) : ListAdapter<CategoryRow, CategoryAdapter.VH>(diff<CategoryRow> { a, b -> a.category.id == b.category.id }) {

    class VH(val b: ItemCategoryBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemCategoryBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val row = getItem(position)
        val c = row.category
        val b = holder.b
        b.tvName.text = c.cleanLabel
        b.tvSubtitle.text = c.subtitle
        b.tvSubtitle.isVisible = c.subtitle.isNotBlank()
        b.tvCount.text = b.root.resources.getQuantityString(R.plurals.products_count, c.productCount, c.productCount)
        b.root.setOnClickListener { onEdit(c) }
        b.btnMenu.setOnClickListener { showItemMenu(it, { onEdit(c) }, { onDelete(c) }) }
    }
}

// ---------------------------------------------------------------- Produits
data class ProductRow(val product: Product, val categoryName: String)

class ProductAdapter(
    private val onEdit: (Product) -> Unit,
    private val onDelete: (Product) -> Unit,
    private val onToggle: (Product, Boolean) -> Unit
) : ListAdapter<ProductRow, ProductAdapter.VH>(diff<ProductRow> { a, b -> a.product.id == b.product.id }) {

    class VH(val b: ItemProductBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemProductBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val row = getItem(position)
        val p = row.product
        val b = holder.b
        val ctx = b.root.context
        b.tvName.text = p.label
        b.tvName.alpha = if (p.available) 1f else 0.55f
        b.tvCategory.text = row.categoryName
        b.tvDescription.text = p.description
        b.tvDescription.isVisible = p.description.isNotBlank()
        b.tvPrice.text = ctx.getString(R.string.total_format, formatPrice(p.price))
        b.tvUnavailable.isVisible = !p.available
        b.ivProduct.loadImage(p.image)

        // On détache l'écouteur avant de régler l'interrupteur : sinon le réglage lui-même déclencherait un appel à l'API.
        b.swAvailable.setOnCheckedChangeListener(null)
        b.swAvailable.isChecked = p.available
        b.swAvailable.setOnCheckedChangeListener { _, checked -> onToggle(p, checked) }

        b.root.setOnClickListener { onEdit(p) }
        b.btnMenu.setOnClickListener { showItemMenu(it, { onEdit(p) }, { onDelete(p) }) }
    }
}

// ---------------------------------------------------------------- Serveurs
class WaiterAdapter(
    private val onEdit: (Waiter) -> Unit,
    private val onDelete: (Waiter) -> Unit
) : ListAdapter<Waiter, WaiterAdapter.VH>(diff<Waiter> { a, b -> a.id == b.id }) {

    class VH(val b: ItemWaiterBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemWaiterBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val w = getItem(position)
        val b = holder.b
        val ctx = b.root.context
        b.tvAvatar.text = w.displayName.take(1)
        b.tvName.text = w.displayName
        b.tvEmail.text = w.email
        b.tvTables.text = ctx.resources.getQuantityString(R.plurals.tables_count, w.tableCount, w.tableCount)

        b.tvStatus.setText(if (w.isActive) R.string.waiter_active else R.string.waiter_inactive)
        b.tvStatus.setTextColor(ContextCompat.getColor(ctx, if (w.isActive) R.color.pine else R.color.status_cancelled))
        b.tvStatus.backgroundTintList =
            ColorStateList.valueOf(ContextCompat.getColor(ctx, if (w.isActive) R.color.pine_soft else R.color.error_bg))

        b.root.setOnClickListener { onEdit(w) }
        b.btnMenu.setOnClickListener { showItemMenu(it, { onEdit(w) }, { onDelete(w) }) }
    }
}

// ---------------------------------------------------------------- Tables
class TableAdapter(
    private val onEdit: (TableItem) -> Unit,
    private val onDelete: (TableItem) -> Unit,
    private val onQr: (TableItem) -> Unit
) : ListAdapter<TableItem, TableAdapter.VH>(diff<TableItem> { a, b -> a.id == b.id }) {

    class VH(val b: ItemTableBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemTableBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val t = getItem(position)
        val b = holder.b
        val ctx = b.root.context
        b.tvNumber.text = t.number
        b.tvLabel.text = ctx.getString(R.string.table_label, t.number)

        val waiter = t.waiterEmail
        if (waiter != null) {
            b.tvWaiter.text = ctx.getString(R.string.table_waiter_format, waiter.substringBefore('@').replaceFirstChar { it.uppercase() })
            b.tvWaiter.setTextColor(ContextCompat.getColor(ctx, R.color.muted))
        } else {
            b.tvWaiter.setText(R.string.table_no_waiter)
            b.tvWaiter.setTextColor(ContextCompat.getColor(ctx, R.color.status_new))
        }

        b.btnQr.setOnClickListener { onQr(t) }
        b.root.setOnClickListener { onEdit(t) }
        b.btnMenu.setOnClickListener { v: View -> showItemMenu(v, { onEdit(t) }, { onDelete(t) }) }
    }
}
