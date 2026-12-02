package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Backpack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Listing
import com.example.model.ListingCategory
import com.example.model.ListingCondition
import com.example.model.ListingFilterState
import com.example.model.PriceBracket
import com.example.model.SortOption
import com.example.util.decodeDataUriToBitmap
import com.example.util.formatRupees

fun categoryIcon(category: ListingCategory): ImageVector = when (category) {
  ListingCategory.BOOKS -> Icons.AutoMirrored.Rounded.MenuBook
  ListingCategory.STATIONERY -> Icons.Rounded.Edit
  ListingCategory.OTHER -> Icons.Rounded.Backpack
}

@Composable
fun ListingCard(
  listing: Listing,
  isOwnerView: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val category = remember(listing.category) { ListingCategory.fromKey(listing.category) }
  val decodedBitmap = remember(listing.imageData) { decodeDataUriToBitmap(listing.imageData) }
  val isSold = listing.status == Listing.STATUS_SOLD

  Card(
    onClick = onClick,
    modifier = modifier
      .fillMaxWidth()
      .testTag("listing_card_${listing.id}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(148.dp)
          .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
      ) {
        if (decodedBitmap != null) {
          Image(
            bitmap = decodedBitmap,
            contentDescription = listing.title,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
          )
        } else {
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.size(64.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = categoryIcon(category),
                contentDescription = category.label,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(32.dp),
              )
            }
          }
        }

        // Category pill (top-left)
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
          modifier = Modifier
            .align(Alignment.TopStart)
            .padding(10.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = categoryIcon(category),
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(13.dp),
            )
            Text(
              text = category.label,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.secondary,
            )
          }
        }

        // Price pill (top-right)
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(10.dp),
        ) {
          Text(
            text = formatRupees(listing.priceInRupees),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
          )
        }

        if (isSold) {
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier
              .align(Alignment.BottomStart)
              .padding(10.dp),
          ) {
            Text(
              text = "SOLD",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }
      }

      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = listing.title,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
          ) {
            Text(
              text = listing.condition,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
          Icon(
            imageVector = Icons.Rounded.LocationOn,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = listing.pickupLocation,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Text(
          text = listing.description.ifBlank { "No additional description provided." },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )

        HorizontalDivider(
          modifier = Modifier.padding(top = 4.dp),
          color = MaterialTheme.colorScheme.outlineVariant,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = Icons.Rounded.Person,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = "${listing.sellerName} • ${listing.sellerCampus}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          if (isOwnerView) {
            Text(
              text = listing.status.uppercase(),
              style = MaterialTheme.typography.labelSmall,
              color = if (isSold) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
            )
          }
        }
      }
    }
  }
}

@Composable
fun SearchAndFilterHeader(
  filterState: ListingFilterState,
  categoryCounts: Map<ListingCategory, Int>,
  totalAvailableCount: Int,
  filteredCount: Int,
  onSearchQueryChange: (String) -> Unit,
  onCategorySelect: (ListingCategory?) -> Unit,
  onOpenFilterSheet: () -> Unit,
  onClearAllFilters: () -> Unit,
  onRemoveCondition: (ListingCondition) -> Unit,
  onClearPriceBracket: () -> Unit,
  onClearCampusFilter: () -> Unit,
  onResetSort: () -> Unit,
  onToggleIncludeSold: () -> Unit,
) {
  val focusManager = LocalFocusManager.current

  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      OutlinedTextField(
        value = filterState.query,
        onValueChange = onSearchQueryChange,
        modifier = Modifier
          .weight(1f)
          .testTag("search_listings_input"),
        placeholder = {
          Text(
            text = "Search books, pens, sellers, campus…",
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        leadingIcon = {
          Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = "Search listings",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        },
        trailingIcon = {
          if (filterState.query.isNotEmpty()) {
            IconButton(
              onClick = { onSearchQueryChange("") },
              modifier = Modifier.testTag("clear_search_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Clear search",
              )
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        colors = OutlinedTextFieldDefaults.colors(
          focusedContainerColor = MaterialTheme.colorScheme.surface,
          unfocusedContainerColor = MaterialTheme.colorScheme.surface,
          focusedBorderColor = MaterialTheme.colorScheme.primary,
          unfocusedBorderColor = MaterialTheme.colorScheme.outline,
        ),
      )

      BadgedBox(
        badge = {
          if (filterState.activeAdvancedFilterCount > 0) {
            Badge(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
              Text(filterState.activeAdvancedFilterCount.toString())
            }
          }
        }
      ) {
        Surface(
          onClick = onOpenFilterSheet,
          modifier = Modifier
            .height(54.dp)
            .testTag("open_filters_button"),
          shape = RoundedCornerShape(16.dp),
          color = if (filterState.activeAdvancedFilterCount > 0) {
            MaterialTheme.colorScheme.primaryContainer
          } else {
            MaterialTheme.colorScheme.surface
          },
          border = BorderStroke(
            width = 1.dp,
            color = if (filterState.activeAdvancedFilterCount > 0) {
              MaterialTheme.colorScheme.primary
            } else {
              MaterialTheme.colorScheme.outline
            },
          ),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Tune,
              contentDescription = "Filter and sort options",
              tint = if (filterState.activeAdvancedFilterCount > 0) {
                MaterialTheme.colorScheme.onPrimaryContainer
              } else {
                MaterialTheme.colorScheme.onSurface
              },
            )
            Text(
              text = "Filters",
              style = MaterialTheme.typography.labelLarge,
              color = if (filterState.activeAdvancedFilterCount > 0) {
                MaterialTheme.colorScheme.onPrimaryContainer
              } else {
                MaterialTheme.colorScheme.onSurface
              },
            )
          }
        }
      }
    }

    // Category filter chips with live item counts
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      FilterChip(
        selected = filterState.category == null,
        onClick = { onCategorySelect(null) },
        label = { Text("All ($totalAvailableCount)") },
        modifier = Modifier.testTag("category_chip_all"),
        shape = CircleShape,
        colors = FilterChipDefaults.filterChipColors(
          selectedContainerColor = MaterialTheme.colorScheme.primary,
          selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
        ),
      )

      ListingCategory.entries.forEach { category ->
        val count = categoryCounts[category] ?: 0
        val selected = filterState.category == category
        FilterChip(
          selected = selected,
          onClick = { onCategorySelect(if (selected) null else category) },
          leadingIcon = {
            Icon(
              imageVector = categoryIcon(category),
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
          },
          label = { Text("${category.label} ($count)") },
          modifier = Modifier.testTag("category_chip_${category.key.lowercase()}"),
          shape = CircleShape,
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
          ),
        )
      }
    }

    // Active filter summary & result count
    if (filterState.activeAdvancedFilterCount > 0 || filterState.query.isNotBlank()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (filterState.sortOption != SortOption.NEWEST) {
          RemovableFilterPill(
            label = filterState.sortOption.label,
            onRemove = onResetSort,
          )
        }
        if (filterState.priceBracket != PriceBracket.ANY) {
          RemovableFilterPill(
            label = filterState.priceBracket.label,
            onRemove = onClearPriceBracket,
          )
        }
        filterState.conditions.forEach { cond ->
          RemovableFilterPill(
            label = cond.label,
            onRemove = { onRemoveCondition(cond) },
          )
        }
        if (filterState.campusFilter.isNotBlank()) {
          RemovableFilterPill(
            label = "Campus: ${filterState.campusFilter}",
            onRemove = onClearCampusFilter,
          )
        }
        if (filterState.includeSold) {
          RemovableFilterPill(
            label = "Includes sold",
            onRemove = onToggleIncludeSold,
          )
        }
        TextButton(
          onClick = onClearAllFilters,
          modifier = Modifier.testTag("clear_all_filters_button"),
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
        ) {
          Text("Reset all")
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Showing $filteredCount of $totalAvailableCount campus listings",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
      ) {
        Text(
          text = "Visible to everyone",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSecondaryContainer,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
      }
    }
  }
}

@Composable
private fun RemovableFilterPill(
  label: String,
  onRemove: () -> Unit,
) {
  InputChip(
    selected = true,
    onClick = onRemove,
    label = { Text(label, style = MaterialTheme.typography.labelMedium) },
    trailingIcon = {
      Icon(
        imageVector = Icons.Rounded.Close,
        contentDescription = "Remove $label filter",
        modifier = Modifier.size(16.dp),
      )
    },
    shape = CircleShape,
  )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilterBottomSheet(
  filterState: ListingFilterState,
  availableCampuses: List<String>,
  matchingCount: Int,
  onDismiss: () -> Unit,
  onSortSelect: (SortOption) -> Unit,
  onPriceBracketSelect: (PriceBracket) -> Unit,
  onToggleCondition: (ListingCondition) -> Unit,
  onCampusSelect: (String) -> Unit,
  onIncludeSoldChange: (Boolean) -> Unit,
  onResetAll: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.FilterList,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "Search Filters & Sort",
            style = MaterialTheme.typography.titleLarge,
          )
        }
        TextButton(
          onClick = onResetAll,
          modifier = Modifier.testTag("sheet_reset_filters_button"),
        ) {
          Text("Reset All")
        }
      }

      // Sort Options
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.Sort,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(18.dp),
          )
          Text("Sort by", style = MaterialTheme.typography.titleSmall)
        }
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          SortOption.entries.forEach { option ->
            val selected = filterState.sortOption == option
            FilterChip(
              selected = selected,
              onClick = { onSortSelect(option) },
              leadingIcon = if (selected) {
                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
              } else null,
              label = { Text(option.label) },
              modifier = Modifier.testTag("sort_chip_${option.name.lowercase()}"),
              shape = CircleShape,
            )
          }
        }
      }

      // Price Brackets
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Price in ₹ Rupees", style = MaterialTheme.typography.titleSmall)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          PriceBracket.entries.forEach { bracket ->
            val selected = filterState.priceBracket == bracket
            FilterChip(
              selected = selected,
              onClick = { onPriceBracketSelect(bracket) },
              leadingIcon = if (selected) {
                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
              } else null,
              label = { Text(bracket.label) },
              modifier = Modifier.testTag("price_chip_${bracket.name.lowercase()}"),
              shape = CircleShape,
            )
          }
        }
      }

      // Condition Multi-select
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Item Condition", style = MaterialTheme.typography.titleSmall)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ListingCondition.entries.forEach { cond ->
            val selected = cond in filterState.conditions
            FilterChip(
              selected = selected,
              onClick = { onToggleCondition(cond) },
              leadingIcon = if (selected) {
                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
              } else null,
              label = { Text(cond.label) },
              modifier = Modifier.testTag("condition_chip_${cond.name.lowercase()}"),
              shape = CircleShape,
            )
          }
        }
      }

      // Campus / Hostel Filter
      if (availableCampuses.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Campus / Hostel", style = MaterialTheme.typography.titleSmall)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FilterChip(
              selected = filterState.campusFilter.isBlank(),
              onClick = { onCampusSelect("") },
              label = { Text("All Campuses") },
              shape = CircleShape,
            )
            availableCampuses.forEach { campus ->
              val selected = filterState.campusFilter.equals(campus, ignoreCase = true)
              FilterChip(
                selected = selected,
                onClick = { onCampusSelect(if (selected) "" else campus) },
                label = { Text(campus) },
                shape = CircleShape,
              )
            }
          }
        }
      }

      // Include sold switch
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Include sold items", style = MaterialTheme.typography.titleSmall)
          Text(
            text = "Show items already marked as sold by sellers",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = filterState.includeSold,
          onCheckedChange = onIncludeSoldChange,
          modifier = Modifier.testTag("include_sold_switch"),
        )
      }

      Button(
        onClick = onDismiss,
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .testTag("apply_filters_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        Text(
          text = "Show $matchingCount ${if (matchingCount == 1) "item" else "items"}",
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
  }
}

@Composable
fun EmptyMarketplaceState(
  title: String,
  subtitle: String,
  actionLabel: String,
  onAction: () -> Unit,
  isFilteredEmpty: Boolean = false,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp, vertical = 36.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.size(64.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = if (isFilteredEmpty) Icons.Rounded.SearchOff else Icons.AutoMirrored.Rounded.MenuBook,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(30.dp),
          )
        }
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      OutlinedButton(
        onClick = onAction,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.testTag("empty_state_action_button"),
      ) {
        Text(actionLabel)
      }
    }
  }
}
