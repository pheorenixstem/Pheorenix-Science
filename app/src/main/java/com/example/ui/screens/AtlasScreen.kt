package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.CosmicPhenomenon
import com.example.data.CosmosCategory
import com.example.data.LanguageOption
import com.example.data.PhysicsDomain
import com.example.data.PhysicsEntry
import com.example.ui.components.SelectablePill
import com.example.ui.theme.ObservatoryOutline
import com.example.ui.theme.StellarAmber

@Composable
fun AtlasScreen(
    laws: List<PhysicsEntry>,
    cosmos: List<CosmicPhenomenon>,
    searchQuery: String,
    selectedDomain: PhysicsDomain?,
    selectedCosmosCategory: CosmosCategory?,
    language: LanguageOption,
    onSearchChange: (String) -> Unit,
    onSelectDomain: (PhysicsDomain?) -> Unit,
    onSelectCosmosCategory: (CosmosCategory?) -> Unit,
    onOpenLanguageSheet: () -> Unit,
    onSelectLaw: (PhysicsEntry) -> Unit,
    onSelectPhenomenon: (CosmicPhenomenon) -> Unit,
    userInitial: String = "P",
    userPhotoUrl: String? = null,
    onOpenProfile: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var subTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Laws & Theories, 1 = Cosmos

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 10.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SelectablePill(
                label = "Laws & Theories",
                selected = subTab == 0,
                onClick = { subTab = 0 },
                modifier = Modifier
                    .weight(1f)
                    .testTag("atlas_subtab_laws"),
            )
            SelectablePill(
                label = "Cosmos",
                selected = subTab == 1,
                onClick = { subTab = 1 },
                accentColor = StellarAmber,
                modifier = Modifier
                    .weight(1f)
                    .testTag("atlas_subtab_cosmos"),
            )
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenProfile)
                    .testTag("open_profile_button"),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer),
                ) {
                    if (!userPhotoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = userPhotoUrl,
                            contentDescription = "Open profile",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Text(
                            text = userInitial.take(1).uppercase(),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        if (subTab == 0) {
            LawsScreen(
                entries = laws,
                searchQuery = searchQuery,
                selectedDomain = selectedDomain,
                language = language,
                onSearchChange = onSearchChange,
                onSelectDomain = onSelectDomain,
                onOpenLanguageSheet = onOpenLanguageSheet,
                onSelectEntry = onSelectLaw,
                modifier = Modifier.weight(1f),
            )
        } else {
            CosmosScreen(
                phenomena = cosmos,
                selectedCategory = selectedCosmosCategory,
                language = language,
                onSelectCategory = onSelectCosmosCategory,
                onOpenLanguageSheet = onOpenLanguageSheet,
                onSelectPhenomenon = onSelectPhenomenon,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
