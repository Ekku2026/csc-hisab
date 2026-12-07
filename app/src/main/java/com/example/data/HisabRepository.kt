package com.example.data

import android.content.Context
import com.example.R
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

class HisabRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun validateAmount(value: Double, label: String) {
        require(!value.isNaN() && !value.isInfinite() && value >= 0.0 && value <= 10_000_000.0) {
            "$label must be between ₹0 and ₹1,00,00,000"
        }
    }

    fun observeProfile(userId: String): Flow<CenterProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            CenterProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllEntries(userId: String): Flow<List<HisabEntry>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/entries"
        emitAll(
            db.collection("users").document(userId).collection("entries")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        HisabEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeDailyClosings(userId: String): Flow<List<DailyClosing>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/dailyClosings"
        emitAll(
            db.collection("users").document(userId).collection("dailyClosings")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        DailyClosing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveProfile(
        userId: String,
        centerName: String,
        operatorName: String,
        cscId: String?,
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val trimmedCenter = centerName.trim()
            val trimmedOperator = operatorName.trim()
            val trimmedCscId = cscId?.trim()?.takeIf { it.isNotEmpty() }
            require(trimmedCenter.length in 1..80) { "Center name must be 1 to 80 characters" }
            require(trimmedOperator.length in 1..80) { "Operator name must be 1 to 80 characters" }
            if (trimmedCscId != null) {
                require(trimmedCscId.length <= 40) { "CSC ID must be at most 40 characters" }
            }

            val docRef = db.collection("users").document(userId)
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                val updatePayload = mutableMapOf<String, Any?>(
                    "centerName" to trimmedCenter,
                    "operatorName" to trimmedOperator,
                    "cscId" to trimmedCscId,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "centerName" to trimmedCenter,
                    "operatorName" to trimmedOperator,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (trimmedCscId != null) {
                    createPayload["cscId"] = trimmedCscId
                }
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addEntry(
        userId: String,
        dateKey: String,
        entryType: EntryType,
        serviceCategory: String,
        amount: Double,
        portalCost: Double,
        receivedAmount: Double,
        paymentMode: PaymentMode,
        customerName: String?,
        customerPhone: String?,
        referenceNo: String?,
        notes: String?,
    ): Result<Unit> {
        var docPath = "users/$userId/entries"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(DateUtils.isValidDateKey(dateKey)) { "Invalid date format" }
            val trimmedCat = serviceCategory.trim()
            require(trimmedCat.length in 1..50) { "Category must be 1 to 50 characters" }
            validateAmount(amount, "Amount")
            val effectivePortalCost = if (entryType == EntryType.SERVICE_INCOME) portalCost else 0.0
            validateAmount(effectivePortalCost, "Portal fee")
            val effectiveReceived = when (entryType) {
                EntryType.SERVICE_INCOME -> receivedAmount.coerceIn(0.0, amount)
                else -> amount
            }
            validateAmount(effectiveReceived, "Received amount")
            val isSettled = entryType != EntryType.SERVICE_INCOME || (amount - effectiveReceived) < 0.01

            val cleanCustomer = customerName?.trim()?.takeIf { it.isNotEmpty() }
            val cleanPhone = customerPhone?.trim()?.takeIf { it.isNotEmpty() }
            val cleanRef = referenceNo?.trim()?.takeIf { it.isNotEmpty() }
            val cleanNotes = notes?.trim()?.takeIf { it.isNotEmpty() }

            if (cleanCustomer != null) require(cleanCustomer.length <= 80) { "Customer name too long" }
            if (cleanPhone != null) require(cleanPhone.length <= 20) { "Phone number too long" }
            if (cleanRef != null) require(cleanRef.length <= 60) { "Reference number too long" }
            if (cleanNotes != null) require(cleanNotes.length <= 300) { "Notes too long" }

            val docRef = db.collection("users").document(uid).collection("entries").document()
            docPath = docRef.path

            val rawMap = mutableMapOf<String, Any?>(
                "userId" to uid,
                "dateKey" to dateKey,
                "entryType" to entryType.name,
                "serviceCategory" to trimmedCat,
                "amount" to amount,
                "portalCost" to effectivePortalCost,
                "receivedAmount" to effectiveReceived,
                "paymentMode" to paymentMode.name,
                "settled" to isSettled,
                "customerName" to cleanCustomer,
                "customerPhone" to cleanPhone,
                "referenceNo" to cleanRef,
                "notes" to cleanNotes,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            @Suppress("UNCHECKED_CAST")
            val cleanPayload = rawMap.filterValues { it != null } as Map<String, Any>
            docRef.set(cleanPayload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateEntry(
        userId: String,
        entryId: String,
        dateKey: String,
        entryType: EntryType,
        serviceCategory: String,
        amount: Double,
        portalCost: Double,
        receivedAmount: Double,
        paymentMode: PaymentMode,
        customerName: String?,
        customerPhone: String?,
        referenceNo: String?,
        notes: String?,
    ): Result<Unit> {
        val docPath = "users/$userId/entries/$entryId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(entryId.isNotBlank()) { "Entry ID must not be blank" }
            require(DateUtils.isValidDateKey(dateKey)) { "Invalid date format" }
            val trimmedCat = serviceCategory.trim()
            require(trimmedCat.length in 1..50) { "Category must be 1 to 50 characters" }
            validateAmount(amount, "Amount")
            val effectivePortalCost = if (entryType == EntryType.SERVICE_INCOME) portalCost else 0.0
            validateAmount(effectivePortalCost, "Portal fee")
            val effectiveReceived = when (entryType) {
                EntryType.SERVICE_INCOME -> receivedAmount.coerceIn(0.0, amount)
                else -> amount
            }
            validateAmount(effectiveReceived, "Received amount")
            val isSettled = entryType != EntryType.SERVICE_INCOME || (amount - effectiveReceived) < 0.01

            val cleanCustomer = customerName?.trim()?.takeIf { it.isNotEmpty() }
            val cleanPhone = customerPhone?.trim()?.takeIf { it.isNotEmpty() }
            val cleanRef = referenceNo?.trim()?.takeIf { it.isNotEmpty() }
            val cleanNotes = notes?.trim()?.takeIf { it.isNotEmpty() }

            if (cleanCustomer != null) require(cleanCustomer.length <= 80) { "Customer name too long" }
            if (cleanPhone != null) require(cleanPhone.length <= 20) { "Phone number too long" }
            if (cleanRef != null) require(cleanRef.length <= 60) { "Reference number too long" }
            if (cleanNotes != null) require(cleanNotes.length <= 300) { "Notes too long" }

            val docRef = db.collection("users").document(uid).collection("entries").document(entryId)
            val updatePayload = mapOf<String, Any?>(
                "dateKey" to dateKey,
                "entryType" to entryType.name,
                "serviceCategory" to trimmedCat,
                "amount" to amount,
                "portalCost" to effectivePortalCost,
                "receivedAmount" to effectiveReceived,
                "paymentMode" to paymentMode.name,
                "settled" to isSettled,
                "customerName" to cleanCustomer,
                "customerPhone" to cleanPhone,
                "referenceNo" to cleanRef,
                "notes" to cleanNotes,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.update(updatePayload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun settleEntryBaki(
        userId: String,
        entry: HisabEntry,
        paymentMode: PaymentMode,
        settlementNote: String?,
    ): Result<Unit> {
        val docPath = "users/$userId/entries/${entry.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(entry.id.isNotBlank()) { "Entry ID must not be blank" }
            val effectiveMode = if (paymentMode == PaymentMode.UDHAAR) PaymentMode.CASH else paymentMode
            val mergedNote = listOfNotNull(
                entry.notes?.trim()?.takeIf { it.isNotEmpty() },
                settlementNote?.trim()?.takeIf { it.isNotEmpty() },
            ).joinToString(" | ").take(300).takeIf { it.isNotEmpty() }

            val docRef = db.collection("users").document(uid).collection("entries").document(entry.id)
            val payload = mutableMapOf<String, Any?>(
                "receivedAmount" to entry.amount,
                "paymentMode" to effectiveMode.name,
                "settled" to true,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (mergedNote != null) {
                payload["notes"] = mergedNote
            }
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteEntry(userId: String, entryId: String): Result<Unit> {
        val docPath = "users/$userId/entries/$entryId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(entryId.isNotBlank()) { "Entry ID must not be blank" }
            db.collection("users").document(uid).collection("entries").document(entryId)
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

    suspend fun saveDailyClosing(
        userId: String,
        dateKey: String,
        openingCash: Double,
        openingWallet: Double,
        closed: Boolean,
        closingNote: String?,
    ): Result<Unit> {
        val docPath = "users/$userId/dailyClosings/$dateKey"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(DateUtils.isValidDateKey(dateKey)) { "Invalid date key" }
            validateAmount(openingCash, "Opening cash")
            validateAmount(openingWallet, "Opening wallet")
            val cleanNote = closingNote?.trim()?.takeIf { it.isNotEmpty() }
            if (cleanNote != null) require(cleanNote.length <= 300) { "Closing note too long" }

            val docRef = db.collection("users").document(uid)
                .collection("dailyClosings").document(dateKey)
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                val updatePayload = mapOf<String, Any?>(
                    "openingCash" to openingCash,
                    "openingWallet" to openingWallet,
                    "closed" to closed,
                    "closingNote" to cleanNote,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(updatePayload).await()
            } else {
                val rawMap = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "dateKey" to dateKey,
                    "openingCash" to openingCash,
                    "openingWallet" to openingWallet,
                    "closed" to closed,
                    "closingNote" to cleanNote,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                @Suppress("UNCHECKED_CAST")
                val createPayload = rawMap.filterValues { it != null } as Map<String, Any>
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
