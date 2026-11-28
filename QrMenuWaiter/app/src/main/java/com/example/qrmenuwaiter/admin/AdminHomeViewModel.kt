package com.example.qrmenuwaiter.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.qrmenuwaiter.data.ApiResult
import com.example.qrmenuwaiter.data.Cafe
import com.example.qrmenuwaiter.data.CafeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

// Informations du café affichées dans l'en-tête de l'espace gérant.
class AdminHomeViewModel(private val repo: CafeRepository) : ViewModel() {

    private val _cafe = MutableStateFlow<Cafe?>(null)
    val cafe: StateFlow<Cafe?> = _cafe.asStateFlow()

    init {
        viewModelScope.launch {
            val result = repo.load()
            if (result is ApiResult.Success) _cafe.value = result.data
        }
    }
}
