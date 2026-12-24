package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountStatus
import com.example.data.AppMode
import com.example.data.ApprovalStatus
import com.example.data.Booking
import com.example.data.BookingStatus
import com.example.data.DefaultCatalog
import com.example.data.HomeCareRepository
import com.example.data.LanguagePrefs
import com.example.data.NotificationRecord
import com.example.data.OfferBanner
import com.example.data.OpenJob
import com.example.data.OperationType
import com.example.data.PartnerProfile
import com.example.data.PaymentMethod
import com.example.data.PaymentStatus
import com.example.data.PlatformSettings
import com.example.data.ServiceCategory
import com.example.data.ServiceItem
import com.example.data.TC_VERSION
import com.example.data.TcAcceptance
import com.example.data.TransactionRecord
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.friendlyMessage
import com.example.data.handleFirestoreError
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val repository: HomeCareRepository,
    private val languagePrefs: LanguagePrefs,
    val currentUserId: String,
    val currentUserEmail: String,
    val currentUserName: String,
    val currentUserPhoto: String,
    val isVerifiedAdmin: Boolean
) : ViewModel() {

    private val _appMode = MutableStateFlow(AppMode.CUSTOMER)
    val appMode: StateFlow<AppMode> = _appMode.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _lastCreatedBookingId = MutableStateFlow<String?>(null)
    val lastCreatedBookingId: StateFlow<String?> = _lastCreatedBookingId.asStateFlow()

    val language: StateFlow<String> = languagePrefs.languageFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "hi")

    val userProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .toUiState(OperationType.GET, "users/$currentUserId", null)

    val partnerProfile: StateFlow<UiState<PartnerProfile?>> =
        repository.observePartnerProfile(currentUserId)
            .toUiState(OperationType.GET, "partners/$currentUserId", null)

    val categories: StateFlow<List<ServiceCategory>> =
        repository.observeCategories()
            .map { list -> list.ifEmpty { DefaultCatalog.categories } }
            .catch { error ->
                unwrapAndLog(error, OperationType.LIST, "categories")
                emit(DefaultCatalog.categories)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DefaultCatalog.categories)

    val services: StateFlow<List<ServiceItem>> =
        repository.observeServices()
            .map { list -> list.ifEmpty { DefaultCatalog.services } }
            .catch { error ->
                unwrapAndLog(error, OperationType.LIST, "service_catalog")
                emit(DefaultCatalog.services)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DefaultCatalog.services)

    val offers: StateFlow<List<OfferBanner>> =
        repository.observeOffers()
            .map { list -> list.ifEmpty { DefaultCatalog.offers } }
            .catch { error ->
                unwrapAndLog(error, OperationType.LIST, "offers")
                emit(DefaultCatalog.offers)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DefaultCatalog.offers)

    val platformSettings: StateFlow<PlatformSettings> =
        repository.observePlatformSettings()
            .catch { error ->
                unwrapAndLog(error, OperationType.GET, "platform_settings/config")
                emit(PlatformSettings())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PlatformSettings())

    val customerBookings: StateFlow<UiState<List<Booking>>> =
        repository.observeCustomerBookings(currentUserId)
            .toUiState(OperationType.LIST, "bookings", emptyList())

    val openJobs: StateFlow<UiState<List<OpenJob>>> =
        repository.observeOpenJobs()
            .toUiState(OperationType.LIST, "open_jobs", emptyList())

    val partnerBookings: StateFlow<UiState<List<Booking>>> =
        repository.observePartnerBookings(currentUserId)
            .toUiState(OperationType.LIST, "bookings", emptyList())

    val myTcAcceptances: StateFlow<List<TcAcceptance>> =
        repository.observeMyTcAcceptances(currentUserId)
            .catch { error ->
                unwrapAndLog(error, OperationType.LIST, "tc_acceptances")
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val hasAcceptedCustomerTc: StateFlow<Boolean> =
        myTcAcceptances
            .map { list -> list.any { it.role == UserRole.CUSTOMER.name && it.tcVersion == TC_VERSION } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val hasAcceptedPartnerTc: StateFlow<Boolean> =
        myTcAcceptances
            .map { list -> list.any { it.role == UserRole.PARTNER.name && it.tcVersion == TC_VERSION } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val customerTransactions: StateFlow<UiState<List<TransactionRecord>>> =
        repository.observeCustomerTransactions(currentUserId)
            .toUiState(OperationType.LIST, "transactions", emptyList())

    val partnerTransactions: StateFlow<UiState<List<TransactionRecord>>> =
        repository.observePartnerTransactions(currentUserId)
            .toUiState(OperationType.LIST, "transactions", emptyList())

    val notifications: StateFlow<List<NotificationRecord>> =
        repository.observeNotifications(currentUserId)
            .catch { error ->
                unwrapAndLog(error, OperationType.LIST, "notifications")
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val unreadNotificationsCount: StateFlow<Int> =
        notifications
            .map { list -> list.count { !it.read } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    // Admin streams are ONLY attached when isVerifiedAdmin == true
    val adminUsers: StateFlow<UiState<List<UserProfile>>> = if (isVerifiedAdmin) {
        repository.observeAllUsersAdmin()
            .toUiState(OperationType.LIST, "users", emptyList())
    } else {
        MutableStateFlow(UiState.Success(emptyList()))
    }

    val adminPartners: StateFlow<UiState<List<PartnerProfile>>> = if (isVerifiedAdmin) {
        repository.observeAllPartnersAdmin()
            .toUiState(OperationType.LIST, "partners", emptyList())
    } else {
        MutableStateFlow(UiState.Success(emptyList()))
    }

    val adminBookings: StateFlow<UiState<List<Booking>>> = if (isVerifiedAdmin) {
        repository.observeAllBookingsAdmin()
            .toUiState(OperationType.LIST, "bookings", emptyList())
    } else {
        MutableStateFlow(UiState.Success(emptyList()))
    }

    val adminTransactions: StateFlow<UiState<List<TransactionRecord>>> = if (isVerifiedAdmin) {
        repository.observeAllTransactionsAdmin()
            .toUiState(OperationType.LIST, "transactions", emptyList())
    } else {
        MutableStateFlow(UiState.Success(emptyList()))
    }

    val adminTcAcceptances: StateFlow<UiState<List<TcAcceptance>>> = if (isVerifiedAdmin) {
        repository.observeAllTcAcceptancesAdmin()
            .toUiState(OperationType.LIST, "tc_acceptances", emptyList())
    } else {
        MutableStateFlow(UiState.Success(emptyList()))
    }

    init {
        viewModelScope.launch {
            val lang = language.value
            repository.ensureUserProfile(
                name = currentUserName,
                email = currentUserEmail,
                photoUrl = currentUserPhoto,
                preferredLang = lang,
                isVerifiedAdmin = isVerifiedAdmin
            )
        }
    }

    private fun isHindi(): Boolean = language.value != "en"

    fun switchMode(mode: AppMode) {
        if (mode == AppMode.ADMIN && !isVerifiedAdmin) {
            postMessage(
                if (isHindi()) "केवल अधिकृत एडमिन ही इस पैनल को देख सकते हैं।"
                else "Only authorized admins can access the Admin Dashboard."
            )
            return
        }
        _appMode.value = mode
        if (mode != AppMode.ADMIN) {
            viewModelScope.launch {
                val targetRole = if (mode == AppMode.PARTNER) UserRole.PARTNER else UserRole.CUSTOMER
                val existing = (userProfile.value as? UiState.Success)?.data
                if (existing != null && existing.role != targetRole.name && existing.role != UserRole.ADMIN.name) {
                    repository.updateUserProfile(
                        name = existing.name.ifBlank { currentUserName },
                        mobile = existing.mobile,
                        address = existing.address,
                        role = targetRole
                    )
                }
            }
        }
    }

    fun toggleLanguage() {
        val next = if (language.value == "hi") "en" else "hi"
        viewModelScope.launch {
            languagePrefs.setLanguage(next)
            repository.updateUserLanguage(next)
        }
    }

    fun setLanguage(lang: String) {
        viewModelScope.launch {
            languagePrefs.setLanguage(lang)
            repository.updateUserLanguage(lang)
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun clearLastCreatedBooking() {
        _lastCreatedBookingId.value = null
    }

    private fun postMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    // --- CUSTOMER ACTIONS ---

    fun updateProfile(name: String, mobile: String, address: String) {
        runAction(
            successHi = "प्रोफ़ाइल अपडेट हो गई।",
            successEn = "Profile updated successfully."
        ) {
            repository.updateUserProfile(name, mobile, address)
        }
    }

    fun createBooking(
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
        onSuccess: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createBooking(
                service = service,
                customerName = customerName,
                customerMobile = customerMobile,
                address = address,
                area = area,
                bookingDate = bookingDate,
                preferredTime = preferredTime,
                problemDescription = problemDescription,
                problemPhotoUri = problemPhotoUri,
                paymentMethod = paymentMethod,
                settings = platformSettings.value
            )
            _isBusy.value = false
            result.onSuccess { id ->
                _lastCreatedBookingId.value = id
                postMessage(
                    if (isHindi()) "बुकिंग सफलतापूर्वक हो गई!" else "Booking confirmed successfully!"
                )
                onSuccess(id)
            }.onFailure { err ->
                postMessage(err.friendlyMessage(isHindi()))
            }
        }
    }

    fun acceptTerms(role: UserRole, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val resolvedName = (userProfile.value as? UiState.Success)?.data?.name
                ?.ifBlank { currentUserName } ?: currentUserName
            val result = repository.saveTcAcceptance(
                role = role,
                userName = resolvedName,
                userEmail = currentUserEmail,
                settings = platformSettings.value
            )
            _isBusy.value = false
            result.onSuccess {
                postMessage(
                    if (isHindi()) "नियम और शर्तें स्वीकृत एवं दर्ज की गईं।"
                    else "Terms & Conditions accepted and recorded."
                )
                onSuccess()
            }.onFailure { err ->
                postMessage(err.friendlyMessage(isHindi()))
            }
        }
    }

    fun cancelBooking(booking: Booking, reason: String) {
        runAction(
            successHi = "बुकिंग रद्द कर दी गई। कोई पार्टनर कमीशन नहीं लगा।",
            successEn = "Booking cancelled. No partner commission charged."
        ) {
            repository.cancelBookingByCustomer(booking, reason)
        }
    }

    fun confirmCustomerPayment(
        booking: Booking,
        paymentMethod: PaymentMethod,
        reference: String
    ) {
        runAction(
            successHi = "भुगतान सफलतापूर्वक दर्ज किया गया।",
            successEn = "Payment recorded successfully."
        ) {
            repository.markBookingPaidByCustomer(booking, paymentMethod, reference)
        }
    }

    // --- PARTNER ACTIONS ---

    fun savePartnerRegistration(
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
        ifscCode: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.savePartnerRegistration(
                existing = existing,
                fullName = fullName,
                mobile = mobile,
                address = address,
                profilePhotoUri = profilePhotoUri,
                categoryId = categoryId,
                experienceYears = experienceYears,
                serviceArea = serviceArea,
                idDocType = idDocType,
                idDocNumber = idDocNumber,
                idDocPhotoUri = idDocPhotoUri,
                payoutMethod = payoutMethod,
                upiOrAccount = upiOrAccount,
                ifscCode = ifscCode
            )
            _isBusy.value = false
            result.onSuccess {
                postMessage(
                    if (isHindi()) "पार्टनर विवरण सुरक्षित किया गया।" else "Partner profile saved."
                )
                onSuccess()
            }.onFailure { err ->
                postMessage(err.friendlyMessage(isHindi()))
            }
        }
    }

    fun acceptOpenJob(bookingId: String, partner: PartnerProfile) {
        runAction(
            successHi = "बुकिंग स्वीकार कर ली गई! अब 'मेरी जॉब्स' में देखें।",
            successEn = "Booking accepted! Check 'My Jobs' for customer details."
        ) {
            repository.acceptOpenJob(bookingId, partner)
        }
    }

    fun advancePartnerJobStatus(booking: Booking, nextStatus: BookingStatus) {
        runAction(
            successHi = "स्टेटस अपडेट: ${nextStatus.labelHi}",
            successEn = "Status updated: ${nextStatus.labelEn}"
        ) {
            repository.updatePartnerBookingStatus(booking, nextStatus)
        }
    }

    fun recordPaymentByPartner(booking: Booking, reference: String) {
        runAction(
            successHi = "भुगतान प्राप्त दर्ज किया गया।",
            successEn = "Payment marked as received."
        ) {
            repository.recordPaymentByPartner(booking, reference)
        }
    }

    // --- ADMIN ACTIONS ---

    fun seedDefaultCatalog() {
        if (!isVerifiedAdmin) return
        runAction(
            successHi = "डिफ़ॉल्ट सेवाएं, श्रेणियाँ और ऑफर क्लाउड में जुड़ गए।",
            successEn = "Default categories, services, and offers synced to Firestore."
        ) {
            repository.seedDefaultCatalogAdmin()
        }
    }

    fun updatePartnerApproval(partnerId: String, status: ApprovalStatus) {
        if (!isVerifiedAdmin) return
        runAction(
            successHi = "पार्टनर स्टेटस: ${status.labelHi}",
            successEn = "Partner status: ${status.labelEn}"
        ) {
            repository.updatePartnerApprovalAdmin(partnerId, status)
        }
    }

    fun updateUserAccountStatus(userId: String, status: AccountStatus) {
        if (!isVerifiedAdmin) return
        runAction(
            successHi = "खाता स्थिति अपडेट हुई।",
            successEn = "Account status updated."
        ) {
            repository.updateUserAccountStatusAdmin(userId, status)
        }
    }

    fun assignPartnerToBooking(bookingId: String, partner: PartnerProfile) {
        if (!isVerifiedAdmin) return
        runAction(
            successHi = "पार्टनर नियुक्त किया गया: ${partner.fullName}",
            successEn = "Assigned partner: ${partner.fullName}"
        ) {
            repository.assignPartnerAdmin(bookingId, partner)
        }
    }

    fun updateBookingStatusAdmin(booking: Booking, status: BookingStatus, reason: String = "") {
        if (!isVerifiedAdmin) return
        runAction(
            successHi = "बुकिंग स्थिति: ${status.labelHi}",
            successEn = "Booking status: ${status.labelEn}"
        ) {
            repository.updateBookingStatusAdmin(booking, status, reason)
        }
    }

    fun updateBookingPaymentAdmin(bookingId: String, status: PaymentStatus) {
        if (!isVerifiedAdmin) return
        runAction(
            successHi = "भुगतान स्थिति: ${status.labelHi}",
            successEn = "Payment status: ${status.labelEn}"
        ) {
            repository.updateBookingPaymentAdmin(bookingId, status)
        }
    }

    fun saveService(item: ServiceItem) {
        if (!isVerifiedAdmin) return
        runAction(
            successHi = "सेवा सुरक्षित की गई।",
            successEn = "Service saved."
        ) {
            repository.saveServiceAdmin(item)
        }
    }

    fun markNotificationRead(notifId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notifId)
        }
    }

    fun saveCategory(category: ServiceCategory) {
        if (!isVerifiedAdmin) return
        runAction(
            successHi = "श्रेणी सुरक्षित की गई।",
            successEn = "Category saved."
        ) {
            repository.saveCategoryAdmin(category)
        }
    }

    fun deleteCategory(categoryId: String) {
        if (!isVerifiedAdmin) return
        runAction(
            successHi = "श्रेणी हटाई गई।",
            successEn = "Category deleted."
        ) {
            repository.deleteCategoryAdmin(categoryId)
        }
    }

    fun markTransactionSettled(txId: String) {
        if (!isVerifiedAdmin) return
        runAction(
            successHi = "निपटान पूर्ण चिह्नित किया गया।",
            successEn = "Settlement marked as settled."
        ) {
            repository.markTransactionSettledAdmin(txId)
        }
    }

    fun deleteService(serviceId: String) {
        if (!isVerifiedAdmin) return
        runAction(
            successHi = "सेवा हटाई गई।",
            successEn = "Service deleted."
        ) {
            repository.deleteServiceAdmin(serviceId)
        }
    }

    fun saveOffer(offer: OfferBanner) {
        if (!isVerifiedAdmin) return
        runAction(
            successHi = "ऑफर सुरक्षित किया गया।",
            successEn = "Offer saved."
        ) {
            repository.saveOfferAdmin(offer)
        }
    }

    fun deleteOffer(offerId: String) {
        if (!isVerifiedAdmin) return
        runAction(
            successHi = "ऑफर हटाया गया।",
            successEn = "Offer deleted."
        ) {
            repository.deleteOfferAdmin(offerId)
        }
    }

    fun savePlatformSettings(
        customerFeePercent: Double,
        partnerCommissionPercent: Double,
        supportPhone: String,
        supportEmail: String
    ) {
        if (!isVerifiedAdmin) return
        runAction(
            successHi = "प्लेटफॉर्म सेटिंग्स सुरक्षित हो गईं।",
            successEn = "Platform settings updated."
        ) {
            repository.savePlatformSettingsAdmin(
                customerFeePercent,
                partnerCommissionPercent,
                supportPhone,
                supportEmail
            )
        }
    }

    private fun runAction(
        successHi: String,
        successEn: String,
        block: suspend () -> Result<Unit>
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = block()
            _isBusy.value = false
            result.onSuccess {
                postMessage(if (isHindi()) successHi else successEn)
            }.onFailure { err ->
                postMessage(err.friendlyMessage(isHindi()))
            }
        }
    }

    private fun <T> Flow<T>.toUiState(
        op: OperationType,
        path: String,
        initial: T
    ): StateFlow<UiState<T>> = this
        .map<T, UiState<T>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapAndLog(error, op, path)
            emit(UiState.Error(root.friendlyMessage(isHindi())))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    private fun unwrapAndLog(
        error: Throwable,
        op: OperationType,
        path: String
    ): Throwable {
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        val root = fsErr ?: error
        Log.w("MainVM", "Stream error on $path", root)
        handleFirestoreError(root, op, path)
        return root
    }
}
