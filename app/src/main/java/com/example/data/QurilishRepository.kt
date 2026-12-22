package com.example.data

import android.content.Context
import com.example.R
import com.example.calc.CalcNorm
import com.example.calc.ConstructionCalcEngine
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class QurilishRepository(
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

    private fun isVerifiedAdminEmail(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    private fun unwrapAndLog(error: Throwable, op: OperationType, path: String) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        handleFirestoreError(fsError ?: error, op, path)
    }

    // --- Profile ---
    fun observeProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { e -> unwrapAndLog(e, OperationType.GET, "users/$userId"); throw e }

    suspend fun upsertProfile(profile: UserProfile): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to profile.displayName.ifBlank { auth.currentUser?.displayName ?: "User" }.take(120),
                    "email" to (profile.email.ifBlank { auth.currentUser?.email.orEmpty() }).take(160),
                    "phone" to profile.phone.take(40),
                    "region" to profile.region.ifBlank { "Toshkent shahri" }.take(80),
                    "bio" to profile.bio.take(600),
                    "specialty" to profile.specialty.take(120),
                    "education" to profile.education.take(300),
                    "portfolioNote" to profile.portfolioNote.take(600),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to profile.displayName.ifBlank { "User" }.take(120),
                        "phone" to profile.phone.take(40),
                        "region" to profile.region.ifBlank { "Toshkent shahri" }.take(80),
                        "bio" to profile.bio.take(600),
                        "specialty" to profile.specialty.take(120),
                        "education" to profile.education.take(300),
                        "portfolioNote" to profile.portfolioNote.take(600),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Roles & Admin Approvals ---
    fun observeMyRoles(userId: String): Flow<List<UserRoleRecord>> =
        db.collection("user_roles")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { it.toObjects(UserRoleRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { e -> unwrapAndLog(e, OperationType.LIST, "user_roles"); throw e }

    fun observeAllRolesForAdmin(): Flow<List<UserRoleRecord>> =
        db.collection("user_roles")
            .snapshots()
            .map { it.toObjects(UserRoleRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { e -> unwrapAndLog(e, OperationType.LIST, "user_roles"); throw e }

    suspend fun requestRole(role: AppRole, displayName: String, email: String): Result<Unit> {
        val docId = "${auth.currentUser?.uid ?: "none"}_${role.key}"
        val path = "user_roles/$docId"
        return try {
            val uid = requireUserId()
            require(role != AppRole.ADMIN) { "Admin role cannot be self-requested." }
            val status = if (role == AppRole.CLIENT) RoleStatus.VERIFIED.key else RoleStatus.UNVERIFIED.key
            val payload = mapOf(
                "userId" to uid,
                "displayName" to displayName.ifBlank { "User" }.take(120),
                "email" to email.take(160),
                "role" to role.key,
                "status" to status,
                "tier" to MemberTier.STANDARD.key,
                "requestedAt" to FieldValue.serverTimestamp()
            )
            db.collection("user_roles").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminReviewRole(
        roleDocId: String,
        newStatus: RoleStatus,
        rating: Double?,
        tier: MemberTier
    ): Result<Unit> {
        val path = "user_roles/$roleDocId"
        return try {
            val uid = requireUserId()
            check(isVerifiedAdminEmail()) { "Only verified admin can review roles." }
            val updateMap = mutableMapOf<String, Any>(
                "status" to newStatus.key,
                "tier" to tier.key,
                "approvedBy" to uid,
                "approvedAt" to FieldValue.serverTimestamp()
            )
            if (rating != null) updateMap["rating"] = rating.coerceIn(1.0, 5.0)
            db.collection("user_roles").document(roleDocId).update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Settings ---
    fun observeSettings(userId: String): Flow<UserSettings?> =
        db.collection("users").document(userId).collection("settings").document("preferences")
            .snapshots()
            .map { it.toObject(UserSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { e -> unwrapAndLog(e, OperationType.GET, "users/$userId/settings/preferences"); throw e }

    suspend fun saveSettings(settings: UserSettings): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/settings/preferences"
        return try {
            val payload = mapOf(
                "userId" to uid,
                "wastePct" to settings.wastePct.coerceIn(0.0, 50.0),
                "varianceThresholdPct" to settings.varianceThresholdPct.coerceIn(1.0, 50.0),
                "defaultBagKg" to settings.defaultBagKg.coerceIn(10.0, 100.0),
                "languageCode" to settings.languageCode.take(16),
                "darkMode" to settings.darkMode,
                "emailAlerts" to settings.emailAlerts,
                "pushAlerts" to settings.pushAlerts,
                "soundEnabled" to settings.soundEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("settings").document("preferences")
                .set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Norms ---
    fun observeNorms(userId: String): Flow<List<NormRecord>> =
        db.collection("users").document(userId).collection("norms")
            .snapshots()
            .map { it.toObjects(NormRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { e -> unwrapAndLog(e, OperationType.LIST, "users/$userId/norms"); throw e }

    suspend fun saveNorm(norm: CalcNorm): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/norms/${norm.code}"
        return try {
            val payload = mapOf(
                "userId" to uid,
                "code" to norm.code,
                "description" to norm.description.take(300),
                "value" to norm.value.coerceIn(0.0, 100000.0),
                "unit" to norm.unit.take(40),
                "appliesTo" to norm.appliesTo.take(120),
                "underReview" to norm.underReview,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("norms").document(norm.code)
                .set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun ensureDefaultNorms() {
        val uid = auth.currentUser?.uid ?: return
        try {
            val snap = db.collection("users").document(uid).collection("norms").get().await()
            if (snap.isEmpty) {
                ConstructionCalcEngine.defaultNorms().forEach { saveNorm(it) }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "users/$uid/norms")
        }
    }

    // --- Estimates (immutable versioned snapshots N+1) ---
    fun observeEstimates(userId: String): Flow<List<EstimateRecord>> =
        db.collection("users").document(userId).collection("estimates")
            .snapshots()
            .map { snap ->
                snap.toObjects(EstimateRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.version }
            }
            .catch { e -> unwrapAndLog(e, OperationType.LIST, "users/$userId/estimates"); throw e }

    suspend fun saveEstimate(record: EstimateRecord): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("estimates").document()
        return try {
            val payload = mapOf(
                "userId" to uid,
                "projectId" to record.projectId.ifBlank { "default_project" }.take(128),
                "name" to record.name.ifBlank { "Estimate v${record.version}" }.take(160),
                "version" to record.version.coerceAtLeast(1),
                "mode" to record.mode,
                "wallAreaM2" to record.wallAreaM2.coerceAtLeast(0.0),
                "concreteVolumeM3" to record.concreteVolumeM3.coerceAtLeast(0.0),
                "wastePct" to record.wastePct.coerceIn(0.0, 50.0),
                "brickThickness" to record.brickThickness.take(20),
                "concreteRoute" to record.concreteRoute.take(30),
                "bagKg" to record.bagKg.coerceIn(10.0, 100.0),
                "lineCount" to record.lineCount.coerceIn(0, 200),
                "notes" to record.notes.take(500),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteEstimate(estimateId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/estimates/$estimateId"
        return try {
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Marketplace Products ---
    fun observeActiveProducts(): Flow<List<MarketProduct>> =
        db.collection("products")
            .whereEqualTo("status", "active")
            .snapshots()
            .map { it.toObjects(MarketProduct::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { e -> unwrapAndLog(e, OperationType.LIST, "products"); throw e }

    suspend fun publishProduct(product: MarketProduct): Result<Unit> {
        val docRef = db.collection("products").document()
        return try {
            val uid = requireUserId()
            val payload = mutableMapOf<String, Any?>(
                "sellerId" to uid,
                "sellerName" to product.sellerName.ifBlank { "Seller" }.take(120),
                "name" to product.name.take(160),
                "category" to product.category.take(60),
                "region" to product.region.take(80),
                "unit" to product.unit.take(40),
                "priceUzs" to product.priceUzs,
                "priceDate" to product.priceDate?.take(40),
                "validUntil" to product.validUntil?.take(40),
                "sourceLabel" to product.sourceLabel.ifBlank { "Seller Store" }.take(100),
                "stockNote" to product.stockNote.take(200),
                "status" to "active",
                "demoFlag" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Listings (E'lonlar) ---
    fun observeOpenListings(): Flow<List<JobListing>> =
        db.collection("listings")
            .whereEqualTo("status", "open")
            .snapshots()
            .map { it.toObjects(JobListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { e -> unwrapAndLog(e, OperationType.LIST, "listings"); throw e }

    suspend fun createListing(listing: JobListing): Result<Unit> {
        val docRef = db.collection("listings").document()
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "authorId" to uid,
                "authorName" to listing.authorName.ifBlank { "Member" }.take(120),
                "authorRole" to listing.authorRole.take(30),
                "listingType" to listing.listingType,
                "title" to listing.title.take(160),
                "description" to listing.description.take(2000),
                "region" to listing.region.take(80),
                "stageNeeded" to listing.stageNeeded.take(80),
                "budgetNote" to listing.budgetNote.ifBlank { "[CHECK — Negotiable]" }.take(120),
                "status" to "open",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- RFQs ---
    suspend fun createRfq(rfq: QuoteRequest): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("rfqs").document()
        return try {
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "lineItemId" to rfq.lineItemId.take(40),
                "materialName" to rfq.materialName.take(160),
                "category" to rfq.category.take(60),
                "buyQty" to rfq.buyQty.coerceAtLeast(0.0),
                "buyUnit" to rfq.buyUnit.take(40),
                "region" to rfq.region.take(80),
                "status" to "open",
                "quotedPriceUzs" to rfq.quotedPriceUzs,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Tracking Stages ---
    fun observeTrackingStages(userId: String): Flow<List<TrackingStageRecord>> =
        db.collection("users").document(userId).collection("tracking_stages")
            .snapshots()
            .map { it.toObjects(TrackingStageRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { e -> unwrapAndLog(e, OperationType.LIST, "users/$userId/tracking_stages"); throw e }

    suspend fun saveTrackingStage(stage: TrackingStageRecord): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("tracking_stages").document(stage.stageCode)
        return try {
            if (stage.status == "done" && stage.evidenceNote.trim().length < 3) {
                return Result.failure(IllegalArgumentException("Verification evidence is required before closing a stage."))
            }
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "projectId" to stage.projectId.ifBlank { "demo_120m2" }.take(128),
                "stageCode" to stage.stageCode,
                "progressPct" to stage.progressPct.coerceIn(0, 100),
                "status" to stage.status,
                "evidenceNote" to stage.evidenceNote.take(500).ifBlank { null },
                "plannedQty" to stage.plannedQty.coerceAtLeast(0.0),
                "usedQty" to stage.usedQty,
                "eta" to stage.eta.take(60),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Calendar Events ---
    fun observeCalendarEvents(userId: String): Flow<List<CalendarEventRecord>> =
        db.collection("users").document(userId).collection("events")
            .snapshots()
            .map { it.toObjects(CalendarEventRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { e -> unwrapAndLog(e, OperationType.LIST, "users/$userId/events"); throw e }

    suspend fun addCalendarEvent(event: CalendarEventRecord): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("events").document()
        return try {
            val payload = mapOf(
                "userId" to uid,
                "title" to event.title.take(160),
                "eventType" to event.eventType,
                "dateLabel" to event.dateLabel.take(60),
                "reminderLabel" to event.reminderLabel.take(60),
                "soundEnabled" to event.soundEnabled,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Platform Config (commission %) ---
    suspend fun updateCommissionPct(pct: Double): Result<Unit> {
        val path = "config/platform"
        return try {
            requireUserId()
            check(isVerifiedAdminEmail()) { "Only verified admin can update commission." }
            db.document(path).set(
                mapOf(
                    "commissionPct" to pct.coerceIn(2.0, 5.0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
