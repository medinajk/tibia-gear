package com.example.tibiagear.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.tibiagear.appContainer
import com.example.tibiagear.data.repository.ItemRepository
import com.example.tibiagear.data.repository.userMessage
import com.example.tibiagear.domain.CatalogItem
import com.example.tibiagear.domain.ItemCategory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface CatalogContent {
    data object Loading : CatalogContent
    data object Empty : CatalogContent
    data class Items(val items: List<CatalogItem>) : CatalogContent
    data class Error(val message: String) : CatalogContent
}

private sealed interface CatalogSync {
    data object Loading : CatalogSync
    data object Ready : CatalogSync
    data class Error(val message: String) : CatalogSync
}

class SearchViewModel(private val repository: ItemRepository) : ViewModel() {
    private val searchQuery = MutableStateFlow("")
    private val selectedCategory = MutableStateFlow<ItemCategory?>(null)
    private val sync = MutableStateFlow<CatalogSync>(CatalogSync.Loading)
    private var loadJob: Job? = null

    val query = searchQuery.asStateFlow()
    val category = selectedCategory.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val content = combine(searchQuery, selectedCategory, sync, ::Triple)
        .flatMapLatest { (query, category, status) ->
            flow {
                when (status) {
                    CatalogSync.Loading -> emit(CatalogContent.Loading)
                    is CatalogSync.Error -> emit(CatalogContent.Error(status.message))
                    CatalogSync.Ready -> {
                        val term = query.trim().takeIf { it.length >= MIN_QUERY }
                        if (term != null) {
                            emit(CatalogContent.Loading)
                            delay(300)
                        }
                        repository.observeCatalog(category).collect { catalog ->
                            val items = if (term == null) catalog else catalog.asSequence()
                                .filter { it.name.contains(term, ignoreCase = true) }
                                .sortedByDescending { it.name.startsWith(term, ignoreCase = true) }
                                .take(100)
                                .toList()
                            emit(if (items.isEmpty()) CatalogContent.Empty else CatalogContent.Items(items))
                        }
                    }
                }
            }.catch { emit(CatalogContent.Error(it.userMessage())) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CatalogContent.Loading)

    init {
        retry()
    }

    fun onQueryChange(query: String) {
        searchQuery.value = query.take(60)
    }

    fun onCategory(category: ItemCategory?) {
        selectedCategory.value = category
    }

    fun retry() {
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            sync.value = CatalogSync.Loading
            sync.value = repository.syncNamesIfEmpty().fold(
                onSuccess = { CatalogSync.Ready },
                onFailure = { CatalogSync.Error(it.userMessage()) },
            )
        }
    }

    companion object {
        const val MIN_QUERY = 2

        val Factory = viewModelFactory {
            initializer { SearchViewModel(appContainer().repository) }
        }
    }
}
