package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.model.Listing
import com.example.model.ListingCategory
import com.example.model.ListingCondition
import com.example.model.ListingFilterState
import com.example.model.PriceBracket
import com.example.model.SortOption
import com.example.model.UiState
import com.example.ui.components.EmptyMarketplaceState
import com.example.ui.components.FilterBottomSheet
import com.example.ui.components.ListingCard
import com.example.ui.components.SearchAndFilterHeader
import com.example.viewmodel.FilteredListingsResult

@Composable
fun ExploreScreen(
  listingsState: UiState<FilteredListingsResult>,
  filterState: ListingFilterState,
  onSearchQueryChange: (String) -> Unit,
  onCategorySelect: (ListingCategory?) -> Unit,
  onToggleCondition: (ListingCondition) -> Unit,
  onPriceBracketSelect: (PriceBracket) -> Unit,
  onCampusSelect: (String) -> Unit,
  onIncludeSoldChange: (Boolean) -> Unit,
  onSortSelect: (SortOption) -> Unit,
  onClearAllFilters: () -> Unit,
  onListingClick: (Listing) -> Unit,
  onOpenPostDialog: () -> Unit,
) {
  var showFilterSheet by remember { mutableStateOf(false) }

  when (listingsState) {
    is UiState.Loading -> {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          CircularProgressIndicator()
          Text(
            text = "Loading campus listings…",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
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
            text = listingsState.message,
            color = MaterialTheme.colorScheme.onErrorContainer,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(16.dp),
          )
        }
      }
    }

    is UiState.Success -> {
      val result = listingsState.data

      LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 272.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
          SearchAndFilterHeader(
            filterState = filterState,
            categoryCounts = result.categoryCounts,
            totalAvailableCount = result.totalAvailableCount,
            filteredCount = result.items.size,
            onSearchQueryChange = onSearchQueryChange,
            onCategorySelect = onCategorySelect,
            onOpenFilterSheet = { showFilterSheet = true },
            onClearAllFilters = onClearAllFilters,
            onRemoveCondition = onToggleCondition,
            onClearPriceBracket = { onPriceBracketSelect(PriceBracket.ANY) },
            onClearCampusFilter = { onCampusSelect("") },
            onResetSort = { onSortSelect(SortOption.NEWEST) },
            onToggleIncludeSold = { onIncludeSoldChange(!filterState.includeSold) },
          )
        }

        if (result.items.isEmpty()) {
          item(span = { GridItemSpan(maxLineSpan) }) {
            if (filterState.hasAnyFilter) {
              EmptyMarketplaceState(
                title = "No matching items",
                subtitle = "Try clearing a filter or searching with broader keywords.",
                actionLabel = "Reset all filters",
                onAction = onClearAllFilters,
                isFilteredEmpty = true,
              )
            } else {
              EmptyMarketplaceState(
                title = "No campus items listed yet",
                subtitle = "Be the first student to post a textbook, calculator, or essential for everyone to see.",
                actionLabel = "+ Post Item",
                onAction = onOpenPostDialog,
                isFilteredEmpty = false,
              )
            }
          }
        } else {
          items(result.items, key = { it.id }) { listing ->
            ListingCard(
              listing = listing,
              isOwnerView = false,
              onClick = { onListingClick(listing) },
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }
      }

      if (showFilterSheet) {
        FilterBottomSheet(
          filterState = filterState,
          availableCampuses = result.availableCampuses,
          matchingCount = result.items.size,
          onDismiss = { showFilterSheet = false },
          onSortSelect = onSortSelect,
          onPriceBracketSelect = onPriceBracketSelect,
          onToggleCondition = onToggleCondition,
          onCampusSelect = onCampusSelect,
          onIncludeSoldChange = onIncludeSoldChange,
          onResetAll = onClearAllFilters,
        )
      }
    }
  }
}
