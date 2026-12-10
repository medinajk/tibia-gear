package com.example.tibiagear.ui.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.tibiagear.appContainer
import com.example.tibiagear.data.repository.ItemRepository
import com.example.tibiagear.domain.Item
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface SavedUiState {
    data object Loading : SavedUiState
    data object Empty : SavedUiState
    data class Content(val items: List<Item>, val selected: List<String>) : SavedUiState {
        val canCompare: Boolean get() = selected.size == 2
    }
    data class Error(val message: String) : SavedUiState
}

class SavedViewModel(private val repo: ItemRepository, preselected: String?) : ViewModel() {

    // Mantém a ordem de seleção; no máximo 2 itens (o mais antigo sai quando entra um terceiro).
    private val selected = MutableStateFlow(listOfNotNull(preselected))
    private val _removeErrors = MutableStateFlow<String?>(null)
    val removeError = _removeErrors.asStateFlow()
    private val _removing = MutableStateFlow<Set<String>>(emptySet())
    val removing = _removing.asStateFlow()

    val uiState: StateFlow<SavedUiState> = combine(repo.observeSaved(), selected) { items, sel ->
        val valid = sel.filter { name -> items.any { it.name == name } }
        if (items.isEmpty()) SavedUiState.Empty else SavedUiState.Content(items, valid)
    }
        .catch { emit(SavedUiState.Error("Não foi possível ler os itens salvos.")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SavedUiState.Loading)

    fun toggle(name: String) {
        selected.value = if (name in selected.value) {
            selected.value - name
        } else {
            (selected.value + name).takeLast(2)
        }
    }

    fun remove(name: String) {
        if (name in _removing.value) return
        _removing.update { it + name }
        viewModelScope.launch {
            try {
                repo.setSaved(name, false)
                selected.update { it - name }
            } catch (_: IOException) {
                _removeErrors.value = "Não foi possível remover o item salvo."
            } finally {
                _removing.update { it - name }
            }
        }
    }

    fun dismissRemoveError() {
        _removeErrors.value = null
    }

    companion object {
        fun factory(preselected: String?) = viewModelFactory {
            initializer { SavedViewModel(appContainer().repository, preselected) }
        }
    }
}
