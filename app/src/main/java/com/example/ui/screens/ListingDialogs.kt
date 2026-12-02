package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.Listing
import com.example.model.ListingCategory
import com.example.model.ListingCondition
import com.example.util.compressUriToDataUri
import com.example.util.decodeDataUriToBitmap
import com.example.util.formatRupees
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListingDetailSheet(
  listing: Listing,
  currentUserId: String,
  isAdmin: Boolean,
  isSubmitting: Boolean,
  onDismiss: () -> Unit,
  onToggleStatus: (Listing) -> Unit,
  onDelete: (String) -> Unit,
  onMessageSeller: (Listing) -> Unit,
) {
  val isOwner = listing.sellerId == currentUserId
  val isSold = listing.status == Listing.STATUS_SOLD
  val category = remember(listing.category) { ListingCategory.fromKey(listing.category) }
  val decodedBitmap = remember(listing.imageData) { decodeDataUriToBitmap(listing.imageData) }
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var showDeleteConfirm by remember { mutableStateOf(false) }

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
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Text(
          text = listing.title,
          style = MaterialTheme.typography.headlineSmall,
          modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onDismiss) {
          Icon(Icons.Rounded.Close, contentDescription = "Close details")
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
          Text(
            text = category.label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
          )
        }
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
          Text(
            text = listing.condition,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
          )
        }
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primaryContainer,
        ) {
          Text(
            text = formatRupees(listing.priceInRupees),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
          )
        }
      }

      if (decodedBitmap != null) {
        Image(
          bitmap = decodedBitmap,
          contentDescription = listing.title,
          modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(16.dp)),
          contentScale = ContentScale.Crop,
        )
      }

      Text(
        text = listing.description.ifBlank { "No additional notes provided by the seller." },
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )

      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Person,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "Seller: ${listing.sellerName} (${listing.sellerCampus})",
              style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            )
          }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.LocationOn,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "Pickup: ${listing.pickupLocation}",
              style = MaterialTheme.typography.bodyMedium,
            )
          }
        }
      }

      if (!isOwner) {
        Button(
          onClick = { onMessageSeller(listing) },
          enabled = !isSubmitting,
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("message_seller_button"),
          shape = RoundedCornerShape(14.dp),
        ) {
          if (isSubmitting) {
            CircularProgressIndicator(
              modifier = Modifier.size(20.dp),
              color = MaterialTheme.colorScheme.onPrimary,
              strokeWidth = 2.dp,
            )
          } else {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.Chat,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text("Message Seller Privately")
          }
        }
      }

      if (isOwner || isAdmin) {
        if (!isOwner && isAdmin) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.AdminPanelSettings,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "Admin Moderation",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.secondary,
            )
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = { onToggleStatus(listing) },
            enabled = !isSubmitting,
            modifier = Modifier
              .weight(1f)
              .height(50.dp)
              .testTag("toggle_sold_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.secondary,
              contentColor = MaterialTheme.colorScheme.onSecondary,
            ),
          ) {
            Text(if (isSold) "Mark Available" else "Mark as Sold")
          }
          OutlinedButton(
            onClick = { showDeleteConfirm = true },
            enabled = !isSubmitting,
            modifier = Modifier
              .height(50.dp)
              .testTag("delete_listing_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.outlinedButtonColors(
              contentColor = MaterialTheme.colorScheme.error,
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
          ) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete listing")
          }
        }
      }
    }
  }

  if (showDeleteConfirm) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      title = { Text("Delete listing?") },
      text = { Text("This will permanently remove \"${listing.title}\" from the campus feed.") },
      confirmButton = {
        TextButton(
          onClick = {
            showDeleteConfirm = false
            onDelete(listing.id)
          }
        ) {
          Text("Delete", color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) {
          Text("Cancel")
        }
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PostListingSheet(
  defaultCampus: String,
  isSubmitting: Boolean,
  onDismiss: () -> Unit,
  onPublish: (
    title: String,
    category: ListingCategory,
    priceInRupees: Long,
    condition: ListingCondition,
    pickupLocation: String,
    description: String,
    imageData: String?,
  ) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var title by rememberSaveable { mutableStateOf("") }
  var category by rememberSaveable { mutableStateOf(ListingCategory.BOOKS) }
  var priceText by rememberSaveable { mutableStateOf("") }
  var condition by rememberSaveable { mutableStateOf(ListingCondition.GOOD) }
  var pickupLocation by rememberSaveable { mutableStateOf(defaultCampus) }
  var description by rememberSaveable { mutableStateOf("") }
  var imageData by remember { mutableStateOf<String?>(null) }
  var isProcessingImage by remember { mutableStateOf(false) }
  var validationError by remember { mutableStateOf<String?>(null) }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri: Uri? ->
    if (uri != null) {
      isProcessingImage = true
      validationError = null
      scope.launch {
        val compressed = withContext(Dispatchers.IO) {
          compressUriToDataUri(context, uri)
        }
        isProcessingImage = false
        if (compressed == null) {
          validationError = "Could not process that image. Please try another photo."
        } else {
          imageData = compressed
        }
      }
    }
  }

  val decodedPreview = remember(imageData) { decodeDataUriToBitmap(imageData) }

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
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Post Item for Sale", style = MaterialTheme.typography.headlineSmall)
        IconButton(onClick = onDismiss) {
          Icon(Icons.Rounded.Close, contentDescription = "Close post form")
        }
      }

      OutlinedTextField(
        value = title,
        onValueChange = { if (it.length <= 100) title = it },
        label = { Text("Item Title") },
        placeholder = { Text("e.g. Engineering Mathematics Vol. 1") },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("post_title_input"),
      )

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Category", style = MaterialTheme.typography.labelLarge)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ListingCategory.entries.forEach { cat ->
            FilterChip(
              selected = category == cat,
              onClick = { category = cat },
              label = { Text(cat.label) },
              shape = CircleShape,
            )
          }
        }
      }

      OutlinedTextField(
        value = priceText,
        onValueChange = { input ->
          if (input.all { it.isDigit() } && input.length <= 7) {
            priceText = input
          }
        },
        label = { Text("Price (₹ Rupees, 0 for Free)") },
        placeholder = { Text("250") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("post_price_input"),
      )

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Condition", style = MaterialTheme.typography.labelLarge)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          ListingCondition.entries.forEach { cond ->
            FilterChip(
              selected = condition == cond,
              onClick = { condition = cond },
              label = { Text(cond.label) },
              shape = CircleShape,
            )
          }
        }
      }

      OutlinedTextField(
        value = pickupLocation,
        onValueChange = { if (it.length <= 100) pickupLocation = it },
        label = { Text("Campus Pickup Location") },
        placeholder = { Text("e.g. Main Library Steps") },
        singleLine = true,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("post_pickup_input"),
      )

      OutlinedTextField(
        value = description,
        onValueChange = { if (it.length <= 600) description = it },
        label = { Text("Description (Optional)") },
        placeholder = { Text("Edition, highlights, accessories included…") },
        minLines = 3,
        maxLines = 4,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("post_description_input"),
      )

      // Optional photo picker (zero storage permission)
      if (decodedPreview != null) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
            .clip(RoundedCornerShape(14.dp)),
        ) {
          Image(
            bitmap = decodedPreview,
            contentDescription = "Selected item photo preview",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
          )
          Surface(
            onClick = { imageData = null },
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
            modifier = Modifier
              .align(Alignment.TopEnd)
              .padding(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = "Remove photo",
              modifier = Modifier.padding(6.dp),
            )
          }
        }
      } else {
        OutlinedButton(
          onClick = {
            photoPickerLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          },
          enabled = !isProcessingImage,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("pick_photo_button"),
          shape = RoundedCornerShape(14.dp),
        ) {
          if (isProcessingImage) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
            Spacer(modifier = Modifier.size(8.dp))
            Text("Preparing photo…")
          } else {
            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null)
            Spacer(modifier = Modifier.size(8.dp))
            Text("Add Photo (Optional)")
          }
        }
      }

      if (validationError != null) {
        Text(
          text = validationError ?: "",
          color = MaterialTheme.colorScheme.error,
          style = MaterialTheme.typography.bodySmall,
        )
      }

      Button(
        onClick = {
          val cleanTitle = title.trim()
          val cleanPickup = pickupLocation.trim()
          val parsedPrice = priceText.trim().toLongOrNull() ?: 0L
          when {
            cleanTitle.length < 2 -> validationError = "Please enter a title (at least 2 characters)."
            cleanPickup.length < 2 -> validationError = "Please enter a campus pickup location."
            parsedPrice < 0L || parsedPrice > 1_000_000L -> validationError = "Price must be between ₹0 and ₹10,00,000."
            else -> {
              validationError = null
              onPublish(
                cleanTitle,
                category,
                parsedPrice,
                condition,
                cleanPickup,
                description.trim(),
                imageData,
              )
            }
          }
        },
        enabled = !isSubmitting && !isProcessingImage,
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("publish_listing_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        if (isSubmitting) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            color = MaterialTheme.colorScheme.onPrimary,
            strokeWidth = 2.dp,
          )
        } else {
          Text("Publish Listing")
        }
      }
    }
  }
}

@Composable
fun CampusProfileDialog(
  initialName: String,
  initialCampus: String,
  isSubmitting: Boolean,
  onDismiss: () -> Unit,
  onSave: (displayName: String, campus: String) -> Unit,
) {
  var name by rememberSaveable(initialName) { mutableStateOf(initialName) }
  var campus by rememberSaveable(initialCampus) { mutableStateOf(initialCampus) }
  var error by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Student Campus Profile") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text = "Your name and campus/hostel help nearby students coordinate pickups.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = name,
          onValueChange = { if (it.length <= 60) name = it },
          label = { Text("Student Name") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_name_input"),
        )
        OutlinedTextField(
          value = campus,
          onValueChange = { if (it.length <= 80) campus = it },
          label = { Text("Campus / Hostel") },
          placeholder = { Text("e.g. North Hostel, Block B") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("profile_campus_input"),
        )
        if (error != null) {
          Text(
            text = error ?: "",
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val cleanName = name.trim()
          val cleanCampus = campus.trim()
          when {
            cleanName.isEmpty() -> error = "Please enter your name."
            cleanCampus.isEmpty() -> error = "Please enter your campus or hostel."
            else -> {
              error = null
              onSave(cleanName, cleanCampus)
            }
          }
        },
        enabled = !isSubmitting,
        modifier = Modifier.testTag("save_profile_button"),
      ) {
        Text("Save")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardSheet(
  listings: List<Listing>,
  isSubmitting: Boolean,
  onDismiss: () -> Unit,
  onToggleStatus: (Listing) -> Unit,
  onDelete: (String) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val totalCount = listings.size
  val activeCount = listings.count { it.status == Listing.STATUS_AVAILABLE }
  val soldCount = listings.count { it.status == Listing.STATUS_SOLD }
  val sellerCount = listings.map { it.sellerId }.distinct().size
  var pendingDelete by remember { mutableStateOf<Listing?>(null) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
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
            imageVector = Icons.Rounded.AdminPanelSettings,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
          )
          Text(
            text = "Admin Moderation",
            style = MaterialTheme.typography.headlineSmall,
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(Icons.Rounded.Close, contentDescription = "Close admin dashboard")
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        AdminStatCard("Total", totalCount.toString(), Modifier.weight(1f))
        AdminStatCard("Active", activeCount.toString(), Modifier.weight(1f))
        AdminStatCard("Sold", soldCount.toString(), Modifier.weight(1f))
        AdminStatCard("Sellers", sellerCount.toString(), Modifier.weight(1f))
      }

      Text(
        text = "All Campus Listings",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      if (listings.isEmpty()) {
        Text(
          text = "No listings posted on campus yet.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(vertical = 20.dp),
        )
      } else {
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .height(340.dp),
          contentPadding = PaddingValues(bottom = 12.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(listings, key = { it.id }) { item ->
            val isSold = item.status == Listing.STATUS_SOLD
            Card(
              shape = RoundedCornerShape(14.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(
                  modifier = Modifier.weight(1f),
                  verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                  Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                  )
                  Text(
                    text = "${formatRupees(item.priceInRupees)} • ${item.sellerName} • ${item.status.uppercase()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                  )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                  TextButton(
                    onClick = { onToggleStatus(item) },
                    enabled = !isSubmitting,
                  ) {
                    Text(if (isSold) "Reopen" else "Mark Sold")
                  }
                  IconButton(
                    onClick = { pendingDelete = item },
                    enabled = !isSubmitting,
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.DeleteOutline,
                      contentDescription = "Remove listing",
                      tint = MaterialTheme.colorScheme.error,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  val target = pendingDelete
  if (target != null) {
    AlertDialog(
      onDismissRequest = { pendingDelete = null },
      title = { Text("Remove listing as Admin?") },
      text = { Text("Permanently remove \"${target.title}\" posted by ${target.sellerName}?") },
      confirmButton = {
        TextButton(
          onClick = {
            pendingDelete = null
            onDelete(target.id)
          }
        ) {
          Text("Remove", color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDelete = null }) {
          Text("Cancel")
        }
      },
    )
  }
}

@Composable
private fun AdminStatCard(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.secondaryContainer,
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
      )
    }
  }
}

