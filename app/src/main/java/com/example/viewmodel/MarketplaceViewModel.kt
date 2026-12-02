package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MarketplaceRepository
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.Listing
import com.example.model.ListingCategory
import com.example.model.ListingCondition
import com.example.model.ListingFilterState
import com.example.model.PriceBracket
import com.example.model.SortOption
import com.example.model.UiState
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FilteredListingsResult(
  val items: List<Listing>,
  val totalAvailableCount: Int,
  val categoryCounts: Map<ListingCategory, Int>,
  val availableCampuses: List<String>,
)

@OptIn(ExperimentalCoroutinesApi::class)
class MarketplaceViewModel(
  private val repository: MarketplaceRepository,
  val currentUserId: String,
  val authDisplayName: String,
  val authEmail: String,
  val authEmailVerified: Boolean = false,
) : ViewModel() {

  private val _filterState = MutableStateFlow(ListingFilterState())
  val filterState: StateFlow<ListingFilterState> = _filterState.asStateFlow()

  private val _selectedChatId = MutableStateFlow<String?>(null)
  val selectedChatId: StateFlow<String?> = _selectedChatId.asStateFlow()

  private val _isSubmitting = MutableStateFlow(false)
  val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

  private val _snackbarMessage = MutableStateFlow<String?>(null)
  val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

  init {
    viewModelScope.launch {
      repository.ensureUserProfile(
        displayName = authDisplayName,
        email = authEmail,
      )
    }
  }

  val isAdmin: StateFlow<Boolean> = repository
    .observeIsAdmin(currentUserId, authEmail, authEmailVerified)
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = authEmailVerified && authEmail.equals("sriramhasvanthsai@gmail.com", ignoreCase = true),
    )

  val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
    .catch { error ->
      val firestoreError = unwrapFirestoreException(error)
      if (firestoreError == null && error is CancellationException) throw error
      Log.w(TAG, "Error observing profile", firestoreError ?: error)
      emit(null)
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = null,
    )

  private val publicListingsState: StateFlow<UiState<List<Listing>>> = repository.observePublicListings()
    .map<List<Listing>, UiState<List<Listing>>> { UiState.Success(it) }
    .catch { error ->
      val firestoreError = unwrapFirestoreException(error)
      if (firestoreError == null && error is CancellationException) throw error
      val rootError = firestoreError ?: error
      Log.w(TAG, "Error observing public listings", rootError)
      emit(UiState.Error(rootError.message ?: "Failed to load campus listings"))
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = UiState.Loading,
    )

  val allPublicListings: StateFlow<List<Listing>> = publicListingsState
    .map { state ->
      (state as? UiState.Success)?.data?.sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
        ?: emptyList()
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = emptyList(),
    )

  val filteredListingsState: StateFlow<UiState<FilteredListingsResult>> =
    combine(publicListingsState, _filterState) { listingsUiState, filter ->
      when (listingsUiState) {
        is UiState.Loading -> UiState.Loading
        is UiState.Error -> UiState.Error(listingsUiState.message)
        is UiState.Success -> {
          val allListings = listingsUiState.data
          val basePool = if (filter.includeSold) {
            allListings
          } else {
            allListings.filter { it.status == Listing.STATUS_AVAILABLE }
          }

          val categoryCounts = ListingCategory.entries.associateWith { cat ->
            basePool.count { it.category == cat.key }
          }

          val campuses = basePool
            .mapNotNull { it.sellerCampus.trim().takeIf(String::isNotBlank) }
            .distinct()
            .sorted()

          val query = filter.query.trim().lowercase()
          val filtered = basePool.filter { item ->
            val categoryOk = filter.category == null || item.category == filter.category.key
            val conditionOk = filter.conditions.isEmpty() ||
              filter.conditions.any { it.label == item.condition }
            val priceOk = when (val max = filter.priceBracket.maxRupees) {
              null -> true
              0L -> item.priceInRupees == 0L
              else -> item.priceInRupees <= max
            }
            val campusOk = filter.campusFilter.isBlank() ||
              item.sellerCampus.equals(filter.campusFilter, ignoreCase = true)
            val queryOk = query.isEmpty() ||
              item.title.lowercase().contains(query) ||
              item.description.lowercase().contains(query) ||
              item.sellerName.lowercase().contains(query) ||
              item.sellerCampus.lowercase().contains(query) ||
              item.pickupLocation.lowercase().contains(query)

            categoryOk && conditionOk && priceOk && campusOk && queryOk
          }

          val sorted = when (filter.sortOption) {
            SortOption.NEWEST -> filtered.sortedWith(
              compareByDescending<Listing> { it.createdAt?.seconds ?: Long.MAX_VALUE }
                .thenByDescending { it.createdAt?.nanoseconds ?: Int.MAX_VALUE }
            )
            SortOption.PRICE_LOW_HIGH -> filtered.sortedBy { it.priceInRupees }
            SortOption.PRICE_HIGH_LOW -> filtered.sortedByDescending { it.priceInRupees }
          }

          UiState.Success(
            FilteredListingsResult(
              items = sorted,
              totalAvailableCount = basePool.size,
              categoryCounts = categoryCounts,
              availableCampuses = campuses,
            )
          )
        }
      }
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = UiState.Loading,
    )

  val myListingsState: StateFlow<UiState<List<Listing>>> = repository.observeMyListings(currentUserId)
    .map<List<Listing>, UiState<List<Listing>>> { UiState.Success(it) }
    .catch { error ->
      val firestoreError = unwrapFirestoreException(error)
      if (firestoreError == null && error is CancellationException) throw error
      val rootError = firestoreError ?: error
      Log.w(TAG, "Error observing my listings", rootError)
      emit(UiState.Error(rootError.message ?: "Failed to load your listings"))
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = UiState.Loading,
    )

  val chatsState: StateFlow<UiState<List<ChatThread>>> = repository.observeMyChats(currentUserId)
    .map<List<ChatThread>, UiState<List<ChatThread>>> { UiState.Success(it) }
    .catch { error ->
      val firestoreError = unwrapFirestoreException(error)
      if (firestoreError == null && error is CancellationException) throw error
      val rootError = firestoreError ?: error
      Log.w(TAG, "Error observing chats", rootError)
      emit(UiState.Error(rootError.message ?: "Failed to load private chats"))
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = UiState.Loading,
    )

  val activeMessagesState: StateFlow<UiState<List<ChatMessage>>> = _selectedChatId
    .flatMapLatest { chatId ->
      if (chatId.isNullOrBlank()) {
        flowOf(UiState.Success(emptyList()))
      } else {
        repository.observeMessages(chatId, currentUserId)
          .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
          .catch { error ->
            val firestoreError = unwrapFirestoreException(error)
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing messages", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load messages"))
          }
      }
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = UiState.Loading,
    )

  fun setSearchQuery(query: String) {
    _filterState.update { it.copy(query = query) }
  }

  fun setCategory(category: ListingCategory?) {
    _filterState.update { it.copy(category = category) }
  }

  fun toggleCondition(condition: ListingCondition) {
    _filterState.update { state ->
      val next = if (condition in state.conditions) {
        state.conditions - condition
      } else {
        state.conditions + condition
      }
      state.copy(conditions = next)
    }
  }

  fun setPriceBracket(bracket: PriceBracket) {
    _filterState.update { it.copy(priceBracket = bracket) }
  }

  fun setCampusFilter(campus: String) {
    _filterState.update { it.copy(campusFilter = campus) }
  }

  fun setIncludeSold(includeSold: Boolean) {
    _filterState.update { it.copy(includeSold = includeSold) }
  }

  fun setSortOption(sortOption: SortOption) {
    _filterState.update { it.copy(sortOption = sortOption) }
  }

  fun clearAllFilters() {
    _filterState.value = ListingFilterState()
  }

  fun selectChat(chatId: String?) {
    _selectedChatId.value = chatId
  }

  fun clearSnackbar() {
    _snackbarMessage.value = null
  }

  fun updateCampusProfile(displayName: String, campus: String, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      _isSubmitting.value = true
      val result = repository.updateUserProfile(displayName, campus)
      _isSubmitting.value = false
      result.fold(
        onSuccess = {
          _snackbarMessage.value = "Campus profile updated"
          onSuccess()
        },
        onFailure = { err ->
          _snackbarMessage.value = err.localizedMessage ?: "Could not update profile"
        },
      )
    }
  }

  fun publishListing(
    title: String,
    category: ListingCategory,
    priceInRupees: Long,
    condition: ListingCondition,
    pickupLocation: String,
    description: String,
    imageData: String?,
    onSuccess: () -> Unit,
  ) {
    viewModelScope.launch {
      _isSubmitting.value = true
      val profile = userProfile.value
      val sellerName = profile?.displayName?.takeIf { it.isNotBlank() }
        ?: authDisplayName.ifBlank { "Student" }
      val sellerCampus = profile?.campus?.takeIf { it.isNotBlank() }
        ?: "Main Campus"

      val result = repository.createListing(
        sellerName = sellerName,
        sellerCampus = sellerCampus,
        title = title,
        category = category,
        priceInRupees = priceInRupees,
        condition = condition,
        pickupLocation = pickupLocation,
        description = description,
        imageData = imageData,
      )
      _isSubmitting.value = false
      result.fold(
        onSuccess = {
          _snackbarMessage.value = "Listing published to campus feed"
          onSuccess()
        },
        onFailure = { err ->
          _snackbarMessage.value = err.localizedMessage ?: "Failed to publish listing"
        },
      )
    }
  }

  fun toggleListingStatus(listing: Listing, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      _isSubmitting.value = true
      val nextStatus = if (listing.status == Listing.STATUS_SOLD) {
        Listing.STATUS_AVAILABLE
      } else {
        Listing.STATUS_SOLD
      }
      val result = repository.updateListingStatus(listing.id, nextStatus)
      _isSubmitting.value = false
      result.fold(
        onSuccess = {
          _snackbarMessage.value = if (nextStatus == Listing.STATUS_SOLD) {
            "Marked as sold"
          } else {
            "Marked as available"
          }
          onSuccess()
        },
        onFailure = { err ->
          _snackbarMessage.value = err.localizedMessage ?: "Failed to update listing"
        },
      )
    }
  }

  fun deleteListing(listingId: String, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      _isSubmitting.value = true
      val result = repository.deleteListing(listingId)
      _isSubmitting.value = false
      result.fold(
        onSuccess = {
          _snackbarMessage.value = "Listing removed"
          onSuccess()
        },
        onFailure = { err ->
          _snackbarMessage.value = err.localizedMessage ?: "Failed to delete listing"
        },
      )
    }
  }

  fun startOrOpenChat(listing: Listing, onChatOpened: (String) -> Unit) {
    viewModelScope.launch {
      _isSubmitting.value = true
      val buyerName = userProfile.value?.displayName?.takeIf { it.isNotBlank() }
        ?: authDisplayName.ifBlank { "Student" }
      val result = repository.startOrOpenChat(listing, buyerName)
      _isSubmitting.value = false
      result.fold(
        onSuccess = { chatId ->
          _selectedChatId.value = chatId
          onChatOpened(chatId)
        },
        onFailure = { err ->
          _snackbarMessage.value = err.localizedMessage ?: "Could not open private chat"
        },
      )
    }
  }

  fun sendMessage(chat: ChatThread, text: String, onSent: () -> Unit = {}) {
    viewModelScope.launch {
      val senderName = userProfile.value?.displayName?.takeIf { it.isNotBlank() }
        ?: authDisplayName.ifBlank { "Student" }
      val result = repository.sendMessage(
        chatId = chat.id,
        participantIds = chat.participantIds,
        senderName = senderName,
        text = text,
      )
      result.fold(
        onSuccess = { onSent() },
        onFailure = { err ->
          _snackbarMessage.value = err.localizedMessage ?: "Failed to send message"
        },
      )
    }
  }

  private fun unwrapFirestoreException(error: Throwable): FirebaseFirestoreException? {
    return generateSequence(error) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()
  }

  private companion object {
    const val TAG = "MarketplaceVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
