package com.example.qrmenuwaiter.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import android.widget.ArrayAdapter
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.qrmenuwaiter.R
import com.example.qrmenuwaiter.auth.Validators
import com.example.qrmenuwaiter.data.Product
import com.example.qrmenuwaiter.data.withLang
import com.example.qrmenuwaiter.databinding.ChipFilterBinding
import com.example.qrmenuwaiter.databinding.DialogProductBinding
import com.example.qrmenuwaiter.databinding.FragmentListBinding
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.chip.Chip
import kotlinx.coroutines.launch

// Écran « Produits » : liste, recherche, filtres (catégorie / indisponibles), prix moyen, interrupteur de disponibilité.
class ProductsFragment : AdminFragment() {

    private var _b: FragmentListBinding? = null
    private val b get() = _b!!
    private val vm: ProductsViewModel by activityViewModels { factory() }
    private lateinit var adapter: ProductAdapter
    private var chipsSignature = ""
    private var activeImageEditText: android.widget.EditText? = null

    private val pickImageLauncher = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            try {
                requireContext().contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {}
            activeImageEditText?.setText(uri.toString())
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _b = FragmentListBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        b.tvTitle.setText(R.string.nav_products)
        b.tilSearch.hint = getString(R.string.search_products)
        b.fab.setText(R.string.fab_new_product)

        adapter = ProductAdapter(
            onEdit = { openForm(it) },
            onDelete = { confirmDelete(it) },
            onToggle = { product, checked -> vm.toggleAvailable(product, checked) }
        )
        b.rv.layoutManager = LinearLayoutManager(requireContext())
        b.rv.adapter = adapter

        vm.setQuery("")
        vm.setCategory(null)
        vm.setOnlyUnavailable(false)
        b.etSearch.doAfterTextChanged { vm.setQuery(it?.toString().orEmpty()) }
        b.swipe.setColorSchemeResources(R.color.pine)
        b.swipe.setOnRefreshListener { vm.refresh() }
        b.fab.setOnClickListener { openForm(null) }
        b.btnEmptyAction.setOnClickListener { openForm(null) }

        observeEvents(vm, b.root)
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { vm.state.collect { render(it) } }
                launch { vm.status.collect { renderList(b, it, vm.state.value.items.size, vm.state.value.total, R.string.empty_products, R.string.action_add_product) } }
            }
        }
    }

    private fun render(s: ProductsUiState) {
        val avg = s.averagePrice
        b.tvSubtitle.text = if (avg == null) plural(R.plurals.products_count, s.total)
        else getString(R.string.products_subtitle, plural(R.plurals.products_count, s.total), formatPrice(Math.round(avg * 100) / 100.0))

        buildChips(s)
        adapter.submitList(s.items.map { ProductRow(it, s.categoryNames[it.categoryId].orEmpty()) })
        renderList(b, vm.status.value, s.items.size, s.total, R.string.empty_products, R.string.action_add_product)
    }

    // Puces : « Toutes », une par catégorie, « Indisponibles ». Reconstruites seulement si leur contenu change.
    private fun buildChips(s: ProductsUiState) {
        b.chipScroll.isVisible = s.total > 0
        val signature = s.categories.joinToString("|") { "${it.id}:${it.label}" } + "#${s.unavailable}"
        if (signature != chipsSignature) {
            chipsSignature = signature
            b.chipGroup.setOnCheckedStateChangeListener(null)
            b.chipGroup.removeAllViews()
            addChip(getString(R.string.filter_all_f), ALL)
            s.categories.forEach { addChip(it.label, it.id) }
            if (s.unavailable > 0) addChip(getString(R.string.filter_unavailable_format, s.unavailable), UNAVAILABLE)
            b.chipGroup.setOnCheckedStateChangeListener { group, checkedIds ->
                val tag = group.findViewById<Chip>(checkedIds.firstOrNull() ?: View.NO_ID)?.tag as? Int ?: ALL
                vm.setOnlyUnavailable(tag == UNAVAILABLE)
                vm.setCategory(if (tag >= 0) tag else null)
            }
        }
        // La puce cochée reflète l'état du ViewModel (au retour sur l'écran, par exemple).
        val wanted = when {
            s.onlyUnavailable -> UNAVAILABLE
            s.selectedCategory != null -> s.selectedCategory
            else -> ALL
        }
        for (i in 0 until b.chipGroup.childCount) {
            val chip = b.chipGroup.getChildAt(i) as Chip
            if (chip.tag == wanted && !chip.isChecked) chip.isChecked = true
        }
    }

    private fun addChip(text: String, tag: Int) {
        val chip = ChipFilterBinding.inflate(layoutInflater, b.chipGroup, false).root
        chip.text = text
        chip.tag = tag
        chip.id = View.generateViewId()
        b.chipGroup.addView(chip)
    }

    private fun openForm(existing: Product?) {
        val categories = vm.state.value.categories
        if (categories.isEmpty()) {
            Snackbar.make(b.root, R.string.need_category_first, Snackbar.LENGTH_LONG).show()
            return
        }
        val d = DialogProductBinding.inflate(layoutInflater)

        var selected = categories.firstOrNull { it.id == (existing?.categoryId ?: vm.state.value.selectedCategory) }
            ?: categories.first()
        d.acCategory.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, categories.map { it.cleanLabel }))
        d.acCategory.setText(selected.cleanLabel, false)
        d.acCategory.setOnItemClickListener { _, _, position, _ -> selected = categories[position] }

        d.btnPickImage.setOnClickListener {
            activeImageEditText = d.etImage
            pickImageLauncher.launch("image/*")
        }

        if (existing != null) {
            d.etName.setText(existing.names["fr"] ?: existing.label)
            d.etNameAr.setText(existing.names["ar"].orEmpty())
            d.etNameEn.setText(existing.names["en"].orEmpty())
            d.etPrice.setText(formatPrice(existing.price).replace(',', '.'))
            d.etImage.setText(existing.image.orEmpty())
            d.etDescription.setText(existing.descriptions["fr"] ?: existing.description)
            d.etDescriptionAr.setText(existing.descriptions["ar"].orEmpty())
            d.etDescriptionEn.setText(existing.descriptions["en"].orEmpty())
            d.swAvailable.isChecked = existing.available
        }
        val title = getString(if (existing == null) R.string.title_new_product else R.string.title_edit_product)
        form = FormDialog(requireContext(), title, d.root, d.tvFormError, getString(R.string.save)) {
            val nameFr = d.etName.text?.toString().orEmpty().trim()
            val nameAr = d.etNameAr.text?.toString().orEmpty().trim()
            val nameEn = d.etNameEn.text?.toString().orEmpty().trim()
            val priceText = d.etPrice.text?.toString().orEmpty()
            val imageUrl = d.etImage.text?.toString().orEmpty().trim().ifBlank { null }
            val descFr = d.etDescription.text?.toString().orEmpty().trim()
            val descAr = d.etDescriptionAr.text?.toString().orEmpty().trim()
            val descEn = d.etDescriptionEn.text?.toString().orEmpty().trim()

            val nameError = Validators.required(nameFr)
            val priceError = Validators.price(priceText)
            d.tilName.error = nameError?.let { getString(it) }
            d.tilPrice.error = priceError?.let { getString(it) }
            val price = Validators.parsePrice(priceText)
            if (nameError == null && priceError == null && price != null) {
                val names = (existing?.names ?: emptyMap())
                    .withLang("fr", nameFr)
                    .withLang("ar", nameAr)
                    .withLang("en", nameEn)
                val descriptions = (existing?.descriptions ?: emptyMap())
                    .withLang("fr", descFr)
                    .withLang("ar", descAr)
                    .withLang("en", descEn)

                if (existing == null) vm.create(selected.id, names, descriptions, price, imageUrl, d.swAvailable.isChecked)
                else vm.update(existing, selected.id, names, descriptions, price, imageUrl, d.swAvailable.isChecked)
            }
        }.also { it.show() }
    }

    private fun confirmDelete(product: Product) = confirmDeletion(
        getString(R.string.delete_product_title),
        getString(R.string.delete_product_message, product.label)
    ) { vm.delete(product) }

    override fun onDestroyView() {
        _b = null
        chipsSignature = ""
        super.onDestroyView()
    }

    private companion object {
        const val ALL = -1
        const val UNAVAILABLE = -2
    }
}
