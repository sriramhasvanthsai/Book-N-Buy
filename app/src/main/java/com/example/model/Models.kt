package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ListingCategory(val key: String, val label: String) {
  BOOKS("BOOKS", "Books"),
  STATIONERY("STATIONERY", "Stationery"),
  OTHER("OTHER", "Other");

  companion object {
    fun fromKey(raw: String): ListingCategory =
      entries.firstOrNull { it.key == raw } ?: OTHER
  }
}

enum class ListingCondition(val label: String) {
  BRAND_NEW("Brand New"),
  LIKE_NEW("Like New"),
  GOOD("Good"),
  WELL_USED("Well Used");

  companion object {
    fun fromLabel(raw: String): ListingCondition =
      entries.firstOrNull { it.label == raw } ?: GOOD
  }
}

enum class SortOption(val label: String) {
  NEWEST("Newest First"),
  PRICE_LOW_HIGH("Price: Low to High"),
  PRICE_HIGH_LOW("Price: High to Low"),
}

enum class PriceBracket(val label: String, val maxRupees: Long?) {
  ANY("Any Price", null),
  FREE("Free Only", 0L),
  UNDER_100("Under ₹100", 100L),
  UNDER_300("Under ₹300", 300L),
  UNDER_500("Under ₹500", 500L),
  UNDER_1000("Under ₹1,000", 1000L),
}

data class ListingFilterState(
  val query: String = "",
  val category: ListingCategory? = null,
  val conditions: Set<ListingCondition> = emptySet(),
  val priceBracket: PriceBracket = PriceBracket.ANY,
  val campusFilter: String = "",
  val includeSold: Boolean = false,
  val sortOption: SortOption = SortOption.NEWEST,
) {
  val activeAdvancedFilterCount: Int
    get() =
      (if (conditions.isNotEmpty()) 1 else 0) +
        (if (priceBracket != PriceBracket.ANY) 1 else 0) +
        (if (campusFilter.isNotBlank()) 1 else 0) +
        (if (includeSold) 1 else 0) +
        (if (sortOption != SortOption.NEWEST) 1 else 0)

  val hasAnyFilter: Boolean
    get() = query.isNotBlank() || category != null || activeAdvancedFilterCount > 0
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "",
  val email: String = "",
  val campus: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Listing(
  @DocumentId val id: String = "",
  val sellerId: String = "",
  val sellerName: String = "",
  val sellerCampus: String = "",
  val title: String = "",
  val category: String = ListingCategory.BOOKS.key,
  val priceInRupees: Long = 0L,
  val condition: String = ListingCondition.GOOD.label,
  val pickupLocation: String = "",
  val description: String = "",
  val status: String = STATUS_AVAILABLE,
  val visibility: String = VISIBILITY_PUBLIC,
  val imageData: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  companion object {
    const val STATUS_AVAILABLE = "available"
    const val STATUS_SOLD = "sold"
    const val VISIBILITY_PUBLIC = "public"
  }
}

@Keep
@IgnoreExtraProperties
data class ChatThread(
  @DocumentId val id: String = "",
  val listingId: String = "",
  val listingTitle: String = "",
  val listingPrice: Long = 0L,
  val sellerId: String = "",
  val sellerName: String = "",
  val buyerId: String = "",
  val buyerName: String = "",
  val participantIds: List<String> = emptyList(),
  val lastMessageText: String = "",
  val lastMessageSenderId: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
  @DocumentId val id: String = "",
  val senderId: String = "",
  val senderName: String = "",
  val text: String = "",
  val participantIds: List<String> = emptyList(),
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AdminEntry(
  @DocumentId val id: String = "",
  val userId: String = "",
  val email: String = "",
  val role: String = "admin",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

object AdminConstants {
  const val BOOTSTRAP_ADMIN_EMAIL = "sriramhasvanthsai@gmail.com"
}

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}
