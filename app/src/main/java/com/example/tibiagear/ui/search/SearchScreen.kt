package com.example.tibiagear.ui.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.TextField
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tibiagear.ui.common.ItemImage
import com.example.tibiagear.ui.common.LoadingBox
import com.example.tibiagear.ui.common.MessageBox
import com.example.tibiagear.domain.ItemCategory
import com.example.tibiagear.domain.CatalogItem

@Composable
fun SearchRoute(
    onOpenItem: (String) -> Unit,
    onOpenSaved: () -> Unit,
    viewModel: SearchViewModel = viewModel(factory = SearchViewModel.Factory),
) {
    val content by viewModel.content.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val category by viewModel.category.collectAsStateWithLifecycle()
    SearchScreen(
        query = query,
        content = content,
        category = category,
        onQueryChange = viewModel::onQueryChange,
        onCategory = viewModel::onCategory,
        onRetry = viewModel::retry,
        onOpenItem = onOpenItem,
        onOpenSaved = onOpenSaved,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    query: String,
    content: CatalogContent,
    category: ItemCategory?,
    onQueryChange: (String) -> Unit,
    onRetry: () -> Unit,
    onCategory: (ItemCategory?) -> Unit,
    onOpenItem: (String) -> Unit,
    onOpenSaved: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val queryLength = query.trim().length
    val hasShortQuery = queryLength in 1 until SearchViewModel.MIN_QUERY
    val isSearching = queryLength >= SearchViewModel.MIN_QUERY
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tibia Gear") },
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = true,
                    onClick = {},
                    icon = { Icon(Icons.Default.Search, contentDescription = null) },
                    label = { Text("Explorar") },
                )
                NavigationBarItem(
                    selected = false,
                    onClick = onOpenSaved,
                    icon = { Icon(Icons.Default.Favorite, contentDescription = null) },
                    label = { Text("Salvos") },
                )
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier.padding(padding).fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Card(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Seu próximo equipamento", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text("Encontre itens, compare atributos e monte seu set.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
                TextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    placeholder = { Text("Buscar equipamento") },
                    singleLine = true,
                    isError = hasShortQuery,
                    supportingText = { if (hasShortQuery) Text("Digite ao menos 2 caracteres") },
                    shape = RoundedCornerShape(18.dp),
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Limpar busca")
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                )
                Text("Explorar itens", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 16.dp, top = 12.dp).semantics { heading() })
                val tabs: List<ItemCategory?> = listOf(null) + ItemCategory.tabs
                ScrollableTabRow(selectedTabIndex = tabs.indexOf(category).coerceAtLeast(0), edgePadding = 12.dp) {
                    tabs.forEach { c -> Tab(selected = c == category, onClick = { onCategory(c) }, text = { Text(c?.label ?: "Todos") }) }
                }
            }
            when (content) {
                CatalogContent.Loading -> item {
                    LoadingBox(Modifier.fillMaxWidth().heightIn(min = 180.dp))
                }
                CatalogContent.Empty -> item {
                    Text(
                        if (isSearching) "Nenhum item encontrado. Confira a grafia em inglês ou mude de categoria."
                        else "Nenhum equipamento encontrado nesta categoria.",
                        Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                is CatalogContent.Error -> item {
                    MessageBox(
                        "Catálogo indisponível",
                        content.message,
                        "Tentar novamente",
                        onRetry,
                        Modifier.heightIn(min = 180.dp),
                    )
                }
                is CatalogContent.Items -> {
                    item {
                        Text(
                            if (isSearching) "Resultados da busca" else "${content.items.size} itens",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                    items(content.items, key = { it.name }) { CatalogRow(it, onOpenItem) }
                }
            }
        }
    }
}

@Composable
private fun CatalogRow(item: CatalogItem, onOpenItem: (String) -> Unit) {
    ListItem(
        headlineContent = { Text(item.name) },
        leadingContent = { ItemImage(item.name) },
        supportingContent = { item.summary().takeIf(String::isNotEmpty)?.let { Text(it) } },
        modifier = Modifier.clickable(onClickLabel = "Abrir detalhes de ${item.name}") { onOpenItem(item.name) },
    )
    HorizontalDivider()
}
