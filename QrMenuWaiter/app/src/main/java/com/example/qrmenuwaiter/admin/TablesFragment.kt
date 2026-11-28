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
import com.example.qrmenuwaiter.data.TableItem
import com.example.qrmenuwaiter.databinding.ChipFilterBinding
import com.example.qrmenuwaiter.databinding.DialogTableBinding
import com.example.qrmenuwaiter.databinding.FragmentListBinding
import com.google.android.material.chip.Chip
import kotlinx.coroutines.launch

// Écran « Tables » : numéro, serveur responsable et QR code de chaque table.
class TablesFragment : AdminFragment() {

    private var _b: FragmentListBinding? = null
    private val b get() = _b!!
    private val vm: TablesViewModel by activityViewModels { factory() }
    private lateinit var adapter: TableAdapter
    private var unassignedCount = -1

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _b = FragmentListBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        b.tvTitle.setText(R.string.nav_tables)
        b.tilSearch.hint = getString(R.string.search_tables)
        b.fab.setText(R.string.fab_new_table)

        adapter = TableAdapter(
            onEdit = { openForm(it) },
            onDelete = { confirmDelete(it) },
            onQr = { showQrDialog(requireContext(), it) }
        )
        b.rv.layoutManager = LinearLayoutManager(requireContext())
        b.rv.adapter = adapter

        vm.setQuery("")
        vm.setOnlyWithoutWaiter(false)
        b.etSearch.doAfterTextChanged { vm.setQuery(it?.toString().orEmpty()) }
        b.swipe.setColorSchemeResources(R.color.pine)
        b.swipe.setOnRefreshListener { vm.refresh() }
        b.fab.setOnClickListener { openForm(null) }
        b.btnEmptyAction.setOnClickListener { openForm(null) }

        observeEvents(vm, b.root)
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { vm.state.collect { render(it) } }
                launch { vm.status.collect { renderList(b, it, vm.state.value.items.size, vm.state.value.total, R.string.empty_tables, R.string.action_add_table) } }
            }
        }
    }

    private fun render(s: TablesUiState) {
        b.tvSubtitle.text = getString(R.string.tables_subtitle, plural(R.plurals.tables_count, s.total), s.withoutWaiter)
        b.chipScroll.isVisible = s.total > 0

        if (s.withoutWaiter != unassignedCount) {
            unassignedCount = s.withoutWaiter
            b.chipGroup.setOnCheckedStateChangeListener(null)
            b.chipGroup.removeAllViews()
            addChip(getString(R.string.filter_all_f), false)
            addChip(getString(R.string.filter_no_waiter_format, s.withoutWaiter), true)
            b.chipGroup.setOnCheckedStateChangeListener { group, checkedIds ->
                val chip = group.findViewById<Chip>(checkedIds.firstOrNull() ?: View.NO_ID)
                vm.setOnlyWithoutWaiter(chip?.tag == true)
            }
        }
        for (i in 0 until b.chipGroup.childCount) {
            val chip = b.chipGroup.getChildAt(i) as Chip
            if (chip.tag == s.onlyWithoutWaiter && !chip.isChecked) chip.isChecked = true
        }

        adapter.submitList(s.items)
        renderList(b, vm.status.value, s.items.size, s.total, R.string.empty_tables, R.string.action_add_table)
    }

    private fun addChip(text: String, tag: Boolean) {
        val chip = ChipFilterBinding.inflate(layoutInflater, b.chipGroup, false).root
        chip.text = text
        chip.tag = tag
        chip.id = View.generateViewId()
        b.chipGroup.addView(chip)
    }

    private fun openForm(existing: TableItem?) {
        val d = DialogTableBinding.inflate(layoutInflater)
        val waiters = vm.state.value.waiters
        val names = listOf(getString(R.string.waiter_none)) + waiters.map { it.displayName }
        d.acWaiter.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, names))

        var selectedWaiterId: Int? = existing?.waiterId
        val current = waiters.firstOrNull { it.id == selectedWaiterId }
        d.acWaiter.setText(current?.displayName ?: names.first(), false)
        d.acWaiter.setOnItemClickListener { _, _, position, _ ->
            selectedWaiterId = if (position == 0) null else waiters[position - 1].id
        }
        existing?.let { d.etNumber.setText(it.number) }

        val title = getString(if (existing == null) R.string.title_new_table else R.string.title_edit_table)
        form = FormDialog(requireContext(), title, d.root, d.tvFormError, getString(R.string.save)) {
            val number = d.etNumber.text?.toString().orEmpty().trim()
            val error = Validators.required(number)
            d.tilNumber.error = error?.let { getString(it) }
            if (error == null) {
                if (existing == null) vm.create(number, selectedWaiterId) else vm.update(existing, number, selectedWaiterId)
            }
        }.also { it.show() }
    }

    private fun confirmDelete(table: TableItem) = confirmDeletion(
        getString(R.string.delete_table_title),
        getString(R.string.delete_table_message, table.number)
    ) { vm.delete(table) }

    override fun onDestroyView() {
        _b = null
        unassignedCount = -1
        super.onDestroyView()
    }
}
