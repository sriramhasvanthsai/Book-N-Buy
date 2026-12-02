package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.EditLocationAlt
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.MarketplaceRepository
import com.example.data.attemptAutoSignIn
import com.example.data.signOut
import com.example.model.Listing
import com.example.model.UiState
import com.example.ui.screens.AdminDashboardSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CampusProfileDialog
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.ListingDetailSheet
import com.example.ui.screens.MyItemsScreen
import com.example.ui.screens.PostListingSheet
import com.example.viewmodel.MarketplaceViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

enum class MainTab(val label: String) {
  EXPLORE("Explore"),
  MY_ITEMS("My Items"),
  CHATS("Chats"),
}

@Composable
fun BookNBuyApp(auth: FirebaseAuth = Firebase.auth) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var currentUser by remember { mutableStateOf(auth.currentUser) }

  DisposableEffect(auth) {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
      currentUser = firebaseAuth.currentUser
    }
    auth.addAuthStateListener(listener)
    onDispose { auth.removeAuthStateListener(listener) }
  }

  LaunchedEffect(Unit) {
    if (auth.currentUser == null) {
      attemptAutoSignIn(
        context = context,
        credentialManager = credentialManager,
        onAuthSuccess = { currentUser = auth.currentUser },
        onUnauthenticated = {},
        scope = scope,
      )
    }
  }

  val user = currentUser
  if (user == null) {
    AuthScreen(
      onAuthSuccess = { currentUser = auth.currentUser }
    )
  } else {
    val uid = user.uid
    key(uid) {
      val viewModel: MarketplaceViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
          initializer {
            val app = checkNotNull(this[APPLICATION_KEY]) {
              "APPLICATION_KEY missing from CreationExtras"
            }
            val databaseId = app.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            MarketplaceViewModel(
              repository = MarketplaceRepository(db, auth),
              currentUserId = uid,
              authDisplayName = user.displayName ?: "Student",
              authEmail = user.email ?: "",
              authEmailVerified = user.isEmailVerified,
            )
          }
        },
      )

      MainMarketplaceShell(
        viewModel = viewModel,
        onSignOut = {
          signOut(
            credentialManager = credentialManager,
            scope = scope,
            onSignOutComplete = { currentUser = null },
          )
        },
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainMarketplaceShell(
  viewModel: MarketplaceViewModel,
  onSignOut: () -> Unit,
) {
  var activeTab by rememberSaveable { mutableStateOf(MainTab.EXPLORE) }
  var selectedListing by remember { mutableStateOf<Listing?>(null) }
  var showPostSheet by rememberSaveable { mutableStateOf(false) }
  var showCampusDialog by rememberSaveable { mutableStateOf(false) }
  var showAdminSheet by rememberSaveable { mutableStateOf(false) }

  val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
  val allPublicListings by viewModel.allPublicListings.collectAsStateWithLifecycle()
  val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
  val filteredListingsState by viewModel.filteredListingsState.collectAsStateWithLifecycle()
  val filterState by viewModel.filterState.collectAsStateWithLifecycle()
  val myListingsState by viewModel.myListingsState.collectAsStateWithLifecycle()
  val chatsState by viewModel.chatsState.collectAsStateWithLifecycle()
  val selectedChatId by viewModel.selectedChatId.collectAsStateWithLifecycle()
  val activeMessagesState by viewModel.activeMessagesState.collectAsStateWithLifecycle()
  val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
  val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(snackbarMessage) {
    val msg = snackbarMessage
    if (!msg.isNullOrBlank()) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearSnackbar()
    }
  }

  val chatCount = (chatsState as? UiState.Success)?.data?.size ?: 0
  val displayName = userProfile?.displayName?.takeIf { it.isNotBlank() } ?: viewModel.authDisplayName
  val campusLabel = userProfile?.campus?.takeIf { it.isNotBlank() } ?: "Set Campus"

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      snackbarHost = {
        SnackbarHost(
          hostState = snackbarHostState,
          modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
        )
      },
      topBar = {
        TopAppBar(
          windowInsets = WindowInsets.statusBars,
          colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
          ),
          title = {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(38.dp)
                  .clip(RoundedCornerShape(11.dp))
                  .background(MaterialTheme.colorScheme.secondary),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.AutoStories,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSecondary,
                  modifier = Modifier.size(20.dp),
                )
              }
              Column {
                Text(
                  text = "BookNBuy",
                  style = MaterialTheme.typography.titleLarge,
                )
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                  modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { showCampusDialog = true }
                    .testTag("edit_campus_button"),
                ) {
                  Text(
                    text = "$displayName • $campusLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Icon(
                    imageVector = Icons.Rounded.EditLocationAlt,
                    contentDescription = "Edit campus profile",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(13.dp),
                  )
                }
              }
            }
          },
          actions = {
            if (isAdmin) {
              Surface(
                onClick = { showAdminSheet = true },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier
                  .padding(end = 4.dp)
                  .testTag("admin_dashboard_button"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.AdminPanelSettings,
                    contentDescription = "Open Admin Panel",
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = "Admin",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                  )
                }
              }
            }
            IconButton(
              onClick = onSignOut,
              modifier = Modifier.testTag("sign_out_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.Logout,
                contentDescription = "Sign out",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          },
        )
      },
      floatingActionButton = {
        if (activeTab != MainTab.CHATS) {
          ExtendedFloatingActionButton(
            onClick = { showPostSheet = true },
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text("Post Item") },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = CircleShape,
            modifier = Modifier
              .then(if (useRail) Modifier.windowInsetsPadding(WindowInsets.navigationBars) else Modifier)
              .testTag("post_item_fab"),
          )
        }
      },
      bottomBar = {
        if (!useRail) {
          NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            windowInsets = WindowInsets.navigationBars,
          ) {
            MainTab.entries.forEach { tab ->
              val selected = activeTab == tab
              NavigationBarItem(
                selected = selected,
                onClick = { activeTab = tab },
                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                icon = {
                  TabIcon(tab = tab, selected = selected, chatCount = chatCount)
                },
                label = { Text(tab.label) },
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (useRail) {
          NavigationRail(
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier
              .fillMaxHeight()
              .windowInsetsPadding(WindowInsets.navigationBars),
          ) {
            Spacer(modifier = Modifier.size(12.dp))
            MainTab.entries.forEach { tab ->
              val selected = activeTab == tab
              NavigationRailItem(
                selected = selected,
                onClick = { activeTab = tab },
                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}"),
                icon = {
                  TabIcon(tab = tab, selected = selected, chatCount = chatCount)
                },
                label = { Text(tab.label) },
              )
            }
          }
        }

        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
        ) {
          when (activeTab) {
            MainTab.EXPLORE -> ExploreScreen(
              listingsState = filteredListingsState,
              filterState = filterState,
              onSearchQueryChange = viewModel::setSearchQuery,
              onCategorySelect = viewModel::setCategory,
              onToggleCondition = viewModel::toggleCondition,
              onPriceBracketSelect = viewModel::setPriceBracket,
              onCampusSelect = viewModel::setCampusFilter,
              onIncludeSoldChange = viewModel::setIncludeSold,
              onSortSelect = viewModel::setSortOption,
              onClearAllFilters = viewModel::clearAllFilters,
              onListingClick = { selectedListing = it },
              onOpenPostDialog = { showPostSheet = true },
            )

            MainTab.MY_ITEMS -> MyItemsScreen(
              myListingsState = myListingsState,
              onListingClick = { selectedListing = it },
              onOpenPostDialog = { showPostSheet = true },
            )

            MainTab.CHATS -> ChatsScreen(
              currentUserId = viewModel.currentUserId,
              chatsState = chatsState,
              selectedChatId = selectedChatId,
              messagesState = activeMessagesState,
              onSelectChat = viewModel::selectChat,
              onSendMessage = viewModel::sendMessage,
              onExploreClick = { activeTab = MainTab.EXPLORE },
            )
          }
        }
      }
    }
  }

  val activeListing = selectedListing
  if (activeListing != null) {
    ListingDetailSheet(
      listing = activeListing,
      currentUserId = viewModel.currentUserId,
      isAdmin = isAdmin,
      isSubmitting = isSubmitting,
      onDismiss = { selectedListing = null },
      onToggleStatus = { item ->
        viewModel.toggleListingStatus(item) { selectedListing = null }
      },
      onDelete = { listingId ->
        viewModel.deleteListing(listingId) { selectedListing = null }
      },
      onMessageSeller = { item ->
        viewModel.startOrOpenChat(item) {
          selectedListing = null
          activeTab = MainTab.CHATS
        }
      },
    )
  }

  if (showAdminSheet && isAdmin) {
    AdminDashboardSheet(
      listings = allPublicListings,
      isSubmitting = isSubmitting,
      onDismiss = { showAdminSheet = false },
      onToggleStatus = { item -> viewModel.toggleListingStatus(item) },
      onDelete = { listingId -> viewModel.deleteListing(listingId) },
    )
  }

  if (showPostSheet) {
    PostListingSheet(
      defaultCampus = userProfile?.campus ?: "",
      isSubmitting = isSubmitting,
      onDismiss = { showPostSheet = false },
      onPublish = { title, category, price, condition, pickup, desc, imageData ->
        viewModel.publishListing(
          title = title,
          category = category,
          priceInRupees = price,
          condition = condition,
          pickupLocation = pickup,
          description = desc,
          imageData = imageData,
          onSuccess = {
            showPostSheet = false
            activeTab = MainTab.EXPLORE
          },
        )
      },
    )
  }

  if (showCampusDialog) {
    CampusProfileDialog(
      initialName = displayName,
      initialCampus = userProfile?.campus ?: "",
      isSubmitting = isSubmitting,
      onDismiss = { showCampusDialog = false },
      onSave = { name, campus ->
        viewModel.updateCampusProfile(name, campus) {
          showCampusDialog = false
        }
      },
    )
  }
}

@Composable
private fun TabIcon(tab: MainTab, selected: Boolean, chatCount: Int) {
  when (tab) {
    MainTab.EXPLORE -> Icon(
      imageVector = if (selected) Icons.Rounded.Explore else Icons.Outlined.Explore,
      contentDescription = tab.label,
    )
    MainTab.MY_ITEMS -> Icon(
      imageVector = if (selected) Icons.Rounded.Inventory2 else Icons.Outlined.Inventory2,
      contentDescription = tab.label,
    )
    MainTab.CHATS -> BadgedBox(
      badge = {
        if (chatCount > 0) {
          Badge(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ) {
            Text(chatCount.toString())
          }
        }
      }
    ) {
      Icon(
        imageVector = if (selected) Icons.AutoMirrored.Rounded.Chat else Icons.AutoMirrored.Outlined.Chat,
        contentDescription = tab.label,
      )
    }
  }
}
