package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AgendaEntry
import com.example.model.EntryCategory
import com.example.model.EntryType
import com.example.ui.viewmodel.AdvancedSearchFilter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdvancedSearchSheet(
    filter: AdvancedSearchFilter,
    results: List<AgendaEntry>,
    onUpdateFilter: ((AdvancedSearchFilter) -> AdvancedSearchFilter) -> Unit,
    onToggleCompleted: (AgendaEntry) -> Unit,
    onEditEntry: (AgendaEntry) -> Unit,
    onDeleteEntry: (AgendaEntry) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Búsqueda avanzada",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(
                    onClick = { onUpdateFilter { AdvancedSearchFilter() } }
                ) {
                    Text("Limpiar filtros")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = filter.query,
                onValueChange = { text -> onUpdateFilter { it.copy(query = text) } },
                placeholder = { Text(stringResource(id = R.string.search_hint)) },
                leadingIcon = {
                    Icon(Icons.Outlined.Search, contentDescription = "Buscar")
                },
                trailingIcon = {
                    if (filter.query.isNotEmpty()) {
                        IconButton(onClick = { onUpdateFilter { it.copy(query = "") } }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Borrar búsqueda")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("advanced_search_input"),
                shape = RoundedCornerShape(16.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ResponsivePillChip(
                    label = "Trabajo",
                    selected = filter.category == EntryCategory.TRABAJO,
                    onClick = {
                        onUpdateFilter {
                            it.copy(
                                category = if (it.category == EntryCategory.TRABAJO) null else EntryCategory.TRABAJO
                            )
                        }
                    }
                )
                ResponsivePillChip(
                    label = "Personal",
                    selected = filter.category == EntryCategory.PERSONAL,
                    onClick = {
                        onUpdateFilter {
                            it.copy(
                                category = if (it.category == EntryCategory.PERSONAL) null else EntryCategory.PERSONAL
                            )
                        }
                    }
                )
                ResponsivePillChip(
                    label = "Solo pendientes",
                    selected = filter.onlyPending,
                    onClick = { onUpdateFilter { it.copy(onlyPending = !it.onlyPending) } }
                )
                ResponsivePillChip(
                    label = "Prioridad judicial",
                    selected = filter.onlyPriorityLegal,
                    onClick = { onUpdateFilter { it.copy(onlyPriorityLegal = !it.onlyPriorityLegal) } }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EntryType.entries.forEach { type ->
                    ResponsivePillChip(
                        label = type.label,
                        selected = filter.entryType == type,
                        onClick = {
                            onUpdateFilter {
                                it.copy(entryType = if (it.entryType == type) null else type)
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "${results.size} ${if (results.size == 1) "resultado encontrado" else "resultados encontrados"}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (results.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SearchOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = "Sin coincidencias",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Prueba otra palabra clave, expediente, materia, juzgado o cliente.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(results, key = { it.id }) { entry ->
                        AgendaEntryCard(
                            entry = entry,
                            onToggleCompleted = onToggleCompleted,
                            onClick = {
                                onDismiss()
                                onEditEntry(it)
                            },
                            onDelete = onDeleteEntry,
                            showDateBadge = true
                        )
                    }
                }
            }
        }
    }
}
