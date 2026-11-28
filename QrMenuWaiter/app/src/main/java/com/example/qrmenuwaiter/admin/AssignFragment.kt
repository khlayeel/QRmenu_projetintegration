package com.example.qrmenuwaiter.admin

import android.content.ClipData
import android.content.ClipDescription
import android.os.Bundle
import android.view.DragEvent
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.qrmenuwaiter.R
import com.example.qrmenuwaiter.data.TableItem
import com.example.qrmenuwaiter.databinding.ChipTableBinding
import com.example.qrmenuwaiter.databinding.FragmentAssignBinding
import com.example.qrmenuwaiter.databinding.ItemZoneBinding
import kotlinx.coroutines.launch

// Écran « Affecter » : une carte par serveur (plus « Sans serveur »). On maintient une table, on la glisse
// sur la carte d'un serveur et on la dépose : l'API enregistre l'affectation (PUT /admin/tables/{id}).
class AssignFragment : AdminFragment() {

    private var _b: FragmentAssignBinding? = null
    private val b get() = _b!!
    private val vm: TablesViewModel by activityViewModels { factory() }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _b = FragmentAssignBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        observeEvents(vm, b.root)
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { vm.state.collect { render(it) } }
                launch {
                    vm.status.collect {
                        b.tvError.isVisible = it.error != null
                        b.tvError.text = it.error
                    }
                }
            }
        }
        vm.refresh()    // données fraîches à chaque ouverture de l'écran
    }

    private fun render(s: TablesUiState) {
        b.zones.removeAllViews()
        b.tvEmpty.isVisible = s.total == 0
        if (s.total == 0) return

        addZone(getString(R.string.zone_unassigned), null, s.items.filter { it.waiterId == null })
        s.waiters.forEach { w ->
            val name = if (w.isActive) w.displayName else getString(R.string.zone_inactive_format, w.displayName)
            addZone(name, w.id, s.items.filter { it.waiterId == w.id })
        }
    }

    private fun addZone(title: String, waiterId: Int?, tables: List<TableItem>) {
        val zone = ItemZoneBinding.inflate(layoutInflater, b.zones, false)
        zone.tvZoneName.text = title
        zone.tvZoneCount.text = plural(R.plurals.tables_count, tables.size)
        zone.tvZoneEmpty.isVisible = tables.isEmpty()
        tables.forEach { zone.zoneChips.addView(tableChip(zone, it)) }
        zone.root.setOnDragListener { _, event -> onDrag(zone, waiterId, event) }
        b.zones.addView(zone.root)
    }

    private fun tableChip(zone: ItemZoneBinding, table: TableItem): View {
        val chip = ChipTableBinding.inflate(layoutInflater, zone.zoneChips, false).root
        chip.text = getString(R.string.table_label, table.number)
        // Appui long = on « attrape » la table ; son identifiant voyage avec le glissement.
        chip.setOnLongClickListener { v ->
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            val clip = ClipData.newPlainText("table", table.id.toString())
            v.startDragAndDrop(clip, View.DragShadowBuilder(v), null, 0)
        }
        return chip
    }

    private fun onDrag(zone: ItemZoneBinding, waiterId: Int?, event: DragEvent): Boolean {
        val card = zone.root
        when (event.action) {
            DragEvent.ACTION_DRAG_STARTED ->
                return event.clipDescription?.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) == true
            DragEvent.ACTION_DRAG_ENTERED -> highlight(zone, true)
            DragEvent.ACTION_DRAG_EXITED, DragEvent.ACTION_DRAG_ENDED -> highlight(zone, false)
            DragEvent.ACTION_DROP -> {
                highlight(zone, false)
                val id = event.clipData?.getItemAt(0)?.text?.toString()?.toIntOrNull()
                if (id != null) {
                    card.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                    vm.assign(id, waiterId)
                }
            }
        }
        return true
    }

    // La carte survolée passe en vert : on voit où la table va tomber.
    private fun highlight(zone: ItemZoneBinding, on: Boolean) {
        zone.root.strokeColor = ContextCompat.getColor(requireContext(), if (on) R.color.pine else R.color.divider)
        zone.root.strokeWidth = if (on) 6 else 3
        zone.root.setCardBackgroundColor(ContextCompat.getColor(requireContext(), if (on) R.color.pine_soft else android.R.color.white))
    }

    override fun onDestroyView() {
        _b = null
        super.onDestroyView()
    }
}
