package com.example.qrmenuwaiter.admin

import android.content.Context
import android.view.View
import android.widget.PopupMenu
import android.widget.TextView
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.qrmenuwaiter.QrMenuApp
import com.example.qrmenuwaiter.R
import com.example.qrmenuwaiter.databinding.FragmentListBinding
import com.example.qrmenuwaiter.di.ViewModelFactory
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch
import java.util.Locale

// "12" si le prix est rond, sinon "4,50" (virgule à la française).
fun formatPrice(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else String.format(Locale.FRANCE, "%.2f", value)

// Formulaire dans une boîte de dialogue. Il reste ouvert tant que l'API n'a pas accepté :
// en cas de refus (ex. numéro de table déjà pris), le message s'affiche dans le formulaire et la saisie est conservée.
class FormDialog(
    context: Context,
    title: String,
    content: View,
    private val errorView: TextView,
    positiveText: String,
    private val onSubmit: () -> Unit
) {
    private val dialog: AlertDialog = MaterialAlertDialogBuilder(context)
        .setTitle(title)
        .setView(content)
        .setPositiveButton(positiveText, null)          // le clic est géré plus bas pour ne pas fermer la boîte
        .setNegativeButton(R.string.cancel, null)
        .create()

    fun show() {
        dialog.show()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            errorView.isVisible = false
            onSubmit()
        }
    }

    fun showError(message: String) {
        errorView.text = message
        errorView.isVisible = true
    }

    fun setBusy(busy: Boolean) {
        if (dialog.isShowing) dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled = !busy
    }

    fun dismiss() = dialog.dismiss()
}

// Menu « Modifier / Supprimer » ouvert par les trois points d'une carte.
fun showItemMenu(anchor: View, onEdit: () -> Unit, onDelete: () -> Unit) {
    PopupMenu(anchor.context, anchor).apply {
        menuInflater.inflate(R.menu.item_actions, menu)
        setOnMenuItemClickListener {
            when (it.itemId) {
                R.id.action_edit -> onEdit()
                R.id.action_delete -> onDelete()
            }
            true
        }
        show()
    }
}

// Socle des 4 écrans : fabrique des ViewModels, réception des événements, confirmations.
abstract class AdminFragment : Fragment() {

    protected var form: FormDialog? = null

    protected fun factory(): ViewModelFactory = (requireActivity().application as QrMenuApp).viewModelFactory

    // Écoute les événements du ViewModel tant que l'écran est visible.
    protected fun observeEvents(vm: AdminViewModel, anchor: View) {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.events.collect { event ->
                        when (event) {
                            is UiEvent.Done -> {
                                form?.dismiss()
                                form = null
                                Snackbar.make(anchor, event.message, Snackbar.LENGTH_SHORT).show()
                            }
                            is UiEvent.Error -> form?.showError(event.message)
                                ?: Snackbar.make(anchor, event.message, Snackbar.LENGTH_LONG).show()
                            UiEvent.SessionExpired -> (requireActivity() as AdminActivity).onSessionExpired()
                        }
                    }
                }
                launch { vm.busy.collect { form?.setBusy(it) } }
            }
        }
    }

    // Partie commune de l'affichage d'une liste : actualisation, erreur, état vide.
    protected fun renderList(
        b: FragmentListBinding,
        status: LoadStatus,
        shown: Int,
        total: Int,
        @StringRes emptyAll: Int,
        @StringRes emptyAction: Int
    ) {
        b.swipe.isRefreshing = status.loading
        b.tvError.isVisible = status.error != null
        b.tvError.text = status.error
        val empty = status.loaded && shown == 0 && status.error == null
        b.emptyState.isVisible = empty
        b.tvEmpty.setText(if (total == 0) emptyAll else R.string.empty_filtered_admin)
        b.btnEmptyAction.isVisible = total == 0
        b.btnEmptyAction.setText(emptyAction)
    }

    protected fun plural(@PluralsRes id: Int, n: Int): String = resources.getQuantityString(id, n, n)

    protected fun confirmDeletion(title: String, message: String, onConfirm: () -> Unit) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(R.string.action_delete) { _, _ -> onConfirm() }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    override fun onDestroyView() {
        form?.dismiss()
        form = null
        super.onDestroyView()
    }
}
