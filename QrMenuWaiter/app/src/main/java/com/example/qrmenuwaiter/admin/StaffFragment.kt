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
import com.example.qrmenuwaiter.data.Waiter
import com.example.qrmenuwaiter.databinding.ChipFilterBinding
import com.example.qrmenuwaiter.databinding.DialogWaiterBinding
import com.example.qrmenuwaiter.databinding.FragmentListBinding
import com.google.android.material.chip.Chip
import kotlinx.coroutines.launch

// Écran « Serveurs » : comptes du personnel (email + mot de passe), activation, nombre de tables confiées.
class StaffFragment : AdminFragment() {

    private var _b: FragmentListBinding? = null
    private val b get() = _b!!
    private val vm: StaffViewModel by activityViewModels { factory() }
    private lateinit var adapter: WaiterAdapter
    private var inactiveCount = -1

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _b = FragmentListBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        b.tvTitle.setText(R.string.nav_staff)
        b.tilSearch.hint = getString(R.string.search_staff)
        b.fab.setText(R.string.fab_new_waiter)

        adapter = WaiterAdapter(onEdit = { openForm(it) }, onDelete = { confirmDelete(it) })
        b.rv.layoutManager = LinearLayoutManager(requireContext())
        b.rv.adapter = adapter

        vm.setQuery("")
        vm.setOnlyInactive(false)
        b.etSearch.doAfterTextChanged { vm.setQuery(it?.toString().orEmpty()) }
        b.swipe.setColorSchemeResources(R.color.pine)
        b.swipe.setOnRefreshListener { vm.refresh() }
        b.fab.setOnClickListener { openForm(null) }
        b.btnEmptyAction.setOnClickListener { openForm(null) }

        observeEvents(vm, b.root)
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { vm.state.collect { render(it) } }
                launch { vm.status.collect { renderList(b, it, vm.state.value.items.size, vm.state.value.total, R.string.empty_staff, R.string.action_add_waiter) } }
            }
        }
    }

    private fun render(s: StaffUiState) {
        val inactive = s.total - s.active
        b.tvSubtitle.text = getString(R.string.staff_subtitle, plural(R.plurals.waiters_count, s.total), s.active)
        b.chipScroll.isVisible = s.total > 0

        if (inactive != inactiveCount) {            // les puces ne changent que si le nombre d'inactifs change
            inactiveCount = inactive
            b.chipGroup.setOnCheckedStateChangeListener(null)
            b.chipGroup.removeAllViews()
            addChip(getString(R.string.filter_all_m), false)
            addChip(getString(R.string.filter_inactive_format, inactive), true)
            b.chipGroup.setOnCheckedStateChangeListener { group, checkedIds ->
                val chip = group.findViewById<Chip>(checkedIds.firstOrNull() ?: View.NO_ID)
                vm.setOnlyInactive(chip?.tag == true)
            }
        }
        for (i in 0 until b.chipGroup.childCount) {
            val chip = b.chipGroup.getChildAt(i) as Chip
            if (chip.tag == s.onlyInactive && !chip.isChecked) chip.isChecked = true
        }

        adapter.submitList(s.items)
        renderList(b, vm.status.value, s.items.size, s.total, R.string.empty_staff, R.string.action_add_waiter)
    }

    private fun addChip(text: String, tag: Boolean) {
        val chip = ChipFilterBinding.inflate(layoutInflater, b.chipGroup, false).root
        chip.text = text
        chip.tag = tag
        chip.id = View.generateViewId()
        b.chipGroup.addView(chip)
    }

    private fun openForm(existing: Waiter?) {
        val d = DialogWaiterBinding.inflate(layoutInflater)
        if (existing != null) {
            d.etEmail.setText(existing.email)
            d.swActive.isChecked = existing.isActive
            d.tilPassword.helperText = getString(R.string.help_password_edit)
        } else {
            d.swActive.visibility = View.GONE          // un nouveau compte est toujours actif
        }
        val title = getString(if (existing == null) R.string.title_new_waiter else R.string.title_edit_waiter)
        form = FormDialog(requireContext(), title, d.root, d.tvFormError, getString(R.string.save)) {
            val email = d.etEmail.text?.toString().orEmpty().trim()
            val password = d.etPassword.text?.toString().orEmpty()
            val emailError = Validators.email(email)
            // Création : mot de passe obligatoire. Modification : facultatif, mais s'il est saisi il doit être valide.
            val passwordError = if (existing != null && password.isEmpty()) null else Validators.password(password)
            d.tilEmail.error = emailError?.let { getString(it) }
            d.tilPassword.error = passwordError?.let { getString(it) }
            if (emailError == null && passwordError == null) {
                if (existing == null) vm.create(email, password)
                else vm.update(existing, email, password, d.swActive.isChecked)
            }
        }.also { it.show() }
    }

    private fun confirmDelete(waiter: Waiter) = confirmDeletion(
        getString(R.string.delete_staff_title),
        getString(R.string.delete_staff_message, waiter.displayName)
    ) { vm.delete(waiter) }

    override fun onDestroyView() {
        _b = null
        inactiveCount = -1
        super.onDestroyView()
    }
}
