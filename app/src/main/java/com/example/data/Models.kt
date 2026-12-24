package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.round

// --- SAFE ENUMS ---

enum class UserRole {
    CUSTOMER, PARTNER, ADMIN;

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: CUSTOMER
    }
}

enum class AccountStatus {
    ACTIVE, SUSPENDED;

    companion object {
        fun fromRaw(raw: String?): AccountStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class ApprovalStatus(val labelHi: String, val labelEn: String) {
    PENDING("समीक्षाधीन", "Pending Approval"),
    APPROVED("स्वीकृत", "Approved"),
    REJECTED("अस्वीकृत", "Rejected"),
    SUSPENDED("निलंबित", "Suspended");

    companion object {
        fun fromRaw(raw: String?): ApprovalStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class PaymentMethod(val labelHi: String, val labelEn: String) {
    CASH("नकद भुगतान", "Cash Payment"),
    UPI("यूपीआई भुगतान", "UPI Payment");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: CASH
    }
}

enum class PaymentStatus(val labelHi: String, val labelEn: String) {
    PENDING("भुगतान शेष", "Pending"),
    PAID("भुगतान पूर्ण", "Paid");

    companion object {
        fun fromRaw(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class BookingStatus(val labelHi: String, val labelEn: String, val stepOrder: Int) {
    NEW("नई बुकिंग", "New Booking", 0),
    PENDING("लंबित", "Pending", 1),
    ACCEPTED("स्वीकृत", "Accepted", 2),
    PARTNER_ASSIGNED("पार्टनर नियुक्त", "Partner Assigned", 3),
    ON_THE_WAY("रास्ते में", "On the Way", 4),
    WORK_STARTED("काम शुरू", "Work Started", 5),
    COMPLETED("पूर्ण", "Completed", 6),
    CANCELLED("रद्द", "Cancelled", -1);

    fun label(isHindi: Boolean): String = if (isHindi) labelHi else labelEn

    companion object {
        fun fromRaw(raw: String?): BookingStatus =
            entries.firstOrNull { it.name == raw } ?: NEW
    }
}

enum class OpenJobStatus {
    OPEN, ASSIGNED, CANCELLED;

    companion object {
        fun fromRaw(raw: String?): OpenJobStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

// --- FIRESTORE DATA MODELS ---

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val email: String = "",
    val mobile: String = "",
    val address: String = "",
    val role: String = UserRole.CUSTOMER.name,
    val accountStatus: String = AccountStatus.ACTIVE.name,
    val preferredLang: String = "hi",
    val photoUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ServiceCategory(
    @DocumentId val id: String = "",
    val nameHi: String = "",
    val nameEn: String = "",
    val iconKey: String = "build",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun displayName(isHindi: Boolean): String = if (isHindi) nameHi else nameEn
}

@Keep
@IgnoreExtraProperties
data class ServiceItem(
    @DocumentId val id: String = "",
    val categoryId: String = "",
    val titleHi: String = "",
    val titleEn: String = "",
    val descriptionHi: String = "",
    val descriptionEn: String = "",
    val basePrice: Double = 0.0,
    val discountPercent: Double = 0.0,
    val durationLabel: String = "45-60 min",
    val popular: Boolean = false,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun displayTitle(isHindi: Boolean): String = if (isHindi) titleHi else titleEn
    fun displayDescription(isHindi: Boolean): String = if (isHindi) descriptionHi else descriptionEn
    fun discountedPrice(): Double {
        val disc = basePrice * (discountPercent.coerceIn(0.0, 90.0) / 100.0)
        return round2((basePrice - disc).coerceAtLeast(0.0))
    }
}

@Keep
@IgnoreExtraProperties
data class OfferBanner(
    @DocumentId val id: String = "",
    val titleHi: String = "",
    val titleEn: String = "",
    val subtitleHi: String = "",
    val subtitleEn: String = "",
    val couponCode: String = "",
    val discountPercent: Double = 0.0,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

const val TC_VERSION = "v3.0-0-15"
const val DEFAULT_CUSTOMER_FEE_PERCENT = 0.0
const val DEFAULT_PARTNER_COMMISSION_PERCENT = 15.0

enum class SettlementStatus(val labelHi: String, val labelEn: String) {
    PENDING("निपटान शेष", "Pending Settlement"),
    SETTLED("निपटान पूर्ण", "Settled");

    companion object {
        fun fromRaw(raw: String?): SettlementStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class TransactionType(val labelHi: String, val labelEn: String) {
    PAYMENT_RECEIVED("भुगतान प्राप्त", "Payment Received"),
    JOB_COMPLETED_SETTLEMENT("कार्य पूर्ण निपटान", "Job Completed Settlement"),
    BOOKING_CANCELLED_NO_COMMISSION("रद्द (कोई कमीशन नहीं)", "Cancelled (No Commission)");

    companion object {
        fun fromRaw(raw: String?): TransactionType =
            entries.firstOrNull { it.name == raw } ?: PAYMENT_RECEIVED
    }
}

@Keep
@IgnoreExtraProperties
data class PlatformSettings(
    @DocumentId val id: String = "config",
    val customerFeePercent: Double = DEFAULT_CUSTOMER_FEE_PERCENT,
    val partnerCommissionPercent: Double = DEFAULT_PARTNER_COMMISSION_PERCENT,
    val supportPhone: String = "+919800000000",
    val supportEmail: String = "support@budaunhomecare.in",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TcAcceptance(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val role: String = UserRole.CUSTOMER.name,
    val tcVersion: String = TC_VERSION,
    val customerFeePercentSnapshot: Double = DEFAULT_CUSTOMER_FEE_PERCENT,
    val partnerCommissionPercentSnapshot: Double = DEFAULT_PARTNER_COMMISSION_PERCENT,
    @ServerTimestamp val acceptedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TransactionRecord(
    @DocumentId val id: String = "",
    val bookingId: String = "",
    val customerId: String = "",
    val partnerId: String = "",
    val serviceTitleHi: String = "",
    val serviceTitleEn: String = "",
    val type: String = TransactionType.PAYMENT_RECEIVED.name,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val reference: String = "",
    val grossServiceAmount: Double = 0.0,
    val applicableCustomerCharge: Double = 0.0,
    val customerPaidTotal: Double = 0.0,
    val partnerDeduction: Double = 0.0,
    val partnerNetEarning: Double = 0.0,
    val settlementStatus: String = SettlementStatus.PENDING.name,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val typeEnum: TransactionType get() = TransactionType.fromRaw(type)
    val settlementEnum: SettlementStatus get() = SettlementStatus.fromRaw(settlementStatus)
    fun serviceTitle(isHindi: Boolean): String = if (isHindi) serviceTitleHi else serviceTitleEn
}

@Keep
@IgnoreExtraProperties
data class NotificationRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bookingId: String = "",
    val titleHi: String = "",
    val titleEn: String = "",
    val bodyHi: String = "",
    val bodyEn: String = "",
    val type: String = "BOOKING_UPDATE",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun title(isHindi: Boolean): String = if (isHindi) titleHi else titleEn
    fun body(isHindi: Boolean): String = if (isHindi) bodyHi else bodyEn
}

@Keep
@IgnoreExtraProperties
data class PartnerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val mobile: String = "",
    val address: String = "",
    val profilePhotoUri: String = "",
    val categoryId: String = "",
    val experienceYears: Long = 0L,
    val serviceArea: String = "",
    val idDocType: String = "Aadhaar Card",
    val idDocNumber: String = "",
    val idDocPhotoUri: String = "",
    val payoutMethod: String = "UPI",
    val upiOrAccount: String = "",
    val ifscCode: String = "",
    val approvalStatus: String = ApprovalStatus.PENDING.name,
    val completedJobs: Long = 0L,
    val totalEarnings: Double = 0.0,
    val pendingPayout: Double = 0.0,
    val rating: Double = 5.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val approvalEnum: ApprovalStatus get() = ApprovalStatus.fromRaw(approvalStatus)
}

@Keep
@IgnoreExtraProperties
data class Booking(
    @DocumentId val id: String = "",
    val customerId: String = "",
    val partnerId: String = "",
    val partnerName: String = "",
    val partnerMobile: String = "",
    val serviceId: String = "",
    val categoryId: String = "",
    val serviceTitleHi: String = "",
    val serviceTitleEn: String = "",
    val customerName: String = "",
    val customerMobile: String = "",
    val address: String = "",
    val area: String = "",
    val bookingDate: String = "",
    val preferredTime: String = "",
    val problemDescription: String = "",
    val problemPhotoUri: String = "",
    val basePrice: Double = 0.0,
    val discountAmount: Double = 0.0,
    val customerFeePercent: Double = DEFAULT_CUSTOMER_FEE_PERCENT,
    val customerFeeAmount: Double = 0.0,
    val partnerCommissionPercent: Double = DEFAULT_PARTNER_COMMISSION_PERCENT,
    val partnerCommissionAmount: Double = 0.0,
    val finalPrice: Double = 0.0,
    val partnerNetEarning: Double = 0.0,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val paymentStatus: String = PaymentStatus.PENDING.name,
    val paymentReference: String = "",
    val settlementStatus: String = SettlementStatus.PENDING.name,
    val status: String = BookingStatus.NEW.name,
    val cancelledReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: BookingStatus get() = BookingStatus.fromRaw(status)
    val paymentMethodEnum: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
    val paymentStatusEnum: PaymentStatus get() = PaymentStatus.fromRaw(paymentStatus)
    val grossAfterDiscount: Double get() = round2((basePrice - discountAmount).coerceAtLeast(0.0))
    /** Partner commission is strictly zero unless the service is successfully COMPLETED. */
    val effectivePartnerCommission: Double
        get() = if (statusEnum == BookingStatus.COMPLETED) partnerCommissionAmount else 0.0
    val effectiveCustomerFee: Double
        get() = if (statusEnum == BookingStatus.COMPLETED) customerFeeAmount else 0.0
    val effectivePartnerNetEarning: Double
        get() = when (statusEnum) {
            BookingStatus.COMPLETED -> partnerNetEarning
            BookingStatus.CANCELLED -> 0.0
            else -> grossAfterDiscount
        }
    fun serviceTitle(isHindi: Boolean): String = if (isHindi) serviceTitleHi else serviceTitleEn
}

@Keep
@IgnoreExtraProperties
data class OpenJob(
    @DocumentId val id: String = "",
    val customerId: String = "",
    val categoryId: String = "",
    val serviceTitleHi: String = "",
    val serviceTitleEn: String = "",
    val area: String = "",
    val bookingDate: String = "",
    val preferredTime: String = "",
    val problemSummary: String = "",
    val estimatedPayout: Double = 0.0,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val status: String = OpenJobStatus.OPEN.name,
    val assignedPartnerId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun serviceTitle(isHindi: Boolean): String = if (isHindi) serviceTitleHi else serviceTitleEn
}

// --- PRICING & VALIDATION HELPERS ---

data class PricingBreakdown(
    val basePrice: Double,
    val discountAmount: Double,
    val subtotalAfterDiscount: Double,
    val customerFeePercent: Double,
    val customerFeeAmount: Double,
    val finalCustomerPayable: Double,
    val partnerCommissionPercent: Double,
    val partnerCommissionAmount: Double,
    val partnerNetEarning: Double
) {
    val totalPlatformRevenue: Double get() = round2(customerFeeAmount + partnerCommissionAmount)
}

fun calculatePricing(
    basePrice: Double,
    discountPercent: Double,
    customerFeePercent: Double,
    partnerCommissionPercent: Double
): PricingBreakdown {
    val cleanBase = round2(basePrice.coerceAtLeast(0.0))
    val discountAmount = round2(cleanBase * (discountPercent.coerceIn(0.0, 90.0) / 100.0))
    val subtotal = round2((cleanBase - discountAmount).coerceAtLeast(0.0))
    val custFee = round2(subtotal * (customerFeePercent.coerceIn(0.0, 25.0) / 100.0))
    val partnerComm = round2(subtotal * (partnerCommissionPercent.coerceIn(0.0, 30.0) / 100.0))
    return PricingBreakdown(
        basePrice = cleanBase,
        discountAmount = discountAmount,
        subtotalAfterDiscount = subtotal,
        customerFeePercent = customerFeePercent,
        customerFeeAmount = custFee,
        finalCustomerPayable = round2(subtotal + custFee),
        partnerCommissionPercent = partnerCommissionPercent,
        partnerCommissionAmount = partnerComm,
        partnerNetEarning = round2((subtotal - partnerComm).coerceAtLeast(0.0))
    )
}

fun round2(value: Double): Double = round(value * 100.0) / 100.0

fun formatInr(amount: Double): String {
    return if (amount % 1.0 == 0.0) "₹${amount.toLong()}"
    else "₹${String.format(java.util.Locale.US, "%.2f", amount)}"
}

val INDIAN_MOBILE_REGEX = Regex("^[6-9][0-9]{9}$")

fun isValidIndianMobile(mobile: String): Boolean = INDIAN_MOBILE_REGEX.matches(mobile.trim())

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AppMode { CUSTOMER, PARTNER, ADMIN }
