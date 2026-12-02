package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.model.Listing
import com.example.model.UiState
import com.example.ui.components.EmptyMarketplaceState
import com.example.ui.components.ListingCard

@Composable
fun MyItemsScreen(
  myListingsState: UiState<List<Listing>>,
  onListingClick: (Listing) -> Unit,
  onOpenPostDialog: () -> Unit,
) {
  when (myListingsState) {
    is UiState.Loading -> {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
      }
    }

    is UiState.Error -> {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Surface(
          color = MaterialTheme.colorScheme.errorContainer,
          shape = MaterialTheme.shapes.medium,
        ) {
          Text(
            text = myListingsState.message,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(16.dp),
          )
        }
      }
    }

    is UiState.Success -> {
      val items = myListingsState.data
      val availableCount = items.count { it.status == Listing.STATUS_AVAILABLE }
      val soldCount = items.count { it.status == Listing.STATUS_SOLD }

      LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 272.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(
                  text = "My Listed Items",
                  style = MaterialTheme.typography.titleLarge,
                )
                Text(
                  text = "$availableCount active • $soldCount sold",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.secondaryContainer,
              ) {
                Text(
                  text = "Shared publicly",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
              }
            }
          }
        }

        if (items.isEmpty()) {
          item(span = { GridItemSpan(maxLineSpan) }) {
            EmptyMarketplaceState(
              title = "Your shelf is empty",
              subtitle = "Post textbooks, stationery, or dorm essentials to sell to students across campus.",
              actionLabel = "+ Post Item",
              onAction = onOpenPostDialog,
            )
          }
        } else {
          items(items, key = { it.id }) { listing ->
            ListingCard(
              listing = listing,
              isOwnerView = true,
              onClick = { onListingClick(listing) },
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }
      }
    }
  }
}
