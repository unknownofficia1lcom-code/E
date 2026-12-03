package com.example.data

import android.content.Context
import com.example.R
import com.example.model.CartItem
import com.example.model.OrderRecord
import com.example.model.PaymentGateway
import com.example.model.PurchaseRecord
import com.example.model.StoreProduct
import com.example.model.StudioProject
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class StoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreException(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeCart(userId: String): Flow<List<CartItem>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId/cart"
        emitAll(
            db.collection("users").document(userId).collection("cart")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(CartItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = unwrapFirestoreException(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePurchases(userId: String): Flow<List<PurchaseRecord>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId/purchases"
        emitAll(
            db.collection("users").document(userId).collection("purchases")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(PurchaseRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = unwrapFirestoreException(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeOrders(userId: String): Flow<List<OrderRecord>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId/orders"
        emitAll(
            db.collection("users").document(userId).collection("orders")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(OrderRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = unwrapFirestoreException(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeProjects(userId: String): Flow<List<StudioProject>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId/projects"
        emitAll(
            db.collection("users").document(userId).collection("projects")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(StudioProject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = unwrapFirestoreException(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String,
        email: String
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(uid)
            val existingSnap = docRef.get().await()
            val safeName = displayName.trim().ifBlank { "Creator" }.take(80)
            val safeEmail = email.trim().take(120)
            if (!existingSnap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "preferredGateway" to PaymentGateway.STRIPE.name,
                    "totalSpentCents" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun updatePreferredGateway(userId: String, gateway: PaymentGateway): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).update(
                mapOf(
                    "preferredGateway" to gateway.name,
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun addToCart(userId: String, productId: String): Result<Unit> {
        val docPath = "users/$userId/cart/$productId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(isValidDocId(productId)) { "Invalid productId" }
            val docRef = db.collection("users").document(uid).collection("cart").document(productId)
            if (!docRef.get().await().exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "productId" to productId,
                        "quantity" to 1L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeFromCart(userId: String, productId: String): Result<Unit> {
        val docPath = "users/$userId/cart/$productId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(isValidDocId(productId)) { "Invalid productId" }
            db.collection("users").document(uid).collection("cart").document(productId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun claimFreeProduct(userId: String, product: StoreProduct): Result<Unit> {
        val docPath = "users/$userId/purchases/${product.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(product.priceCents == 0L) { "Only free products can be claimed without payment" }
            val purchaseRef = db.collection("users").document(uid)
                .collection("purchases").document(product.id)
            if (!purchaseRef.get().await().exists()) {
                purchaseRef.set(
                    mapOf(
                        "userId" to uid,
                        "productId" to product.id,
                        "productTitle" to product.title.take(120),
                        "category" to product.category.name,
                        "priceCents" to 0L,
                        "paymentMethod" to "FREE",
                        "transactionRef" to "FREE-${UUID.randomUUID().toString().take(8).uppercase()}",
                        "fileSizeMb" to product.fileSizeMb,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun completeOrderAndUnlock(
        userId: String,
        products: List<StoreProduct>,
        cartProductIdsToClear: List<String>,
        gateway: PaymentGateway,
        gatewayStatus: String,
        transactionRef: String,
        lastFour: String
    ): Result<String> {
        val orderId = "ord_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val docPath = "users/$userId/orders/$orderId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(products.isNotEmpty() && products.size <= 20) { "Order must contain 1..20 items" }

            val userRef = db.collection("users").document(uid)
            val subtotal = products.sumOf { it.priceCents }

            val batch = db.batch()
            val orderRef = userRef.collection("orders").document(orderId)
            batch.set(
                orderRef,
                mapOf(
                    "userId" to uid,
                    "productIds" to products.map { it.id },
                    "subtotalCents" to subtotal,
                    "currency" to "USD",
                    "paymentMethod" to gateway.name,
                    "gatewayStatus" to gatewayStatus,
                    "transactionRef" to transactionRef.take(128),
                    "lastFour" to lastFour.take(16),
                    "itemCount" to products.size.toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            for (product in products) {
                val purchaseRef = userRef.collection("purchases").document(product.id)
                if (!purchaseRef.get().await().exists()) {
                    batch.set(
                        purchaseRef,
                        mapOf(
                            "userId" to uid,
                            "productId" to product.id,
                            "productTitle" to product.title.take(120),
                            "category" to product.category.name,
                            "priceCents" to product.priceCents,
                            "paymentMethod" to gateway.name,
                            "transactionRef" to transactionRef.take(128),
                            "fileSizeMb" to product.fileSizeMb,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            for (cartProdId in cartProductIdsToClear) {
                if (isValidDocId(cartProdId)) {
                    batch.delete(userRef.collection("cart").document(cartProdId))
                }
            }

            if (userRef.get().await().exists() && subtotal > 0L) {
                batch.update(
                    userRef,
                    mapOf(
                        "totalSpentCents" to FieldValue.increment(subtotal),
                        "preferredGateway" to gateway.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(orderId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveStudioProject(
        userId: String,
        title: String,
        presetId: String,
        presetName: String,
        aspectRatio: String,
        bpm: Int,
        durationSec: Int,
        photoCount: Int,
        xmlSizeBytes: Long,
        amprojSizeBytes: Long,
        videoPath: String,
        xmlPath: String,
        amprojPath: String,
        xmlPreview: String
    ): Result<String> {
        val projectId = "proj_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val docPath = "users/$userId/projects/$projectId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeTitle = title.trim().ifBlank { "MotionVault Edit" }.take(100)
            val clampedBpm = bpm.coerceIn(60, 200).toLong()
            val clampedDuration = durationSec.coerceIn(3, 60).toLong()
            val clampedPhotos = photoCount.coerceIn(1, 12).toLong()
            val clampedXmlBytes = xmlSizeBytes.coerceIn(1L, 5_242_880L)
            val clampedAmprojBytes = amprojSizeBytes.coerceIn(1L, 5_242_880L)

            db.collection("users").document(uid)
                .collection("projects").document(projectId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "title" to safeTitle,
                        "presetId" to presetId.take(64),
                        "presetName" to presetName.take(100),
                        "aspectRatio" to aspectRatio,
                        "bpm" to clampedBpm,
                        "durationSec" to clampedDuration,
                        "photoCount" to clampedPhotos,
                        "xmlSizeBytes" to clampedXmlBytes,
                        "amprojSizeBytes" to clampedAmprojBytes,
                        "videoPath" to videoPath.take(300),
                        "xmlPath" to xmlPath.take(300),
                        "amprojPath" to amprojPath.take(300),
                        "xmlPreview" to xmlPreview.take(3800),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(projectId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteStudioProject(userId: String, projectId: String): Result<Unit> {
        val docPath = "users/$userId/projects/$projectId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(isValidDocId(projectId))
            db.collection("users").document(uid).collection("projects").document(projectId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun unwrapFirestoreException(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private fun isValidDocId(id: String): Boolean =
        id.isNotBlank() && id.length <= 128 && id.matches(Regex("^[a-zA-Z0-9_\\-]+$"))
}
