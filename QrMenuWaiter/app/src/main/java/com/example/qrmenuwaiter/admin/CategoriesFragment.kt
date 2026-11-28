package com.example.qrmenuwaiter.admin

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.qrmenuwaiter.R
import com.example.qrmenuwaiter.auth.Validators
import com.example.qrmenuwaiter.data.Category
import com.example.qrmenuwaiter.data.withLang
import com.example.qrmenuwaiter.databinding.DialogCategoryBinding
import com.example.qrmenuwaiter.databinding.FragmentListBinding
import kotlinx.coroutines.launch

// Écran « Catégories » : liste + recherche, ajout, modification, suppression.
class CategoriesFragment : AdminFragment() {

    private var _b: FragmentListBinding? = null
    private val b get() = _b!!
    private val vm: CategoriesViewModel by activityViewModels { factory() }
    private lateinit var adapter: CategoryAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _b = FragmentListBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        b.tvTitle.setText(R.string.nav_categories)
        b.tilSearch.hint = getString(R.string.search_categories)
        b.chipScroll.isVisible = false                       // pas de filtre sur cet écran : la recherche suffit
        b.fab.setText(R.string.fab_new_category)

        adapter = CategoryAdapter(onEdit = { openForm(it) }, onDelete = { confirmDelete(it) })
        b.rv.layoutManager = LinearLayoutManager(requireContext())
        b.rv.adapter = adapter

        vm.setQuery("")
        b.etSearch.doAfterTextChanged { vm.setQuery(it?.toString().orEmpty()) }
        b.swipe.setColorSchemeResources(R.color.pine)
        b.swipe.setOnRefreshListener { vm.refresh() }
        b.fab.setOnClickListener { openForm(null) }
        b.btnEmptyAction.setOnClickListener { openForm(null) }

        observeEvents(vm, b.root)
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { vm.state.collect { render(it) } }
                launch { vm.status.collect { renderList(b, it, vm.state.value.items.size, vm.state.value.total, R.string.empty_categories, R.string.action_add_category) } }
            }
        }
    }

    private fun render(s: CategoriesUiState) {
        b.tvSubtitle.text = getString(R.string.subtitle_two, plural(R.plurals.categories_count, s.total), plural(R.plurals.products_count, s.productTotal))
        adapter.submitList(s.items.map { c ->
            CategoryRow(c, if (s.maxProducts == 0) 0 else c.productCount * 100 / s.maxProducts)
        })
        renderList(b, vm.status.value, s.items.size, s.total, R.string.empty_categories, R.string.action_add_category)
    }

    private fun openForm(existing: Category?) {
        val d = DialogCategoryBinding.inflate(layoutInflater)
        if (existing != null) {
            d.etName.setText(existing.names["fr"] ?: existing.cleanLabel)
            d.etNameAr.setText(existing.names["ar"].orEmpty())
            d.etNameEn.setText(existing.names["en"].orEmpty())
            d.etSubtitle.setText(existing.subtitles["fr"] ?: existing.subtitle)
            d.etSubtitleAr.setText(existing.subtitles["ar"].orEmpty())
            d.etSubtitleEn.setText(existing.subtitles["en"].orEmpty())
        }
        val title = getString(if (existing == null) R.string.title_new_category else R.string.title_edit_category)
        form = FormDialog(requireContext(), title, d.root, d.tvFormError, getString(R.string.save)) {
            val nameFr = d.etName.text?.toString().orEmpty().trim()
            val nameAr = d.etNameAr.text?.toString().orEmpty().trim()
            val nameEn = d.etNameEn.text?.toString().orEmpty().trim()
            val subFr = d.etSubtitle.text?.toString().orEmpty().trim()
            val subAr = d.etSubtitleAr.text?.toString().orEmpty().trim()
            val subEn = d.etSubtitleEn.text?.toString().orEmpty().trim()

            val error = Validators.required(nameFr)
            d.tilName.error = error?.let { getString(it) }
            if (error == null) {
                val names = (existing?.names ?: emptyMap())
                    .withLang("fr", nameFr)
                    .withLang("ar", nameAr)
                    .withLang("en", nameEn)
                val subtitles = (existing?.subtitles ?: emptyMap())
                    .withLang("fr", subFr)
                    .withLang("ar", subAr)
                    .withLang("en", subEn)

                if (existing == null) vm.create(names, subtitles) else vm.update(existing, names, subtitles)
            }
        }.also { it.show() }
    }

    private fun confirmDelete(category: Category) = confirmDeletion(
        getString(R.string.delete_category_title),
        getString(R.string.delete_category_message, category.label, category.productCount)
    ) { vm.delete(category) }

    override fun onDestroyView() {
        _b = null
        super.onDestroyView()
    }
}
