package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val ADMIN_EMAIL = "abdugofurxojayevmahmudxoja@gmail.com"

enum class AppRole(val key: String, val labelUz: String, val labelEn: String) {
    CLIENT("client", "Foydalanuvchi", "Homeowner"),
    USTA("usta", "Usta", "Craftsman"),
    SELLER("seller", "Sotuvchi", "Seller"),
    COMPANY("company", "Kompaniya", "Company"),
    ADMIN("admin", "Admin", "Admin");

    companion object {
        fun fromKey(raw: String?): AppRole = entries.firstOrNull { it.key == raw } ?: CLIENT
    }
}

enum class RoleStatus(val key: String) {
    UNVERIFIED("unverified"),
    VERIFIED("verified"),
    REJECTED("rejected");

    companion object {
        fun fromKey(raw: String?): RoleStatus = entries.firstOrNull { it.key == raw } ?: UNVERIFIED
    }
}

enum class MemberTier(val key: String, val label: String) {
    STANDARD("standard", "Standard"),
    SILVER("silver", "Silver"),
    GOLD("gold", "Gold");

    companion object {
        fun fromKey(raw: String?): MemberTier = entries.firstOrNull { it.key == raw } ?: STANDARD
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val region: String = "Toshkent shahri",
    val bio: String = "",
    val specialty: String = "",
    val education: String = "",
    val portfolioNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserRoleRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val role: String = "client",
    val status: String = "unverified",
    val rating: Double? = null,
    val tier: String = "standard",
    @ServerTimestamp val requestedAt: Timestamp? = null,
    val approvedBy: String? = null,
    @ServerTimestamp val approvedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val wastePct: Double = 5.0,
    val varianceThresholdPct: Double = 10.0,
    val defaultBagKg: Double = 50.0,
    val languageCode: String = "uz",
    val darkMode: String = "system",
    val emailAlerts: Boolean = true,
    val pushAlerts: Boolean = true,
    val soundEnabled: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NormRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val code: String = "N1",
    val description: String = "",
    val value: Double = 0.0,
    val unit: String = "",
    val appliesTo: String = "",
    val underReview: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProjectRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val houseType: String = "1-story brick",
    val region: String = "Toshkent shahri",
    val totalAreaM2: Double = 120.0,
    val status: String = "planning",
    val demoFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EstimateRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "",
    val name: String = "",
    val version: Int = 1,
    val mode: String = "standard",
    val wallAreaM2: Double = 180.0,
    val concreteVolumeM3: Double = 45.0,
    val wastePct: Double = 5.0,
    val brickThickness: String = "ONE_AND_HALF",
    val concreteRoute: String = "SITE_MIXED",
    val bagKg: Double = 50.0,
    val lineCount: Int = 5,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MarketProduct(
    @DocumentId val id: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val name: String = "",
    val category: String = "cement",
    val region: String = "Toshkent shahri",
    val unit: String = "bag (50 kg)",
    val priceUzs: Double? = null,
    val priceDate: String? = null,
    val validUntil: String? = null,
    val sourceLabel: String = "Demo",
    val stockNote: String = "",
    val status: String = "active",
    val demoFlag: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class JobListing(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorRole: String = "client",
    val listingType: String = "project_request",
    val title: String = "",
    val description: String = "",
    val region: String = "Toshkent shahri",
    val stageNeeded: String = "S6 Masonry",
    val budgetNote: String = "[CHECK — Negotiable]",
    val status: String = "open",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TrackingStageRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String = "demo_120m2",
    val stageCode: String = "S1",
    val progressPct: Int = 0,
    val status: String = "not_started",
    val evidenceNote: String = "",
    val plannedQty: Double = 0.0,
    val usedQty: Double? = null,
    val eta: String = "[CHECK]",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CalendarEventRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val eventType: String = "milestone",
    val dateLabel: String = "2026-12-25",
    val reminderLabel: String = "1 day before",
    val soundEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuoteRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val lineItemId: String = "",
    val materialName: String = "",
    val category: String = "",
    val buyQty: Double = 0.0,
    val buyUnit: String = "",
    val region: String = "Toshkent shahri",
    val status: String = "open",
    val quotedPriceUzs: Double? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CraftsmanDemo(
    val id: String,
    val name: String,
    val specialty: String,
    val region: String,
    val rating: Double,
    val completedJobs: Int,
    val tier: MemberTier,
    val mapX: Float,
    val mapY: Float,
    val education: String,
    val portfolioSummary: String
)

data class PlannerRoom(
    val id: String,
    val label: String,
    val xM: Float,
    val yM: Float,
    val widthM: Float,
    val heightM: Float,
    val wallThicknessCm: Int = 38
)

data class ChatMessageLocal(
    val id: String,
    val author: String,
    val roleLabel: String,
    val text: String,
    val timeLabel: String,
    val dailyReport: Boolean = false,
    val stageCode: String? = null,
    val progressPct: Int? = null
)
