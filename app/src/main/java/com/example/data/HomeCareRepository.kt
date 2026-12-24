package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class HomeCareRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google first.")

    // --- USER PROFILE ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(UserProfile::class.java, est) else null
            }

    suspend fun ensureUserProfile(
        name: String,
        email: String,
        photoUrl: String,
        preferredLang: String,
        isVerifiedAdmin: Boolean
    ): Result<Unit> = runMutation(OperationType.CREATE, "users/${auth.currentUser?.uid ?: "unknown"}") {
        val uid = requireUserId()
        val ref = db.collection("users").document(uid)
        val existing = ref.get().await()
        if (!existing.exists()) {
            val safeName = name.trim().ifBlank { email.substringBefore("@").ifBlank { "Customer" } }.take(100)
            val safeEmail = email.trim().take(160)
            val role = if (isVerifiedAdmin) UserRole.ADMIN.name else UserRole.CUSTOMER.name
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "name" to safeName,
                "email" to safeEmail,
                "role" to role,
                "accountStatus" to AccountStatus.ACTIVE.name,
                "preferredLang" to if (preferredLang == "en") "en" else "hi",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (photoUrl.isNotBlank()) payload["photoUrl"] = photoUrl.take(500)
            ref.set(payload.filterValues { it != null }).await()
        }
    }

    suspend fun updateUserProfile(
        name: String,
        mobile: String,
        address: String,
        preferredLang: String? = null,
        role: UserRole? = null
    ): Result<Unit> = runMutation(OperationType.UPDATE, "users/${auth.currentUser?.uid ?: "unknown"}") {
        val uid = requireUserId()
        val safeName = name.trim().take(100)
        require(safeName.isNotEmpty()) { "Name is required" }
        val safeMobile = mobile.trim()
        require(safeMobile.isEmpty() || isValidIndianMobile(safeMobile)) {
            "Enter a valid 10-digit Indian mobile number"
        }
        val updates = mutableMapOf<String, Any>(
            "name" to safeName,
            "mobile" to safeMobile.take(15),
            "address" to address.trim().take(300),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (preferredLang != null) {
            updates["preferredLang"] = if (preferredLang == "en") "en" else "hi"
        }
        if (role == UserRole.CUSTOMER || role == UserRole.PARTNER) {
            updates["role"] = role.name
        }
        db.collection("users").document(uid).update(updates).await()
    }

    suspend fun updateUserLanguage(lang: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/${auth.currentUser?.uid ?: "unknown"}") {
            val uid = requireUserId()
            db.collection("users").document(uid).update(
                mapOf(
                    "preferredLang" to if (lang == "en") "en" else "hi",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // --- CATALOG, CATEGORIES, OFFERS & SETTINGS ---

    fun observeCategories(): Flow<List<ServiceCategory>> =
        db.collection("categories")
            .snapshots()
            .map { snap ->
                snap.toObjects(ServiceCategory::class.java, est)
                    .sortedBy { it.sortOrder }
            }

    fun observeServices(): Flow<List<ServiceItem>> =
        db.collection("service_catalog")
            .snapshots()
            .map { snap ->
                snap.toObjects(ServiceItem::class.java, est)
                    .sortedWith(compareByDescending<ServiceItem> { it.popular }.thenBy { it.titleEn })
            }

    fun observeOffers(): Flow<List<OfferBanner>> =
        db.collection("offers")
            .snapshots()
            .map { snap ->
                snap.toObjects(OfferBanner::class.java, est)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observePlatformSettings(): Flow<PlatformSettings> =
        db.collection("platform_settings").document("config")
            .snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(PlatformSettings::class.java, est) ?: PlatformSettings()
                else PlatformSettings()
            }

    // --- BOOKINGS (CUSTOMER) ---

    fun observeCustomerBookings(customerId: String): Flow<List<Booking>> =
        db.collection("bookings")
            .whereEqualTo("customerId", customerId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Booking::class.java, est)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    suspend fun createBooking(
        service: ServiceItem,
        customerName: String,
        customerMobile: String,
        address: String,
        area: String,
        bookingDate: String,
        preferredTime: String,
        problemDescription: String,
        problemPhotoUri: String = "",
        paymentMethod: PaymentMethod,
        settings: PlatformSettings
    ): Result<String> = runMutation(OperationType.CREATE, "bookings") {
        val uid = requireUserId()
        val cleanName = customerName.trim().take(120)
        val cleanMobile = customerMobile.trim()
        val cleanAddress = address.trim().take(350)
        val cleanArea = area.trim().take(120)
        val cleanProblem = problemDescription.trim().take(600)

        require(cleanName.length >= 2) { "Please enter your full name" }
        require(isValidIndianMobile(cleanMobile)) { "Please enter a valid 10-digit Indian mobile number" }
        require(cleanAddress.length >= 5) { "Please enter your complete Budaun address" }
        require(cleanArea.length >= 2) { "Please select your area in Budaun" }
        require(bookingDate.length >= 8) { "Please choose a booking date" }

        val pricing = calculatePricing(
            basePrice = service.basePrice,
            discountPercent = service.discountPercent,
            customerFeePercent = settings.customerFeePercent,
            partnerCommissionPercent = settings.partnerCommissionPercent
        )

        val bookingRef = db.collection("bookings").document()
        val openJobRef = db.collection("open_jobs").document(bookingRef.id)

        val bookingPayload = mutableMapOf<String, Any>(
            "customerId" to uid,
            "partnerId" to "",
            "serviceId" to service.id.ifBlank { "custom" },
            "categoryId" to service.categoryId,
            "serviceTitleHi" to service.titleHi.take(120),
            "serviceTitleEn" to service.titleEn.take(120),
            "customerName" to cleanName,
            "customerMobile" to cleanMobile,
            "address" to cleanAddress,
            "area" to cleanArea,
            "bookingDate" to bookingDate.take(20),
            "preferredTime" to preferredTime.take(40),
            "problemDescription" to cleanProblem,
            "basePrice" to pricing.basePrice,
            "discountAmount" to pricing.discountAmount,
            "customerFeePercent" to pricing.customerFeePercent,
            "customerFeeAmount" to pricing.customerFeeAmount,
            "partnerCommissionPercent" to pricing.partnerCommissionPercent,
            "partnerCommissionAmount" to pricing.partnerCommissionAmount,
            "finalPrice" to pricing.finalCustomerPayable,
            "partnerNetEarning" to pricing.partnerNetEarning,
            "paymentMethod" to paymentMethod.name,
            "paymentStatus" to PaymentStatus.PENDING.name,
            "settlementStatus" to SettlementStatus.PENDING.name,
            "status" to BookingStatus.NEW.name,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (problemPhotoUri.isNotBlank()) {
            bookingPayload["problemPhotoUri"] = problemPhotoUri.take(500)
        }

        val openJobPayload = mapOf(
            "customerId" to uid,
            "categoryId" to service.categoryId,
            "serviceTitleHi" to service.titleHi.take(120),
            "serviceTitleEn" to service.titleEn.take(120),
            "area" to cleanArea,
            "bookingDate" to bookingDate.take(20),
            "preferredTime" to preferredTime.take(40),
            "problemSummary" to cleanProblem.take(200),
            "estimatedPayout" to pricing.partnerNetEarning,
            "paymentMethod" to paymentMethod.name,
            "status" to OpenJobStatus.OPEN.name,
            "assignedPartnerId" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        val batch = db.batch()
        batch.set(bookingRef, bookingPayload)
        batch.set(openJobRef, openJobPayload)
        batch.set(
            db.collection("notifications").document(),
            notificationMap(
                userId = uid,
                bookingId = bookingRef.id,
                titleHi = "नई बुकिंग कन्फर्म हुई",
                titleEn = "New Booking Confirmed",
                bodyHi = "${service.titleHi} • ${bookingDate} (${preferredTime})",
                bodyEn = "${service.titleEn} • ${bookingDate} (${preferredTime})",
                type = "NEW_BOOKING"
            )
        )
        batch.commit().await()
        bookingRef.id
    }

    suspend fun cancelBookingByCustomer(booking: Booking, reason: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "bookings/${booking.id}") {
            requireUserId()
            require(booking.id.isNotBlank()) { "Booking ID missing" }
            val batch = db.batch()
            batch.update(
                db.collection("bookings").document(booking.id),
                mapOf(
                    "status" to BookingStatus.CANCELLED.name,
                    "cancelledReason" to reason.trim().ifBlank { "Cancelled by customer" }.take(300),
                    "partnerCommissionAmount" to 0.0,
                    "partnerNetEarning" to 0.0,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("open_jobs").document(booking.id),
                mapOf(
                    "status" to OpenJobStatus.CANCELLED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val txRef = db.collection("transactions").document()
            batch.set(
                txRef,
                mapOf(
                    "bookingId" to booking.id,
                    "customerId" to booking.customerId,
                    "partnerId" to booking.partnerId,
                    "serviceTitleHi" to booking.serviceTitleHi.take(120),
                    "serviceTitleEn" to booking.serviceTitleEn.take(120),
                    "type" to TransactionType.BOOKING_CANCELLED_NO_COMMISSION.name,
                    "paymentMethod" to booking.paymentMethod,
                    "reference" to "CANCELLED",
                    "grossServiceAmount" to booking.grossAfterDiscount,
                    "applicableCustomerCharge" to 0.0,
                    "customerPaidTotal" to 0.0,
                    "partnerDeduction" to 0.0,
                    "partnerNetEarning" to 0.0,
                    "note" to "No partner commission charged for cancelled booking",
                    "settlementStatus" to SettlementStatus.SETTLED.name,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("notifications").document(),
                notificationMap(
                    userId = booking.customerId,
                    bookingId = booking.id,
                    titleHi = "बुकिंग रद्द की गई",
                    titleEn = "Booking Cancelled",
                    bodyHi = "${booking.serviceTitleHi} रद्द हो गई। कोई शुल्क नहीं लगा।",
                    bodyEn = "${booking.serviceTitleEn} was cancelled. No commission charged.",
                    type = "BOOKING_CANCELLED"
                )
            )
            if (booking.partnerId.isNotBlank()) {
                batch.set(
                    db.collection("notifications").document(),
                    notificationMap(
                        userId = booking.partnerId,
                        bookingId = booking.id,
                        titleHi = "बुकिंग रद्द की गई",
                        titleEn = "Booking Cancelled",
                        bodyHi = "${booking.serviceTitleHi} रद्द हो गई। कोई कटौती (₹0) नहीं लगी।",
                        bodyEn = "${booking.serviceTitleEn} was cancelled. Zero deduction charged.",
                        type = "BOOKING_CANCELLED"
                    )
                )
            }
            batch.commit().await()
        }

    suspend fun markBookingPaidByCustomer(
        booking: Booking,
        paymentMethod: PaymentMethod,
        reference: String
    ): Result<Unit> = runMutation(OperationType.UPDATE, "bookings/${booking.id}") {
        requireUserId()
        val safeRef = reference.trim().ifBlank {
            if (paymentMethod == PaymentMethod.UPI) "UPI-${System.currentTimeMillis()}" else "CASH-CONFIRMED"
        }.take(80)
        val batch = db.batch()
        batch.update(
            db.collection("bookings").document(booking.id),
            mapOf(
                "paymentMethod" to paymentMethod.name,
                "paymentStatus" to PaymentStatus.PAID.name,
                "paymentReference" to safeRef,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        val txRef = db.collection("transactions").document()
        batch.set(
            txRef,
            mapOf(
                "bookingId" to booking.id,
                "customerId" to booking.customerId,
                "partnerId" to booking.partnerId,
                "serviceTitleHi" to booking.serviceTitleHi.take(120),
                "serviceTitleEn" to booking.serviceTitleEn.take(120),
                "type" to TransactionType.PAYMENT_RECEIVED.name,
                "paymentMethod" to paymentMethod.name,
                "reference" to safeRef,
                "grossServiceAmount" to booking.grossAfterDiscount,
                "applicableCustomerCharge" to booking.customerFeeAmount,
                "customerPaidTotal" to booking.finalPrice,
                "partnerDeduction" to booking.effectivePartnerCommission,
                "partnerNetEarning" to booking.effectivePartnerNetEarning,
                "note" to "Customer payment recorded (single payment protected)",
                "settlementStatus" to SettlementStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            db.collection("notifications").document(),
            notificationMap(
                userId = booking.customerId,
                bookingId = booking.id,
                titleHi = "भुगतान अपडेट",
                titleEn = "Payment Update",
                bodyHi = "${booking.serviceTitleHi}: ${formatInr(booking.finalPrice)} भुगतान दर्ज।",
                bodyEn = "${booking.serviceTitleEn}: ${formatInr(booking.finalPrice)} payment recorded.",
                type = "PAYMENT_UPDATE"
            )
        )
        batch.commit().await()
    }

    // --- TERMS & CONDITIONS ACCEPTANCE ---

    fun observeMyTcAcceptances(userId: String): Flow<List<TcAcceptance>> =
        db.collection("tc_acceptances")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(TcAcceptance::class.java, est)
                    .sortedByDescending { it.acceptedAt ?: Timestamp(0, 0) }
            }

    fun observeAllTcAcceptancesAdmin(): Flow<List<TcAcceptance>> =
        db.collection("tc_acceptances")
            .snapshots()
            .map { snap ->
                snap.toObjects(TcAcceptance::class.java, est)
                    .sortedByDescending { it.acceptedAt ?: Timestamp(0, 0) }
            }

    suspend fun saveTcAcceptance(
        role: UserRole,
        userName: String,
        userEmail: String,
        settings: PlatformSettings
    ): Result<Unit> = runMutation(OperationType.CREATE, "tc_acceptances") {
        val uid = requireUserId()
        require(role == UserRole.CUSTOMER || role == UserRole.PARTNER) {
            "Role must be CUSTOMER or PARTNER"
        }
        val ref = db.collection("tc_acceptances").document()
        ref.set(
            mapOf(
                "userId" to uid,
                "userName" to userName.trim().ifBlank { userEmail.substringBefore("@").ifBlank { "User" } }.take(120),
                "userEmail" to userEmail.trim().take(160),
                "role" to role.name,
                "tcVersion" to TC_VERSION,
                "customerFeePercentSnapshot" to settings.customerFeePercent,
                "partnerCommissionPercentSnapshot" to settings.partnerCommissionPercent,
                "acceptedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // --- TRANSACTION LEDGER ---

    fun observeCustomerTransactions(customerId: String): Flow<List<TransactionRecord>> =
        db.collection("transactions")
            .whereEqualTo("customerId", customerId)
            .snapshots()
            .map { snap ->
                snap.toObjects(TransactionRecord::class.java, est)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observePartnerTransactions(partnerId: String): Flow<List<TransactionRecord>> =
        db.collection("transactions")
            .whereEqualTo("partnerId", partnerId)
            .snapshots()
            .map { snap ->
                snap.toObjects(TransactionRecord::class.java, est)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeAllTransactionsAdmin(): Flow<List<TransactionRecord>> =
        db.collection("transactions")
            .snapshots()
            .map { snap ->
                snap.toObjects(TransactionRecord::class.java, est)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    suspend fun markTransactionSettledAdmin(txId: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "transactions/$txId") {
            requireUserId()
            db.collection("transactions").document(txId).update(
                mapOf("settlementStatus" to SettlementStatus.SETTLED.name)
            ).await()
        }

    // --- NOTIFICATIONS (ready for WhatsApp/SMS relay via Cloud Functions) ---

    fun observeNotifications(userId: String): Flow<List<NotificationRecord>> =
        db.collection("notifications")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(NotificationRecord::class.java, est)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    suspend fun markNotificationRead(notifId: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "notifications/$notifId") {
            requireUserId()
            db.collection("notifications").document(notifId).update(
                mapOf("read" to true)
            ).await()
        }

    private fun notificationMap(
        userId: String,
        bookingId: String,
        titleHi: String,
        titleEn: String,
        bodyHi: String,
        bodyEn: String,
        type: String
    ): Map<String, Any> = mapOf(
        "userId" to userId,
        "bookingId" to bookingId,
        "titleHi" to titleHi.take(140),
        "titleEn" to titleEn.take(140),
        "bodyHi" to bodyHi.take(400),
        "bodyEn" to bodyEn.take(400),
        "type" to type.take(60),
        "read" to false,
        "createdAt" to FieldValue.serverTimestamp()
    )

    // --- PARTNER REGISTRATION & JOBS ---

    fun observePartnerProfile(userId: String): Flow<PartnerProfile?> =
        db.collection("partners").document(userId)
            .snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(PartnerProfile::class.java, est) else null
            }

    fun observeOpenJobs(): Flow<List<OpenJob>> =
        db.collection("open_jobs")
            .whereEqualTo("status", OpenJobStatus.OPEN.name)
            .snapshots()
            .map { snap ->
                snap.toObjects(OpenJob::class.java, est)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observePartnerBookings(partnerId: String): Flow<List<Booking>> =
        db.collection("bookings")
            .whereEqualTo("partnerId", partnerId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Booking::class.java, est)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    suspend fun savePartnerRegistration(
        existing: PartnerProfile?,
        fullName: String,
        mobile: String,
        address: String,
        profilePhotoUri: String,
        categoryId: String,
        experienceYears: Int,
        serviceArea: String,
        idDocType: String,
        idDocNumber: String,
        idDocPhotoUri: String,
        payoutMethod: String,
        upiOrAccount: String,
        ifscCode: String
    ): Result<Unit> = runMutation(OperationType.WRITE, "partners/${auth.currentUser?.uid ?: "unknown"}") {
        val uid = requireUserId()
        val cleanName = fullName.trim().take(120)
        val cleanMobile = mobile.trim()
        val cleanAddress = address.trim().take(350)
        val cleanArea = serviceArea.trim().take(150)
        val cleanIdNumber = idDocNumber.trim().take(40)
        val cleanPayout = upiOrAccount.trim().take(80)

        require(cleanName.length >= 2) { "Full name is required" }
        require(isValidIndianMobile(cleanMobile)) { "Enter a valid 10-digit Indian mobile number" }
        require(cleanAddress.length >= 5) { "Complete address is required" }
        require(cleanArea.length >= 2) { "Service area is required" }
        require(cleanIdNumber.length >= 4) { "Valid ID document number is required" }
        require(cleanPayout.length >= 3) { "Valid UPI ID or Bank account is required" }

        val ref = db.collection("partners").document(uid)
        val safeExp = experienceYears.coerceIn(0, 60).toLong()
        val safeMethod = if (payoutMethod == "BANK") "BANK" else "UPI"

        if (existing == null) {
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "fullName" to cleanName,
                "mobile" to cleanMobile,
                "address" to cleanAddress,
                "categoryId" to categoryId,
                "experienceYears" to safeExp,
                "serviceArea" to cleanArea,
                "idDocType" to idDocType.take(50),
                "idDocNumber" to cleanIdNumber,
                "payoutMethod" to safeMethod,
                "upiOrAccount" to cleanPayout,
                "approvalStatus" to ApprovalStatus.PENDING.name,
                "completedJobs" to 0L,
                "totalEarnings" to 0.0,
                "pendingPayout" to 0.0,
                "rating" to 5.0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (profilePhotoUri.isNotBlank()) payload["profilePhotoUri"] = profilePhotoUri.take(500)
            if (idDocPhotoUri.isNotBlank()) payload["idDocPhotoUri"] = idDocPhotoUri.take(500)
            if (ifscCode.isNotBlank()) payload["ifscCode"] = ifscCode.trim().take(20)
            ref.set(payload.filterValues { it != null }).await()
        } else {
            val updates = mutableMapOf<String, Any>(
                "fullName" to cleanName,
                "mobile" to cleanMobile,
                "address" to cleanAddress,
                "categoryId" to categoryId,
                "experienceYears" to safeExp,
                "serviceArea" to cleanArea,
                "idDocType" to idDocType.take(50),
                "idDocNumber" to cleanIdNumber,
                "payoutMethod" to safeMethod,
                "upiOrAccount" to cleanPayout,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (profilePhotoUri.isNotBlank()) updates["profilePhotoUri"] = profilePhotoUri.take(500)
            if (idDocPhotoUri.isNotBlank()) updates["idDocPhotoUri"] = idDocPhotoUri.take(500)
            if (ifscCode.isNotBlank()) updates["ifscCode"] = ifscCode.trim().take(20)
            ref.update(updates).await()
        }
    }

    suspend fun acceptOpenJob(bookingId: String, partner: PartnerProfile): Result<Unit> =
        runMutation(OperationType.UPDATE, "bookings/$bookingId") {
            val uid = requireUserId()
            check(partner.approvalEnum == ApprovalStatus.APPROVED) {
                "Admin approval required before accepting bookings"
            }
            val batch = db.batch()
            batch.update(
                db.collection("bookings").document(bookingId),
                mapOf(
                    "partnerId" to uid,
                    "partnerName" to partner.fullName.take(120),
                    "partnerMobile" to partner.mobile.take(20),
                    "status" to BookingStatus.ACCEPTED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("open_jobs").document(bookingId),
                mapOf(
                    "status" to OpenJobStatus.ASSIGNED.name,
                    "assignedPartnerId" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
        }

    suspend fun updatePartnerBookingStatus(booking: Booking, nextStatus: BookingStatus): Result<Unit> =
        runMutation(OperationType.UPDATE, "bookings/${booking.id}") {
            requireUserId()
            require(
                nextStatus == BookingStatus.ON_THE_WAY ||
                    nextStatus == BookingStatus.WORK_STARTED ||
                    nextStatus == BookingStatus.COMPLETED
            ) { "Invalid partner status transition" }
            val batch = db.batch()
            batch.update(
                db.collection("bookings").document(booking.id),
                mapOf(
                    "status" to nextStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (nextStatus == BookingStatus.COMPLETED) {
                val txRef = db.collection("transactions").document()
                batch.set(
                    txRef,
                    mapOf(
                        "bookingId" to booking.id,
                        "customerId" to booking.customerId,
                        "partnerId" to booking.partnerId,
                        "serviceTitleHi" to booking.serviceTitleHi.take(120),
                        "serviceTitleEn" to booking.serviceTitleEn.take(120),
                        "type" to TransactionType.JOB_COMPLETED_SETTLEMENT.name,
                        "paymentMethod" to booking.paymentMethod,
                        "reference" to "COMPLETED",
                        "grossServiceAmount" to booking.grossAfterDiscount,
                        "applicableCustomerCharge" to booking.customerFeeAmount,
                        "customerPaidTotal" to booking.finalPrice,
                        "partnerDeduction" to booking.partnerCommissionAmount,
                        "partnerNetEarning" to booking.partnerNetEarning,
                        "note" to "Service completed successfully; applicable deduction applied",
                        "settlementStatus" to SettlementStatus.PENDING.name,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(
                db.collection("notifications").document(),
                notificationMap(
                    userId = booking.customerId,
                    bookingId = booking.id,
                    titleHi = nextStatus.labelHi,
                    titleEn = nextStatus.labelEn,
                    bodyHi = "${booking.serviceTitleHi} की स्थिति अपडेट हुई: ${nextStatus.labelHi}",
                    bodyEn = "${booking.serviceTitleEn} status updated to ${nextStatus.labelEn}",
                    type = nextStatus.name
                )
            )
            batch.commit().await()
        }

    suspend fun recordPaymentByPartner(booking: Booking, reference: String): Result<Unit> =
        runMutation(OperationType.UPDATE, "bookings/${booking.id}") {
            requireUserId()
            val safeRef = reference.trim().ifBlank { "COLLECTED-BY-PARTNER" }.take(80)
            val batch = db.batch()
            batch.update(
                db.collection("bookings").document(booking.id),
                mapOf(
                    "paymentStatus" to PaymentStatus.PAID.name,
                    "paymentReference" to safeRef,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val txRef = db.collection("transactions").document()
            batch.set(
                txRef,
                mapOf(
                    "bookingId" to booking.id,
                    "customerId" to booking.customerId,
                    "partnerId" to booking.partnerId,
                    "serviceTitleHi" to booking.serviceTitleHi.take(120),
                    "serviceTitleEn" to booking.serviceTitleEn.take(120),
                    "type" to TransactionType.PAYMENT_RECEIVED.name,
                    "paymentMethod" to booking.paymentMethod,
                    "reference" to safeRef,
                    "grossServiceAmount" to booking.grossAfterDiscount,
                    "applicableCustomerCharge" to booking.customerFeeAmount,
                    "customerPaidTotal" to booking.finalPrice,
                    "partnerDeduction" to booking.effectivePartnerCommission,
                    "partnerNetEarning" to booking.effectivePartnerNetEarning,
                    "note" to "Payment collected by assigned partner",
                    "settlementStatus" to SettlementStatus.PENDING.name,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("notifications").document(),
                notificationMap(
                    userId = booking.customerId,
                    bookingId = booking.id,
                    titleHi = "भुगतान प्राप्त",
                    titleEn = "Payment Received",
                    bodyHi = "${booking.serviceTitleHi}: ${formatInr(booking.finalPrice)} प्राप्त।",
                    bodyEn = "${booking.serviceTitleEn}: ${formatInr(booking.finalPrice)} collected.",
                    type = "PAYMENT_UPDATE"
                )
            )
            batch.commit().await()
        }

    // --- ADMIN OPERATIONS ---

    fun observeAllUsersAdmin(): Flow<List<UserProfile>> =
        db.collection("users")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserProfile::class.java, est)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeAllPartnersAdmin(): Flow<List<PartnerProfile>> =
        db.collection("partners")
            .snapshots()
            .map { snap ->
                snap.toObjects(PartnerProfile::class.java, est)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeAllBookingsAdmin(): Flow<List<Booking>> =
        db.collection("bookings")
            .snapshots()
            .map { snap ->
                snap.toObjects(Booking::class.java, est)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    suspend fun seedDefaultCatalogAdmin(): Result<Unit> =
        runMutation(OperationType.WRITE, "service_catalog") {
            requireUserId()
            val batch = db.batch()
            DefaultCatalog.categories.forEach { cat ->
                batch.set(
                    db.collection("categories").document(cat.id),
                    mapOf(
                        "nameHi" to cat.nameHi,
                        "nameEn" to cat.nameEn,
                        "iconKey" to cat.iconKey,
                        "sortOrder" to cat.sortOrder,
                        "active" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            DefaultCatalog.services.forEach { svc ->
                batch.set(
                    db.collection("service_catalog").document(svc.id),
                    mapOf(
                        "categoryId" to svc.categoryId,
                        "titleHi" to svc.titleHi,
                        "titleEn" to svc.titleEn,
                        "descriptionHi" to svc.descriptionHi,
                        "descriptionEn" to svc.descriptionEn,
                        "basePrice" to svc.basePrice,
                        "discountPercent" to svc.discountPercent,
                        "durationLabel" to svc.durationLabel,
                        "popular" to svc.popular,
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            DefaultCatalog.offers.forEach { offer ->
                batch.set(
                    db.collection("offers").document(offer.id),
                    mapOf(
                        "titleHi" to offer.titleHi,
                        "titleEn" to offer.titleEn,
                        "subtitleHi" to offer.subtitleHi,
                        "subtitleEn" to offer.subtitleEn,
                        "couponCode" to offer.couponCode,
                        "discountPercent" to offer.discountPercent,
                        "active" to offer.active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(
                db.collection("platform_settings").document("config"),
                mapOf(
                    "customerFeePercent" to DEFAULT_CUSTOMER_FEE_PERCENT,
                    "partnerCommissionPercent" to DEFAULT_PARTNER_COMMISSION_PERCENT,
                    "supportPhone" to "+919800000000",
                    "supportEmail" to DefaultCatalog.ADMIN_EMAIL,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
        }

    suspend fun updatePartnerApprovalAdmin(partnerId: String, status: ApprovalStatus): Result<Unit> =
        runMutation(OperationType.UPDATE, "partners/$partnerId") {
            requireUserId()
            db.collection("partners").document(partnerId).update(
                mapOf(
                    "approvalStatus" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun updateUserAccountStatusAdmin(userId: String, status: AccountStatus): Result<Unit> =
        runMutation(OperationType.UPDATE, "users/$userId") {
            requireUserId()
            db.collection("users").document(userId).update(
                mapOf(
                    "accountStatus" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun assignPartnerAdmin(bookingId: String, partner: PartnerProfile): Result<Unit> =
        runMutation(OperationType.UPDATE, "bookings/$bookingId") {
            requireUserId()
            val batch = db.batch()
            batch.update(
                db.collection("bookings").document(bookingId),
                mapOf(
                    "partnerId" to partner.userId,
                    "partnerName" to partner.fullName.take(120),
                    "partnerMobile" to partner.mobile.take(20),
                    "status" to BookingStatus.PARTNER_ASSIGNED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val openJobRef = db.collection("open_jobs").document(bookingId)
            val openSnap = openJobRef.get().await()
            if (openSnap.exists()) {
                batch.update(
                    openJobRef,
                    mapOf(
                        "status" to OpenJobStatus.ASSIGNED.name,
                        "assignedPartnerId" to partner.userId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
        }

    suspend fun updateBookingStatusAdmin(
        booking: Booking,
        status: BookingStatus,
        reason: String = ""
    ): Result<Unit> = runMutation(OperationType.UPDATE, "bookings/${booking.id}") {
        requireUserId()
        val updates = mutableMapOf<String, Any>(
            "status" to status.name,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (reason.isNotBlank()) updates["cancelledReason"] = reason.trim().take(300)
        if (status == BookingStatus.CANCELLED) {
            updates["partnerCommissionAmount"] = 0.0
            updates["partnerNetEarning"] = 0.0
        }
        val batch = db.batch()
        batch.update(db.collection("bookings").document(booking.id), updates)
        if (status == BookingStatus.CANCELLED) {
            batch.set(
                db.collection("transactions").document(),
                mapOf(
                    "bookingId" to booking.id,
                    "customerId" to booking.customerId,
                    "partnerId" to booking.partnerId,
                    "serviceTitleHi" to booking.serviceTitleHi.take(120),
                    "serviceTitleEn" to booking.serviceTitleEn.take(120),
                    "type" to TransactionType.BOOKING_CANCELLED_NO_COMMISSION.name,
                    "paymentMethod" to booking.paymentMethod,
                    "reference" to "ADMIN-CANCELLED",
                    "grossServiceAmount" to booking.grossAfterDiscount,
                    "applicableCustomerCharge" to 0.0,
                    "customerPaidTotal" to 0.0,
                    "partnerDeduction" to 0.0,
                    "partnerNetEarning" to 0.0,
                    "note" to "Cancelled by admin — zero partner commission charged",
                    "settlementStatus" to SettlementStatus.SETTLED.name,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        } else if (status == BookingStatus.COMPLETED) {
            batch.set(
                db.collection("transactions").document(),
                mapOf(
                    "bookingId" to booking.id,
                    "customerId" to booking.customerId,
                    "partnerId" to booking.partnerId,
                    "serviceTitleHi" to booking.serviceTitleHi.take(120),
                    "serviceTitleEn" to booking.serviceTitleEn.take(120),
                    "type" to TransactionType.JOB_COMPLETED_SETTLEMENT.name,
                    "paymentMethod" to booking.paymentMethod,
                    "reference" to "ADMIN-COMPLETED",
                    "grossServiceAmount" to booking.grossAfterDiscount,
                    "applicableCustomerCharge" to booking.customerFeeAmount,
                    "customerPaidTotal" to booking.finalPrice,
                    "partnerDeduction" to booking.partnerCommissionAmount,
                    "partnerNetEarning" to booking.partnerNetEarning,
                    "note" to "Marked completed by admin; applicable deduction applied",
                    "settlementStatus" to SettlementStatus.PENDING.name,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.set(
            db.collection("notifications").document(),
            notificationMap(
                userId = booking.customerId,
                bookingId = booking.id,
                titleHi = status.labelHi,
                titleEn = status.labelEn,
                bodyHi = "${booking.serviceTitleHi} की स्थिति अपडेट हुई: ${status.labelHi}",
                bodyEn = "${booking.serviceTitleEn} status updated to ${status.labelEn}",
                type = status.name
            )
        )
        if (booking.partnerId.isNotBlank() && status in listOf(BookingStatus.PARTNER_ASSIGNED, BookingStatus.CANCELLED)) {
            batch.set(
                db.collection("notifications").document(),
                notificationMap(
                    userId = booking.partnerId,
                    bookingId = booking.id,
                    titleHi = status.labelHi,
                    titleEn = status.labelEn,
                    bodyHi = if (status == BookingStatus.CANCELLED) "${booking.serviceTitleHi} रद्द। कोई कटौती (₹0) नहीं।"
                    else "${booking.serviceTitleHi} आपको सौंपी गई।",
                    bodyEn = if (status == BookingStatus.CANCELLED) "${booking.serviceTitleEn} cancelled. Zero deduction charged."
                    else "${booking.serviceTitleEn} has been assigned to you.",
                    type = status.name
                )
            )
        }
        batch.commit().await()
    }

    suspend fun updateBookingPaymentAdmin(bookingId: String, paymentStatus: PaymentStatus): Result<Unit> =
        runMutation(OperationType.UPDATE, "bookings/$bookingId") {
            requireUserId()
            db.collection("bookings").document(bookingId).update(
                mapOf(
                    "paymentStatus" to paymentStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun saveServiceAdmin(item: ServiceItem): Result<Unit> =
        runMutation(OperationType.WRITE, "service_catalog") {
            requireUserId()
            val ref = if (item.id.isBlank()) db.collection("service_catalog").document()
            else db.collection("service_catalog").document(item.id)
            val snap = if (item.id.isNotBlank()) ref.get().await() else null
            if (snap != null && snap.exists()) {
                ref.update(
                    mapOf(
                        "categoryId" to item.categoryId,
                        "titleHi" to item.titleHi.trim().take(120),
                        "titleEn" to item.titleEn.trim().take(120),
                        "descriptionHi" to item.descriptionHi.trim().take(500),
                        "descriptionEn" to item.descriptionEn.trim().take(500),
                        "basePrice" to item.basePrice.coerceIn(0.0, 1000000.0),
                        "discountPercent" to item.discountPercent.coerceIn(0.0, 90.0),
                        "durationLabel" to item.durationLabel.trim().take(60),
                        "popular" to item.popular,
                        "active" to item.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "categoryId" to item.categoryId,
                        "titleHi" to item.titleHi.trim().take(120),
                        "titleEn" to item.titleEn.trim().take(120),
                        "descriptionHi" to item.descriptionHi.trim().take(500),
                        "descriptionEn" to item.descriptionEn.trim().take(500),
                        "basePrice" to item.basePrice.coerceIn(0.0, 1000000.0),
                        "discountPercent" to item.discountPercent.coerceIn(0.0, 90.0),
                        "durationLabel" to item.durationLabel.trim().take(60),
                        "popular" to item.popular,
                        "active" to item.active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

    suspend fun saveCategoryAdmin(category: ServiceCategory): Result<Unit> =
        runMutation(OperationType.WRITE, "categories") {
            requireUserId()
            val cleanId = category.id.trim().lowercase().replace(Regex("[^a-z0-9_\\-]"), "_")
                .ifBlank { "cat_${System.currentTimeMillis()}" }.take(64)
            val ref = db.collection("categories").document(cleanId)
            ref.set(
                mapOf(
                    "nameHi" to category.nameHi.trim().take(100),
                    "nameEn" to category.nameEn.trim().take(100),
                    "iconKey" to category.iconKey.ifBlank { "home_repair_service" }.take(50),
                    "sortOrder" to category.sortOrder.coerceIn(0L, 999L),
                    "active" to category.active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun deleteCategoryAdmin(categoryId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "categories/$categoryId") {
            requireUserId()
            db.collection("categories").document(categoryId).delete().await()
        }

    suspend fun deleteServiceAdmin(serviceId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "service_catalog/$serviceId") {
            requireUserId()
            db.collection("service_catalog").document(serviceId).delete().await()
        }

    suspend fun saveOfferAdmin(offer: OfferBanner): Result<Unit> =
        runMutation(OperationType.WRITE, "offers") {
            requireUserId()
            val ref = if (offer.id.isBlank()) db.collection("offers").document()
            else db.collection("offers").document(offer.id)
            val snap = if (offer.id.isNotBlank()) ref.get().await() else null
            if (snap != null && snap.exists()) {
                ref.update(
                    mapOf(
                        "titleHi" to offer.titleHi.trim().take(120),
                        "titleEn" to offer.titleEn.trim().take(120),
                        "subtitleHi" to offer.subtitleHi.trim().take(300),
                        "subtitleEn" to offer.subtitleEn.trim().take(300),
                        "couponCode" to offer.couponCode.trim().uppercase().take(32),
                        "discountPercent" to offer.discountPercent.coerceIn(0.0, 90.0),
                        "active" to offer.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "titleHi" to offer.titleHi.trim().take(120),
                        "titleEn" to offer.titleEn.trim().take(120),
                        "subtitleHi" to offer.subtitleHi.trim().take(300),
                        "subtitleEn" to offer.subtitleEn.trim().take(300),
                        "couponCode" to offer.couponCode.trim().uppercase().take(32),
                        "discountPercent" to offer.discountPercent.coerceIn(0.0, 90.0),
                        "active" to offer.active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

    suspend fun deleteOfferAdmin(offerId: String): Result<Unit> =
        runMutation(OperationType.DELETE, "offers/$offerId") {
            requireUserId()
            db.collection("offers").document(offerId).delete().await()
        }

    suspend fun savePlatformSettingsAdmin(
        customerFeePercent: Double,
        partnerCommissionPercent: Double,
        supportPhone: String,
        supportEmail: String
    ): Result<Unit> = runMutation(OperationType.WRITE, "platform_settings/config") {
        requireUserId()
        db.collection("platform_settings").document("config").set(
            mapOf(
                "customerFeePercent" to customerFeePercent.coerceIn(0.0, 25.0),
                "partnerCommissionPercent" to partnerCommissionPercent.coerceIn(0.0, 30.0),
                "supportPhone" to supportPhone.trim().take(20),
                "supportEmail" to supportEmail.trim().take(160),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    private suspend fun <T> runMutation(
        op: OperationType,
        path: String,
        block: suspend () -> T
    ): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }
}
