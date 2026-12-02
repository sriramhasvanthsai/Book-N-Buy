package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AdminConstants
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.Listing
import com.example.model.ListingCategory
import com.example.model.ListingCondition
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MarketplaceRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
  }

  fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
    val uid = requireUserId()
    require(uid == userId) { "Refusing cross-user profile read." }
    val path = "users/$uid"
    emitAll(
      db.collection("users").document(uid)
        .snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          } else {
            null
          }
        }
        .catch { error ->
          logStreamErrorIfActive(error, OperationType.GET, path, uid)
          throw error
        }
    )
  }

  fun observeIsAdmin(userId: String, email: String, isEmailVerified: Boolean): Flow<Boolean> = flow {
    val uid = requireUserId()
    require(uid == userId) { "Refusing cross-user admin check." }
    val isBootstrapped = isEmailVerified &&
      email.equals(AdminConstants.BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
    if (isBootstrapped) {
      emit(true)
      return@flow
    }
    val path = "admins/$uid"
    emitAll(
      db.collection("admins").document(uid)
        .snapshots()
        .map { snapshot -> snapshot.exists() }
        .catch { error ->
          logStreamErrorIfActive(error, OperationType.GET, path, uid)
          emit(false)
        }
    )
  }

  suspend fun ensureUserProfile(
    displayName: String,
    email: String,
    campus: String = "",
  ): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
    return try {
      val uid = requireUserId()
      val docRef = db.collection("users").document(uid)
      docPath = docRef.path
      val safeName = displayName.trim().ifBlank { "Student" }.take(60)
      val safeEmail = email.trim().ifBlank { "$uid@student.local" }.take(120)
      val safeCampus = campus.trim().take(80)

      val existing = docRef.get().await()
      if (!existing.exists()) {
        val payload = mapOf(
          "userId" to uid,
          "displayName" to safeName,
          "email" to safeEmail,
          "campus" to safeCampus,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        docRef.set(payload).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateUserProfile(displayName: String, campus: String): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
    return try {
      val uid = requireUserId()
      val trimmedName = displayName.trim()
      val trimmedCampus = campus.trim()
      require(trimmedName.length in 1..60) { "Name must be 1 to 60 characters" }
      require(trimmedCampus.length in 1..80) { "Campus/Hostel must be 1 to 80 characters" }

      val docRef = db.collection("users").document(uid)
      docPath = docRef.path
      docRef.update(
        mapOf(
          "displayName" to trimmedName,
          "campus" to trimmedCampus,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  fun observePublicListings(): Flow<List<Listing>> = flow {
    val uid = requireUserId()
    val path = "listings"
    emitAll(
      db.collection("listings")
        .whereEqualTo("visibility", Listing.VISIBILITY_PUBLIC)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(Listing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          logStreamErrorIfActive(error, OperationType.LIST, path, uid)
          throw error
        }
    )
  }

  fun observeMyListings(userId: String): Flow<List<Listing>> = flow {
    val uid = requireUserId()
    require(uid == userId) { "Refusing cross-user listings read." }
    val path = "listings"
    emitAll(
      db.collection("listings")
        .whereEqualTo("sellerId", uid)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(Listing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
        }
        .catch { error ->
          logStreamErrorIfActive(error, OperationType.LIST, path, uid)
          throw error
        }
    )
  }

  suspend fun createListing(
    sellerName: String,
    sellerCampus: String,
    title: String,
    category: ListingCategory,
    priceInRupees: Long,
    condition: ListingCondition,
    pickupLocation: String,
    description: String,
    imageData: String?,
  ): Result<String> {
    var docPath = "listings"
    return try {
      val uid = requireUserId()
      val cleanName = sellerName.trim().take(60)
      val cleanCampus = sellerCampus.trim().take(80)
      val cleanTitle = title.trim()
      val cleanPickup = pickupLocation.trim()
      val cleanDesc = description.trim().take(600)

      require(cleanName.length in 1..60) { "Seller name must be 1 to 60 characters" }
      require(cleanCampus.length in 1..80) { "Campus must be 1 to 80 characters" }
      require(cleanTitle.length in 2..100) { "Title must be 2 to 100 characters" }
      require(priceInRupees in 0L..1_000_000L) { "Price must be between ₹0 and ₹10,00,000" }
      require(cleanPickup.length in 2..100) { "Pickup location must be 2 to 100 characters" }
      if (!imageData.isNullOrBlank()) {
        require(imageData.length <= 250_000) { "Image is too large after compression" }
      }

      val docRef = db.collection("listings").document()
      docPath = docRef.path

      val payload = mutableMapOf<String, Any>(
        "sellerId" to uid,
        "sellerName" to cleanName,
        "sellerCampus" to cleanCampus,
        "title" to cleanTitle,
        "category" to category.key,
        "priceInRupees" to priceInRupees,
        "condition" to condition.label,
        "pickupLocation" to cleanPickup,
        "description" to cleanDesc,
        "status" to Listing.STATUS_AVAILABLE,
        "visibility" to Listing.VISIBILITY_PUBLIC,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (!imageData.isNullOrBlank()) {
        payload["imageData"] = imageData
      }

      docRef.set(payload).await()
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateListingStatus(listingId: String, status: String): Result<Unit> {
    var docPath = "listings/$listingId"
    return try {
      requireUserId()
      require(listingId.isNotBlank()) { "Listing ID is required" }
      require(status == Listing.STATUS_AVAILABLE || status == Listing.STATUS_SOLD) {
        "Invalid listing status"
      }
      val docRef = db.collection("listings").document(listingId)
      docPath = docRef.path
      docRef.update(
        mapOf(
          "status" to status,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteListing(listingId: String): Result<Unit> {
    var docPath = "listings/$listingId"
    return try {
      requireUserId()
      require(listingId.isNotBlank()) { "Listing ID is required" }
      val docRef = db.collection("listings").document(listingId)
      docPath = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  fun observeMyChats(userId: String): Flow<List<ChatThread>> = flow {
    val uid = requireUserId()
    require(uid == userId) { "Refusing cross-user chat read." }
    val path = "chats"
    emitAll(
      db.collection("chats")
        .whereArrayContains("participantIds", uid)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.updatedAt?.seconds ?: Long.MAX_VALUE }
        }
        .catch { error ->
          logStreamErrorIfActive(error, OperationType.LIST, path, uid)
          throw error
        }
    )
  }

  suspend fun startOrOpenChat(listing: Listing, buyerName: String): Result<String> {
    val uid = auth.currentUser?.uid
    var docPath = "chats/${listing.id}_${uid ?: "unauthenticated"}"
    return try {
      val buyerId = requireUserId()
      require(listing.id.isNotBlank()) { "Listing ID must not be blank" }
      require(listing.sellerId != buyerId) { "You cannot start a buyer chat on your own listing" }

      val chatId = "${listing.id}_$buyerId"
      val docRef = db.collection("chats").document(chatId)
      docPath = docRef.path

      val existing = docRef.get().await()
      if (!existing.exists()) {
        val cleanBuyerName = buyerName.trim().ifBlank { "Student" }.take(60)
        val payload = mapOf(
          "listingId" to listing.id,
          "listingTitle" to listing.title.take(100),
          "listingPrice" to listing.priceInRupees,
          "sellerId" to listing.sellerId,
          "sellerName" to listing.sellerName.take(60),
          "buyerId" to buyerId,
          "buyerName" to cleanBuyerName,
          "participantIds" to listOf(buyerId, listing.sellerId),
          "lastMessageText" to "",
          "lastMessageSenderId" to "",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        docRef.set(payload).await()
      }
      Result.success(chatId)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  fun observeMessages(chatId: String, userId: String): Flow<List<ChatMessage>> = flow {
    val uid = requireUserId()
    require(uid == userId) { "Refusing cross-user message read." }
    require(chatId.isNotBlank()) { "Chat ID must not be blank" }
    val path = "chats/$chatId/messages"
    emitAll(
      db.collection("chats").document(chatId)
        .collection("messages")
        .whereArrayContains("participantIds", uid)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedWith(compareBy<ChatMessage> { it.createdAt?.seconds ?: Long.MAX_VALUE }.thenBy { it.createdAt?.nanoseconds ?: Int.MAX_VALUE })
        }
        .catch { error ->
          logStreamErrorIfActive(error, OperationType.LIST, path, uid)
          throw error
        }
    )
  }

  suspend fun sendMessage(
    chatId: String,
    participantIds: List<String>,
    senderName: String,
    text: String,
  ): Result<Unit> {
    var docPath = "chats/$chatId/messages"
    return try {
      val uid = requireUserId()
      val cleanText = text.trim()
      val cleanSender = senderName.trim().ifBlank { "Student" }.take(60)
      require(chatId.isNotBlank()) { "Chat ID is required" }
      require(cleanText.length in 1..500) { "Message must be 1 to 500 characters" }
      require(participantIds.size == 2 && uid in participantIds) { "Not a participant of this chat" }

      val chatRef = db.collection("chats").document(chatId)
      val msgRef = chatRef.collection("messages").document()
      docPath = msgRef.path

      val msgPayload = mapOf(
        "senderId" to uid,
        "senderName" to cleanSender,
        "text" to cleanText,
        "participantIds" to participantIds,
        "createdAt" to FieldValue.serverTimestamp(),
      )
      msgRef.set(msgPayload).await()

      chatRef.update(
        mapOf(
          "lastMessageText" to cleanText,
          "lastMessageSenderId" to uid,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  private fun logStreamErrorIfActive(
    error: Throwable,
    operationType: OperationType,
    path: String,
    uid: String,
  ) {
    val firestoreError = generateSequence(error) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val exceptionToLog = firestoreError ?: (error as? Exception)
    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
      handleFirestoreError(exceptionToLog, operationType, path)
    }
  }
}
