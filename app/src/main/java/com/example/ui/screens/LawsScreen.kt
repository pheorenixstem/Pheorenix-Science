package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.EntryKind
import com.example.data.LanguageOption
import com.example.data.PhysicsDomain
import com.example.data.PhysicsEntry
import com.example.ui.components.LanguageSelectorPill
import com.example.ui.components.SelectablePill
import com.example.ui.components.SmallTagBadge
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObservatoryOutline
import com.example.ui.theme.QuantumViolet
import com.example.ui.theme.QuantumVioletContainer
import com.example.ui.theme.StellarAmber
import com.example.ui.theme.StellarAmberContainer

@Composable
fun LawsScreen(
    entries: List<PhysicsEntry>,
    searchQuery: String,
    selectedDomain: PhysicsDomain?,
    language: LanguageOption,
    onSearchChange: (String) -> Unit,
    onSelectDomain: (PhysicsDomain?) -> Unit,
    onOpenLanguageSheet: () -> Unit,
    onSelectEntry: (PhysicsEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedKind by remember { mutableStateOf<EntryKind?>(null) }
    val displayedEntries = remember(entries, selectedKind) {
        if (selectedKind == null) entries else entries.filter { it.kind == selectedKind }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("laws_list"),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Editorial Observatory Hero Banner
        item(key = "hero") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .height(172.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest),
            ) {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_hero_observatory)
                } else {
                    null
                }
                AsyncImage(
                    model = R.drawable.img_hero_observatory,
                    contentDescription = "Spacetime curvature cosmic horizon",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xF0070B14),
                                    Color(0xB8070B14),
                                    Color(0x28070B14),
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "PHYSICA ATLAS",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Laws & Theories",
                                style = MaterialTheme.typography.displayMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        LanguageSelectorPill(
                            language = language,
                            onClick = onOpenLanguageSheet,
                        )
                    }
                    Text(
                        text = "${displayedEntries.size} formalized laws, theories & equations · Peer-reviewed scientific text",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                    )
                }
            }
        }

        // Search Bar
        item(key = "search") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search laws, Einstein, F = ma, entropy…") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = ObservatoryOutline,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("laws_search_input"),
            )
        }

        // Domain filter pills
        item(key = "filters") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    SelectablePill(
                        label = "All",
                        selected = selectedDomain == null,
                        onClick = { onSelectDomain(null) },
                    )
                }
                items(PhysicsDomain.entries) { domain ->
                    SelectablePill(
                        label = domain.shortLabel,
                        selected = selectedDomain == domain,
                        onClick = {
                            onSelectDomain(if (selectedDomain == domain) null else domain)
                        },
                        accentColor = domainAccentColor(domain),
                    )
                }
            }
        }

        // Classification filter pills (Law / Theory / Principle / Equation)
        item(key = "kind_filters") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    SelectablePill(
                        label = "All Types",
                        selected = selectedKind == null,
                        onClick = { selectedKind = null },
                        accentColor = MaterialTheme.colorScheme.tertiary,
                    )
                }
                items(EntryKind.entries) { kind ->
                    SelectablePill(
                        label = kind.label,
                        selected = selectedKind == kind,
                        onClick = {
                            selectedKind = if (selectedKind == kind) null else kind
                        },
                        accentColor = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
        }

        if (displayedEntries.isEmpty()) {
            item(key = "empty") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp, horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(36.dp),
                    )
                    Text(
                        text = "No matching entries found",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Clear the query or broaden the domain and classification filters.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            items(displayedEntries, key = { it.id }) { entry ->
                PhysicsEntryCard(
                    entry = entry,
                    onClick = { onSelectEntry(entry) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .widthIn(max = 680.dp),
                )
            }
        }
    }
}

@Composable
private fun PhysicsEntryCard(
    entry: PhysicsEntry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = domainAccentColor(entry.domain)
    val badgeBg = domainContainerColor(entry.domain)

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("law_card_${entry.id}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, ObservatoryOutline),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SmallTagBadge(
                        label = entry.domain.shortLabel.uppercase(),
                        tint = accent,
                        containerColor = badgeBg,
                    )
                    SmallTagBadge(
                        label = entry.kind.label,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    )
                }
                if (entry.relatedSim != null) {
                    Icon(
                        imageVector = Icons.Rounded.ViewInAr,
                        contentDescription = "Includes 3D simulation",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${entry.author} · ${entry.year}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = entry.formula,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Medium,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Text(
                text = entry.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun domainAccentColor(domain: PhysicsDomain): Color = when (domain) {
    PhysicsDomain.CLASSICAL -> MaterialTheme.colorScheme.primary
    PhysicsDomain.RELATIVITY -> StellarAmber
    PhysicsDomain.QUANTUM -> QuantumViolet
    PhysicsDomain.THERMODYNAMICS -> Color(0xFFFB923C)
    PhysicsDomain.ELECTROMAGNETISM -> Color(0xFF22D3EE)
    PhysicsDomain.WAVES_OPTICS -> Color(0xFF34D399)
    PhysicsDomain.FLUID_NUCLEAR -> Color(0xFFF472B6)
}

@Composable
fun domainContainerColor(domain: PhysicsDomain): Color = when (domain) {
    PhysicsDomain.CLASSICAL -> MaterialTheme.colorScheme.primaryContainer
    PhysicsDomain.RELATIVITY -> StellarAmberContainer
    PhysicsDomain.QUANTUM -> QuantumVioletContainer
    PhysicsDomain.THERMODYNAMICS -> Color(0xFF3E1F0C)
    PhysicsDomain.ELECTROMAGNETISM -> Color(0xFF083344)
    PhysicsDomain.WAVES_OPTICS -> Color(0xFF063829)
    PhysicsDomain.FLUID_NUCLEAR -> Color(0xFF3F122A)
}
