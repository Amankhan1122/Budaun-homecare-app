package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookOnline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.BookOnline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppMode
import com.example.data.Booking
import com.example.data.DefaultCatalog
import com.example.data.HomeCareRepository
import com.example.data.LanguagePrefs
import com.example.data.ServiceItem
import com.example.data.UiState
import com.example.data.UserRole
import com.example.data.authStateFlow
import com.example.data.performSignOut
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BookingDetailScreen
import com.example.ui.screens.BookingFormScreen
import com.example.ui.screens.CustomerHomeScreen
import com.example.ui.screens.CustomerPaymentHistoryScreen
import com.example.ui.screens.CustomerProfileScreen
import com.example.ui.screens.HelpSupportScreen
import com.example.ui.screens.MyBookingsScreen
import com.example.ui.screens.NotificationsDialog
import com.example.ui.screens.PartnerPortalScreen
import com.example.ui.screens.TermsAndConditionsDialog
import com.example.ui.theme.BudaunHomeCareTheme
import com.example.ui.theme.StatusSuccess
import com.example.ui.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BudaunHomeCareRoot()
        }
    }
}

@Composable
private fun BudaunHomeCareRoot() {
    val context = LocalContext.current
    val languagePrefs = remember(context) { LanguagePrefs(context.applicationContext) }
    val preAuthLang by languagePrefs.languageFlow.collectAsStateWithLifecycle(initialValue = "hi")
    val scope = rememberCoroutineScope()
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val isHindi = preAuthLang != "en"

    BudaunHomeCareTheme(isHindi = isHindi) {
        val user = currentUser
        if (user == null) {
            AuthScreen(
                isHindi = isHindi,
                onToggleLanguage = {
                    val next = if (isHindi) "en" else "hi"
                    scope.launch { languagePrefs.setLanguage(next) }
                },
                onAuthSuccess = { /* AuthStateListener updates currentUser reactively */ }
            )
        } else {
            key(user.uid) {
                AuthenticatedAppContent(user = user)
            }
        }
    }
}

@Composable
private fun AuthenticatedAppContent(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val isVerifiedAdmin = remember(user.email, user.isEmailVerified) {
        user.email.equals(DefaultCatalog.ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    val vm: MainViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MainViewModel(
                    repository = HomeCareRepository(db),
                    languagePrefs = LanguagePrefs(app),
                    currentUserId = user.uid,
                    currentUserEmail = user.email.orEmpty(),
                    currentUserName = user.displayName.orEmpty(),
                    currentUserPhoto = user.photoUrl?.toString().orEmpty(),
                    isVerifiedAdmin = isVerifiedAdmin
                )
            }
        }
    )

    val language by vm.language.collectAsStateWithLifecycle()
    val isHindi = language != "en"
    val appMode by vm.appMode.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()
    val snackbarMsg by vm.snackbarMessage.collectAsStateWithLifecycle()
    val lastCreatedBookingId by vm.lastCreatedBookingId.collectAsStateWithLifecycle()

    val userProfileState by vm.userProfile.collectAsStateWithLifecycle()
    val userProfile = (userProfileState as? UiState.Success)?.data
    val partnerProfileState by vm.partnerProfile.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val services by vm.services.collectAsStateWithLifecycle()
    val offers by vm.offers.collectAsStateWithLifecycle()
    val settings by vm.platformSettings.collectAsStateWithLifecycle()
    val customerBookingsState by vm.customerBookings.collectAsStateWithLifecycle()
    val openJobsState by vm.openJobs.collectAsStateWithLifecycle()
    val partnerBookingsState by vm.partnerBookings.collectAsStateWithLifecycle()
    val hasAcceptedCustomerTc by vm.hasAcceptedCustomerTc.collectAsStateWithLifecycle()
    val hasAcceptedPartnerTc by vm.hasAcceptedPartnerTc.collectAsStateWithLifecycle()
    val customerTransactionsState by vm.customerTransactions.collectAsStateWithLifecycle()
    val partnerTransactionsState by vm.partnerTransactions.collectAsStateWithLifecycle()
    val notifications by vm.notifications.collectAsStateWithLifecycle()
    val unreadNotificationsCount by vm.unreadNotificationsCount.collectAsStateWithLifecycle()
    val adminUsersState by vm.adminUsers.collectAsStateWithLifecycle()
    val adminPartnersState by vm.adminPartners.collectAsStateWithLifecycle()
    val adminBookingsState by vm.adminBookings.collectAsStateWithLifecycle()
    val adminTransactionsState by vm.adminTransactions.collectAsStateWithLifecycle()
    val adminTcAcceptancesState by vm.adminTcAcceptances.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMsg) {
        if (!snackbarMsg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(snackbarMsg!!)
            vm.clearSnackbar()
        }
    }

    var customerTab by remember { mutableIntStateOf(0) }
    var bookingService by remember { mutableStateOf<ServiceItem?>(null) }
    var viewingBookingId by remember { mutableStateOf<String?>(null) }
    var showSupport by remember { mutableStateOf(false) }
    var showPaymentHistory by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    var activeTcDialogRole by remember { mutableStateOf<UserRole?>(null) }
    var activeTcRequireConsent by remember { mutableStateOf(false) }

    val customerBookingsList = (customerBookingsState as? UiState.Success)?.data ?: emptyList()
    val viewingBooking: Booking? = remember(viewingBookingId, customerBookingsList) {
        viewingBookingId?.let { id -> customerBookingsList.firstOrNull { it.id == id } }
    }

    BudaunHomeCareTheme(isHindi = isHindi) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when {
                    appMode == AppMode.ADMIN && isVerifiedAdmin -> {
                        AdminDashboardScreen(
                            isVerifiedAdmin = isVerifiedAdmin,
                            isHindi = isHindi,
                            isBusy = isBusy,
                            categories = categories,
                            services = services,
                            offers = offers,
                            settings = settings,
                            usersState = adminUsersState,
                            partnersState = adminPartnersState,
                            bookingsState = adminBookingsState,
                            transactionsState = adminTransactionsState,
                            tcAcceptancesState = adminTcAcceptancesState,
                            onToggleLanguage = vm::toggleLanguage,
                            onExitAdmin = { vm.switchMode(AppMode.CUSTOMER) },
                            onSeedCatalog = vm::seedDefaultCatalog,
                            onUpdatePartnerApproval = vm::updatePartnerApproval,
                            onUpdateUserStatus = vm::updateUserAccountStatus,
                            onAssignPartner = vm::assignPartnerToBooking,
                            onUpdateBookingStatus = { booking, status -> vm.updateBookingStatusAdmin(booking, status) },
                            onUpdateBookingPayment = vm::updateBookingPaymentAdmin,
                            onSaveCategory = vm::saveCategory,
                            onDeleteCategory = vm::deleteCategory,
                            onSaveService = vm::saveService,
                            onDeleteService = vm::deleteService,
                            onSaveOffer = vm::saveOffer,
                            onDeleteOffer = vm::deleteOffer,
                            onMarkTransactionSettled = vm::markTransactionSettled,
                            onSaveSettings = vm::savePlatformSettings
                        )
                    }
                    appMode == AppMode.PARTNER -> {
                        PartnerPortalScreen(
                            isHindi = isHindi,
                            isBusy = isBusy,
                            categories = categories,
                            partnerProfileState = partnerProfileState,
                            openJobsState = openJobsState,
                            partnerBookingsState = partnerBookingsState,
                            partnerTransactionsState = partnerTransactionsState,
                            hasAcceptedPartnerTc = hasAcceptedPartnerTc,
                            onOpenPartnerTc = {
                                activeTcDialogRole = UserRole.PARTNER
                                activeTcRequireConsent = !hasAcceptedPartnerTc
                            },
                            onOpenPartnerTcReadOnly = {
                                activeTcDialogRole = UserRole.PARTNER
                                activeTcRequireConsent = false
                            },
                            onSwitchToCustomer = { vm.switchMode(AppMode.CUSTOMER) },
                            onToggleLanguage = vm::toggleLanguage,
                            unreadNotifications = unreadNotificationsCount,
                            onOpenNotifications = { showNotificationsDialog = true },
                            onSaveRegistration = { existing, name, mobile, address, photo, catId, exp, area, idType, idNum, idPhoto, payMethod, upi, ifsc, onSuccess ->
                                vm.savePartnerRegistration(
                                    existing, name, mobile, address, photo, catId, exp, area,
                                    idType, idNum, idPhoto, payMethod, upi, ifsc, onSuccess
                                )
                            },
                            onAcceptJob = vm::acceptOpenJob,
                            onAdvanceStatus = vm::advancePartnerJobStatus,
                            onMarkPaymentCollected = vm::recordPaymentByPartner
                        )
                    }
                    bookingService != null -> {
                        BookingFormScreen(
                            service = bookingService!!,
                            userProfile = userProfile,
                            settings = settings,
                            isHindi = isHindi,
                            isBusy = isBusy,
                            hasAcceptedCustomerTc = hasAcceptedCustomerTc,
                            onOpenCustomerTc = {
                                activeTcDialogRole = UserRole.CUSTOMER
                                activeTcRequireConsent = !hasAcceptedCustomerTc
                            },
                            onBack = { bookingService = null },
                            onSubmitBooking = { name, mobile, address, area, date, time, problem, problemPhotoUri, payMethod ->
                                vm.createBooking(
                                    service = bookingService!!,
                                    customerName = name,
                                    customerMobile = mobile,
                                    address = address,
                                    area = area,
                                    bookingDate = date,
                                    preferredTime = time,
                                    problemDescription = problem,
                                    problemPhotoUri = problemPhotoUri,
                                    paymentMethod = payMethod
                                ) { createdId ->
                                    bookingService = null
                                    customerTab = 1
                                    viewingBookingId = createdId
                                }
                            }
                        )
                    }
                    viewingBooking != null -> {
                        BookingDetailScreen(
                            booking = viewingBooking,
                            isHindi = isHindi,
                            isBusy = isBusy,
                            onBack = { viewingBookingId = null },
                            onCancelBooking = { reason -> vm.cancelBooking(viewingBooking, reason) },
                            onConfirmPayment = { method, ref -> vm.confirmCustomerPayment(viewingBooking, method, ref) }
                        )
                    }
                    showPaymentHistory -> {
                        CustomerPaymentHistoryScreen(
                            transactionsState = customerTransactionsState,
                            isHindi = isHindi,
                            onBack = { showPaymentHistory = false }
                        )
                    }
                    showSupport -> {
                        HelpSupportScreen(
                            settings = settings,
                            isHindi = isHindi,
                            onBack = { showSupport = false }
                        )
                    }
                    else -> {
                        // Adaptive Customer App Shell (NavigationRail on >= 600dp, NavigationBar on phones)
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val useRail = maxWidth >= 600.dp
                            val navItems = listOf(
                                Triple(if (isHindi) "होम" else "Home", Icons.Filled.Home, Icons.Outlined.Home),
                                Triple(if (isHindi) "बुकिंग्स" else "Bookings", Icons.Filled.BookOnline, Icons.Outlined.BookOnline),
                                Triple(if (isHindi) "प्रोफ़ाइल" else "Profile", Icons.Filled.Person, Icons.Outlined.Person)
                            )

                            val bodyContent: @Composable (Modifier) -> Unit = { mod ->
                                Box(
                                    modifier = mod.fillMaxSize(),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    Box(modifier = Modifier.widthIn(max = 760.dp).fillMaxSize()) {
                                        when (customerTab) {
                                            0 -> CustomerHomeScreen(
                                                isHindi = isHindi,
                                                categories = categories,
                                                services = services,
                                                offers = offers,
                                                settings = settings,
                                                onToggleLanguage = vm::toggleLanguage,
                                                unreadNotifications = unreadNotificationsCount,
                                                onOpenNotifications = { showNotificationsDialog = true },
                                                onSelectService = { bookingService = it },
                                                onOpenSupport = { showSupport = true }
                                            )
                                            1 -> MyBookingsScreen(
                                                state = customerBookingsState,
                                                isHindi = isHindi,
                                                onSelectBooking = { viewingBookingId = it.id },
                                                onExploreHome = { customerTab = 0 }
                                            )
                                            2 -> CustomerProfileScreen(
                                                userProfile = userProfile,
                                                userEmail = user.email.orEmpty(),
                                                isHindi = isHindi,
                                                isVerifiedAdmin = isVerifiedAdmin,
                                                isBusy = isBusy,
                                                onSaveProfile = vm::updateProfile,
                                                onToggleLanguage = vm::toggleLanguage,
                                                onSwitchMode = vm::switchMode,
                                                onOpenPaymentHistory = { showPaymentHistory = true },
                                                onOpenCustomerTc = {
                                                    activeTcDialogRole = UserRole.CUSTOMER
                                                    activeTcRequireConsent = !hasAcceptedCustomerTc
                                                },
                                                onOpenSupport = { showSupport = true },
                                                onSignOut = {
                                                    performSignOut(credentialManager, scope)
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            if (useRail) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    NavigationRail {
                                        navItems.forEachIndexed { idx, (label, filled, outlined) ->
                                            NavigationRailItem(
                                                selected = customerTab == idx,
                                                onClick = { customerTab = idx },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (customerTab == idx) filled else outlined,
                                                        contentDescription = label
                                                    )
                                                },
                                                label = { Text(label) }
                                            )
                                        }
                                    }
                                    bodyContent(Modifier.weight(1f))
                                }
                            } else {
                                Scaffold(
                                    bottomBar = {
                                        NavigationBar(
                                            containerColor = MaterialTheme.colorScheme.surface
                                        ) {
                                            navItems.forEachIndexed { idx, (label, filled, outlined) ->
                                                NavigationBarItem(
                                                    selected = customerTab == idx,
                                                    onClick = { customerTab = idx },
                                                    icon = {
                                                        Icon(
                                                            imageVector = if (customerTab == idx) filled else outlined,
                                                            contentDescription = label
                                                        )
                                                    },
                                                    label = { Text(label) }
                                                )
                                            }
                                        }
                                    }
                                ) { innerNavPadding ->
                                    bodyContent(Modifier.padding(innerNavPadding))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Booking Confirmation Dialog
        if (lastCreatedBookingId != null) {
            AlertDialog(
                onDismissRequest = { vm.clearLastCreatedBooking() },
                icon = {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = StatusSuccess
                    )
                },
                title = {
                    Text(if (isHindi) "बुकिंग कन्फर्म हो गई!" else "Booking Confirmed!")
                },
                text = {
                    Text(
                        if (isHindi)
                            "आपकी बुकिंग संख्या #${lastCreatedBookingId!!.take(8).uppercase()} सुरक्षित दर्ज हो गई है। सत्यापित पार्टनर जल्द ही इसे स्वीकार करेंगे।"
                        else
                            "Your booking #${lastCreatedBookingId!!.take(8).uppercase()} is saved to the cloud. A verified Budaun partner will accept it shortly."
                    )
                },
                confirmButton = {
                    Button(onClick = { vm.clearLastCreatedBooking() }) {
                        Text(if (isHindi) "ट्रैक करें" else "Track Booking")
                    }
                }
            )
        }
        // Terms & Conditions Disclosure / Consent Dialog
        val tcRole = activeTcDialogRole
        if (tcRole != null) {
            TermsAndConditionsDialog(
                role = tcRole,
                settings = settings,
                isHindi = isHindi,
                requireConsent = activeTcRequireConsent,
                isBusy = isBusy,
                onAccept = {
                    vm.acceptTerms(tcRole) {
                        activeTcDialogRole = null
                    }
                },
                onDismiss = { activeTcDialogRole = null }
            )
        }
        if (showNotificationsDialog) {
            NotificationsDialog(
                notifications = notifications,
                isHindi = isHindi,
                onMarkRead = vm::markNotificationRead,
                onDismiss = { showNotificationsDialog = false }
            )
        }
    }
}
