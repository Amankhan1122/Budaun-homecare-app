package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.WorkHistory
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.TextButton
import coil.compose.AsyncImage
import com.example.data.ApprovalStatus
import com.example.data.Booking
import com.example.data.BookingStatus
import com.example.data.DefaultCatalog
import com.example.data.OpenJob
import com.example.data.PartnerProfile
import com.example.data.PaymentStatus
import com.example.data.ServiceCategory
import com.example.data.TransactionRecord
import com.example.data.UiState
import com.example.data.formatInr
import com.example.data.isValidIndianMobile
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg

@Composable
fun PartnerPortalScreen(
    isHindi: Boolean,
    isBusy: Boolean,
    categories: List<ServiceCategory>,
    partnerProfileState: UiState<PartnerProfile?>,
    openJobsState: UiState<List<OpenJob>>,
    partnerBookingsState: UiState<List<Booking>>,
    partnerTransactionsState: UiState<List<TransactionRecord>>,
    hasAcceptedPartnerTc: Boolean,
    onOpenPartnerTc: () -> Unit,
    onOpenPartnerTcReadOnly: () -> Unit,
    onSwitchToCustomer: () -> Unit,
    onToggleLanguage: () -> Unit,
    unreadNotifications: Int = 0,
    onOpenNotifications: (() -> Unit)? = null,
    onSaveRegistration: (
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
        onSuccess: () -> Unit
    ) -> Unit,
    onAcceptJob: (bookingId: String, partner: PartnerProfile) -> Unit,
    onAdvanceStatus: (booking: Booking, nextStatus: BookingStatus) -> Unit,
    onMarkPaymentCollected: (booking: Booking, reference: String) -> Unit
) {
    BackHandler(onBack = onSwitchToCustomer)
    var editingProfile by remember { mutableStateOf(false) }

    when (partnerProfileState) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is UiState.Error -> Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ErrorBanner(message = partnerProfileState.message)
            OutlinedButton(onClick = onSwitchToCustomer) {
                Text(if (isHindi) "ग्राहक ऐप पर लौटें" else "Back to Customer App")
            }
        }
        is UiState.Success -> {
            val partner = partnerProfileState.data
            if (partner == null || editingProfile) {
                PartnerRegistrationScreen(
                    existing = partner,
                    categories = categories,
                    isHindi = isHindi,
                    isBusy = isBusy,
                    hasAcceptedPartnerTc = hasAcceptedPartnerTc,
                    onOpenPartnerTc = onOpenPartnerTc,
                    onBack = {
                        if (partner != null) editingProfile = false else onSwitchToCustomer()
                    },
                    onSave = { name, mobile, address, photoUri, catId, exp, area, idType, idNum, idPhoto, payMethod, upiOrAcc, ifsc ->
                        onSaveRegistration(
                            partner, name, mobile, address, photoUri, catId, exp, area,
                            idType, idNum, idPhoto, payMethod, upiOrAcc, ifsc
                        ) { editingProfile = false }
                    }
                )
            } else {
                PartnerDashboardScreen(
                    partner = partner,
                    categories = categories,
                    openJobsState = openJobsState,
                    partnerBookingsState = partnerBookingsState,
                    partnerTransactionsState = partnerTransactionsState,
                    hasAcceptedPartnerTc = hasAcceptedPartnerTc,
                    onOpenPartnerTc = onOpenPartnerTc,
                    onOpenPartnerTcReadOnly = onOpenPartnerTcReadOnly,
                    isHindi = isHindi,
                    isBusy = isBusy,
                    onToggleLanguage = onToggleLanguage,
                    unreadNotifications = unreadNotifications,
                    onOpenNotifications = onOpenNotifications,
                    onEditProfile = { editingProfile = true },
                    onSwitchToCustomer = onSwitchToCustomer,
                    onAcceptJob = { bookingId ->
                        if (hasAcceptedPartnerTc) onAcceptJob(bookingId, partner)
                        else onOpenPartnerTc()
                    },
                    onAdvanceStatus = onAdvanceStatus,
                    onMarkPaymentCollected = onMarkPaymentCollected
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PartnerRegistrationScreen(
    existing: PartnerProfile?,
    categories: List<ServiceCategory>,
    isHindi: Boolean,
    isBusy: Boolean,
    hasAcceptedPartnerTc: Boolean,
    onOpenPartnerTc: () -> Unit,
    onBack: () -> Unit,
    onSave: (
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
    ) -> Unit
) {
    var fullName by remember { mutableStateOf(existing?.fullName.orEmpty()) }
    var mobile by remember { mutableStateOf(existing?.mobile.orEmpty()) }
    var address by remember { mutableStateOf(existing?.address.orEmpty()) }
    var profilePhotoUri by remember { mutableStateOf(existing?.profilePhotoUri.orEmpty()) }
    var categoryId by remember { mutableStateOf(existing?.categoryId?.ifBlank { categories.firstOrNull()?.id ?: "car_mechanic" } ?: categories.firstOrNull()?.id ?: "car_mechanic") }
    var experienceYears by remember { mutableStateOf(existing?.experienceYears?.toString() ?: "2") }
    var serviceArea by remember { mutableStateOf(existing?.serviceArea ?: "Civil Lines, Budaun") }
    var idDocType by remember { mutableStateOf(existing?.idDocType ?: DefaultCatalog.idDocTypes.first()) }
    var idDocNumber by remember { mutableStateOf(existing?.idDocNumber.orEmpty()) }
    var idDocPhotoUri by remember { mutableStateOf(existing?.idDocPhotoUri.orEmpty()) }
    var payoutMethod by remember { mutableStateOf(existing?.payoutMethod ?: "UPI") }
    var upiOrAccount by remember { mutableStateOf(existing?.upiOrAccount.orEmpty()) }
    var ifscCode by remember { mutableStateOf(existing?.ifscCode.orEmpty()) }
    var formError by remember { mutableStateOf<String?>(null) }

    // Zero-permission Android Photo Picker
    val profilePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) profilePhotoUri = uri.toString()
    }
    val docPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) idDocPhotoUri = uri.toString()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (existing == null) (if (isHindi) "पार्टनर पंजीकरण" else "Partner Registration")
                        else (if (isHindi) "पार्टनर प्रोफ़ाइल अपडेट" else "Edit Partner Profile")
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (existing == null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = StatusWarningBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isHindi)
                            "पंजीकरण के बाद एडमिन जांच करेंगे। मंजूरी मिलने पर आप बदायूँ की नई बुकिंग्स स्वीकार कर पाएंगे। रद्द या असफल कार्य पर कोई कटौती नहीं लगती।"
                        else
                            "Your profile will be reviewed by Admin before you can accept bookings. Cancelled or unsuccessful jobs incur no deduction.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusWarning,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (formError != null) ErrorBanner(message = formError!!)

            // Profile Photo Picker
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    if (profilePhotoUri.isNotBlank()) {
                        AsyncImage(
                            model = profilePhotoUri,
                            contentDescription = "Partner Photo",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
                    }
                }
                OutlinedButton(
                    onClick = {
                        profilePhotoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isHindi) "प्रोफ़ाइल फोटो चुनें" else "Pick Profile Photo")
                }
            }

            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it; formError = null },
                label = { Text(if (isHindi) "पूरा नाम *" else "Full Name *") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("partner_name_input")
            )
            OutlinedTextField(
                value = mobile,
                onValueChange = { if (it.length <= 10) mobile = it.filter(Char::isDigit); formError = null },
                label = { Text(if (isHindi) "मोबाइल नंबर (10 अंक) *" else "Mobile Number *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                isError = mobile.isNotEmpty() && !isValidIndianMobile(mobile),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("partner_mobile_input")
            )
            OutlinedTextField(
                value = address,
                onValueChange = { address = it; formError = null },
                label = { Text(if (isHindi) "पूरा पता *" else "Complete Address *") },
                minLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Text(if (isHindi) "सेवा श्रेणी चुनें *" else "Service Category *", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = categoryId == cat.id,
                        onClick = { categoryId = cat.id },
                        label = { Text(cat.displayName(isHindi), style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = experienceYears,
                    onValueChange = { experienceYears = it.filter(Char::isDigit).take(2) },
                    label = { Text(if (isHindi) "अनुभव (वर्ष)" else "Experience (yrs)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(0.45f)
                )
                OutlinedTextField(
                    value = serviceArea,
                    onValueChange = { serviceArea = it },
                    label = { Text(if (isHindi) "सेवा क्षेत्र *" else "Service Area *") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(0.55f)
                )
            }

            Text(if (isHindi) "पहचान दस्तावेज़ (KYC)" else "Identity Document (KYC)", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DefaultCatalog.idDocTypes.forEach { docType ->
                    FilterChip(
                        selected = idDocType == docType,
                        onClick = { idDocType = docType },
                        label = { Text(docType, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
            OutlinedTextField(
                value = idDocNumber,
                onValueChange = { idDocNumber = it },
                label = { Text(if (isHindi) "दस्तावेज़ नंबर *" else "ID Document Number *") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(
                onClick = {
                    docPhotoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    if (idDocPhotoUri.isBlank())
                        (if (isHindi) "पहचान पत्र फोटो चुनें (वैकल्पिक)" else "Attach ID Photo (Optional)")
                    else
                        (if (isHindi) "दस्तावेज़ फोटो जुड़ा हुआ ✓" else "ID Photo Attached ✓")
                )
            }

            Text(if (isHindi) "भुगतान विवरण (UPI / बैंक)" else "Payout Details (UPI / Bank)", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = payoutMethod == "UPI",
                    onClick = { payoutMethod = "UPI" },
                    label = { Text("UPI") }
                )
                FilterChip(
                    selected = payoutMethod == "BANK",
                    onClick = { payoutMethod = "BANK" },
                    label = { Text(if (isHindi) "बैंक खाता" else "Bank Account") }
                )
            }
            OutlinedTextField(
                value = upiOrAccount,
                onValueChange = { upiOrAccount = it },
                label = {
                    Text(
                        if (payoutMethod == "UPI") (if (isHindi) "UPI ID *" else "UPI ID *")
                        else (if (isHindi) "बैंक खाता संख्या *" else "Bank Account Number *")
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            if (payoutMethod == "BANK") {
                OutlinedTextField(
                    value = ifscCode,
                    onValueChange = { ifscCode = it.uppercase() },
                    label = { Text("IFSC Code") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (hasAcceptedPartnerTc) StatusSuccessBg else MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(
                    1.dp,
                    if (hasAcceptedPartnerTc) StatusSuccess.copy(alpha = 0.4f)
                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenPartnerTc)
                    .testTag("partner_tc_banner")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (hasAcceptedPartnerTc) Icons.Filled.CheckCircle else Icons.Filled.Lock,
                            contentDescription = null,
                            tint = if (hasAcceptedPartnerTc) StatusSuccess else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = when {
                                hasAcceptedPartnerTc && isHindi -> "पार्टनर नियम और शर्तें स्वीकृत"
                                hasAcceptedPartnerTc -> "Partner Terms & Conditions Accepted"
                                isHindi -> "सबमिट करने से पहले पार्टनर नियम और शर्तें पढ़ें व स्वीकार करें"
                                else -> "Review & accept Partner Terms & Conditions before submitting"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = if (hasAcceptedPartnerTc) StatusSuccess else MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    TextButton(onClick = onOpenPartnerTc) {
                        Text(
                            text = if (hasAcceptedPartnerTc) (if (isHindi) "देखें" else "View")
                            else (if (isHindi) "स्वीकार करें" else "Review"),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = {
                    when {
                        fullName.trim().length < 2 -> formError = if (isHindi) "पूरा नाम आवश्यक है।" else "Full name is required."
                        !isValidIndianMobile(mobile) -> formError = if (isHindi) "10 अंकों का मान्य मोबाइल नंबर दर्ज करें।" else "Enter a valid 10-digit Indian mobile."
                        address.trim().length < 5 -> formError = if (isHindi) "पूरा पता दर्ज करें।" else "Enter complete address."
                        idDocNumber.trim().length < 4 -> formError = if (isHindi) "मान्य दस्तावेज़ नंबर लिखें।" else "Enter a valid ID number."
                        upiOrAccount.trim().length < 3 -> formError = if (isHindi) "UPI या बैंक खाता विवरण लिखें।" else "Enter valid UPI ID or account number."
                        !hasAcceptedPartnerTc -> onOpenPartnerTc()
                        else -> onSave(
                            fullName, mobile, address, profilePhotoUri, categoryId,
                            experienceYears.toIntOrNull() ?: 0, serviceArea,
                            idDocType, idDocNumber, idDocPhotoUri, payoutMethod, upiOrAccount, ifscCode
                        )
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("submit_partner_registration")
            ) {
                if (isBusy) CircularProgressIndicator(Modifier.size(22.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    when {
                        !hasAcceptedPartnerTc && isHindi -> "नियम स्वीकार करें और सबमिट करें"
                        !hasAcceptedPartnerTc -> "Accept Terms & Submit"
                        existing == null -> (if (isHindi) "पंजीकरण सबमिट करें" else "Submit Registration")
                        else -> (if (isHindi) "बदलाव सुरक्षित करें" else "Save Changes")
                    }
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartnerDashboardScreen(
    partner: PartnerProfile,
    categories: List<ServiceCategory>,
    openJobsState: UiState<List<OpenJob>>,
    partnerBookingsState: UiState<List<Booking>>,
    partnerTransactionsState: UiState<List<TransactionRecord>>,
    hasAcceptedPartnerTc: Boolean,
    onOpenPartnerTc: () -> Unit,
    onOpenPartnerTcReadOnly: () -> Unit,
    isHindi: Boolean,
    isBusy: Boolean,
    onToggleLanguage: () -> Unit,
    unreadNotifications: Int = 0,
    onOpenNotifications: (() -> Unit)? = null,
    onEditProfile: () -> Unit,
    onSwitchToCustomer: () -> Unit,
    onAcceptJob: (String) -> Unit,
    onAdvanceStatus: (Booking, BookingStatus) -> Unit,
    onMarkPaymentCollected: (Booking, String) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    val skippedIds = remember { mutableStateOf(setOf<String>()) }

    val allPartnerBookings = (partnerBookingsState as? UiState.Success)?.data ?: emptyList()
    val completedJobs = remember(allPartnerBookings) {
        allPartnerBookings.filter { it.statusEnum == BookingStatus.COMPLETED }
    }
    val activeJobs = remember(allPartnerBookings) {
        allPartnerBookings.filter {
            it.statusEnum !in listOf(BookingStatus.COMPLETED, BookingStatus.CANCELLED)
        }
    }
    val totalEarnings = remember(completedJobs) { completedJobs.sumOf { it.effectivePartnerNetEarning } }
    val totalDeductions = remember(completedJobs) { completedJobs.sumOf { it.effectivePartnerCommission } }
    val pendingPayments = remember(allPartnerBookings) {
        allPartnerBookings
            .filter { it.statusEnum != BookingStatus.CANCELLED && it.paymentStatusEnum == PaymentStatus.PENDING }
            .sumOf { it.effectivePartnerNetEarning }
    }
    val categoryName = categories.firstOrNull { it.id == partner.categoryId }?.displayName(isHindi) ?: partner.categoryId

    val tabs = if (isHindi) listOf("नए अनुरोध", "मेरी जॉब्स", "कमाई", "प्रोफ़ाइल")
    else listOf("Requests", "My Jobs", "Earnings", "Profile")

    Column(modifier = Modifier.fillMaxSize()) {
        BudaunBrandBar(
            isHindi = isHindi,
            subtitle = if (isHindi) "पार्टनर डैशबोर्ड" else "Partner Dashboard",
            onToggleLanguage = onToggleLanguage,
            unreadNotifications = unreadNotifications,
            onOpenNotifications = onOpenNotifications
        )

        // Approval Status Banner
        if (partner.approvalEnum != ApprovalStatus.APPROVED) {
            Surface(
                color = if (partner.approvalEnum == ApprovalStatus.PENDING) StatusWarningBg else MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.HourglassTop,
                        contentDescription = null,
                        tint = if (partner.approvalEnum == ApprovalStatus.PENDING) StatusWarning else StatusError
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (isHindi)
                            "स्थिति: ${partner.approvalEnum.labelHi} — एडमिन मंजूरी के बाद आप बुकिंग स्वीकार कर पाएंगे।"
                        else
                            "Status: ${partner.approvalEnum.labelEn} — Admin must approve before you can accept jobs.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (partner.approvalEnum == ApprovalStatus.PENDING) StatusWarning else StatusError
                    )
                }
            }
        }

        // KPI Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatKpiCard(
                label = if (isHindi) "शुद्ध कमाई" else "Net Earnings",
                value = formatInr(totalEarnings),
                icon = Icons.Filled.AccountBalanceWallet,
                tint = StatusSuccess,
                modifier = Modifier.weight(1f)
            )
            StatKpiCard(
                label = if (isHindi) "पूर्ण कार्य" else "Completed",
                value = "${completedJobs.size}",
                icon = Icons.Filled.CheckCircle,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            StatKpiCard(
                label = if (isHindi) "बकाया भुगतान" else "Pending Pay",
                value = formatInr(pendingPayments),
                icon = Icons.Filled.Payments,
                tint = StatusWarning,
                modifier = Modifier.weight(1f)
            )
        }

        SecondaryTabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(label, maxLines = 1, style = MaterialTheme.typography.labelMedium) }
                )
            }
        }

        when (selectedTab) {
            0 -> { // New Booking Requests
                when (openJobsState) {
                    is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorBanner(openJobsState.message) }
                    is UiState.Success -> {
                        val visible = openJobsState.data.filterNot { it.id in skippedIds.value }
                        if (visible.isEmpty()) {
                            EmptyStateView(
                                title = if (isHindi) "कोई नया अनुरोध नहीं" else "No new booking requests",
                                subtitle = if (isHindi) "बदायूँ में नई बुकिंग आने पर यहां तुरंत दिखेगी।"
                                else "New requests across Budaun will appear here in real time."
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(visible, key = { it.id }) { job ->
                                    OpenJobCard(
                                        job = job,
                                        isHindi = isHindi,
                                        canAccept = partner.approvalEnum == ApprovalStatus.APPROVED && !isBusy,
                                        onAccept = { onAcceptJob(job.id) },
                                        onReject = { skippedIds.value = skippedIds.value + job.id }
                                    )
                                }
                            }
                        }
                    }
                }
            }
            1 -> { // Active Jobs
                if (activeJobs.isEmpty()) {
                    EmptyStateView(
                        title = if (isHindi) "कोई सक्रिय जॉब नहीं" else "No active jobs",
                        subtitle = if (isHindi) "नए अनुरोध स्वीकार करें और काम शुरू करें।"
                        else "Accept a new booking request to see full customer details."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(activeJobs, key = { it.id }) { booking ->
                            PartnerActiveJobCard(
                                booking = booking,
                                isHindi = isHindi,
                                isBusy = isBusy,
                                onCallCustomer = {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${booking.customerMobile}")))
                                },
                                onAdvanceStatus = { next -> onAdvanceStatus(booking, next) },
                                onCollectPayment = { onMarkPaymentCollected(booking, "COLLECTED-${booking.paymentMethod}") }
                            )
                        }
                    }
                }
            }
            2 -> { // Earnings Statement & Transaction Ledger
                val txList = (partnerTransactionsState as? UiState.Success)?.data ?: emptyList()
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (isHindi) "कमाई विवरण (रद्द कार्यों पर कोई कटौती नहीं)"
                                    else "Earnings Statement (No deduction on cancelled jobs)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(if (isHindi) "पूर्ण कार्य:" else "Completed Jobs:", style = MaterialTheme.typography.bodySmall)
                                    Text("${completedJobs.size}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(if (isHindi) "कुल लागू कटौती:" else "Total Applicable Deductions:", style = MaterialTheme.typography.bodySmall)
                                    Text(formatInr(totalDeductions), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(if (isHindi) "कुल शुद्ध कमाई:" else "Total Net Earnings:", style = MaterialTheme.typography.bodySmall)
                                    Text(formatInr(totalEarnings), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = StatusSuccess)
                                }
                            }
                        }
                    }
                    if (allPartnerBookings.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = if (isHindi) "इतिहास खाली है" else "No earnings history yet",
                                subtitle = if (isHindi) "पूर्ण कार्य और कटौती विवरण यहां दिखेंगे।"
                                else "Your completed jobs, deductions, and settlements will appear here."
                            )
                        }
                    } else {
                        item {
                            Text(
                                text = if (isHindi) "कार्यवार विवरण" else "Job-by-Job Statement",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        items(allPartnerBookings, key = { "stmt_${it.id}" }) { booking ->
                            val isCancelled = booking.statusEnum == BookingStatus.CANCELLED
                            val isDone = booking.statusEnum == BookingStatus.COMPLETED
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = booking.serviceTitle(isHindi),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        BookingStatusBadge(status = booking.statusEnum, isHindi = isHindi)
                                    }
                                    HorizontalDivider()
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(if (isHindi) "सेवा मूल्य" else "Service Value", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(formatInr(booking.grossAfterDiscount), style = MaterialTheme.typography.bodySmall)
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(if (isHindi) "लागू कटौती" else "Applicable Deductions", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = if (isDone) "- ${formatInr(booking.effectivePartnerCommission)}" else "₹0",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isDone) MaterialTheme.colorScheme.onSurface else StatusSuccess
                                        )
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(if (isHindi) "शुद्ध कमाई" else "Net Earning", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = if (isCancelled) "₹0" else formatInr(booking.effectivePartnerNetEarning),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isCancelled) MaterialTheme.colorScheme.onSurfaceVariant else StatusSuccess
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (txList.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (isHindi) "लेन-देन रिकॉर्ड" else "Transaction Ledger",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        items(txList, key = { "ptx_${it.id}" }) { tx ->
                            TransactionRecordCard(
                                tx = tx,
                                isHindi = isHindi,
                                viewAsPartner = true
                            )
                        }
                    }
                }
            }
            3 -> { // Profile
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(partner.fullName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                ApprovalStatusBadge(status = partner.approvalEnum, isHindi = isHindi)
                            }
                            Text("$categoryName • ${partner.experienceYears} ${if (isHindi) "वर्ष अनुभव" else "yrs exp"}", style = MaterialTheme.typography.bodyMedium)
                            Text("${partner.mobile} • ${partner.serviceArea}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("KYC: ${partner.idDocType} (${partner.idDocNumber})", style = MaterialTheme.typography.bodySmall)
                            Text("${partner.payoutMethod}: ${partner.upiOrAccount}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Button(onClick = onEditProfile, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(if (isHindi) "प्रोफ़ाइल संपादित करें" else "Edit Partner Profile")
                    }
                    OutlinedButton(
                        onClick = if (hasAcceptedPartnerTc) onOpenPartnerTcReadOnly else onOpenPartnerTc,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("partner_profile_tc_button")
                    ) {
                        Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isHindi) "पार्टनर नियम और शर्तें" else "Partner Terms & Conditions")
                    }
                    OutlinedButton(onClick = onSwitchToCustomer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(if (isHindi) "ग्राहक ऐप पर वापस जाएं" else "Switch to Customer App")
                    }
                }
            }
        }
    }
}

@Composable
private fun OpenJobCard(
    job: OpenJob,
    isHindi: Boolean,
    canAccept: Boolean,
    onAccept: () -> Unit,
    onReject: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(job.serviceTitle(isHindi), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                StatusBadge(
                    text = formatInr(job.estimatedPayout),
                    bgColor = StatusSuccessBg,
                    fgColor = StatusSuccess
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(4.dp))
                Text("${job.area}, Budaun", style = MaterialTheme.typography.bodySmall)
            }
            Text("${job.bookingDate} • ${job.preferredTime} • ${job.paymentMethod}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (job.problemSummary.isNotBlank()) {
                Text(job.problemSummary, style = MaterialTheme.typography.bodySmall)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onReject, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                    Text(if (isHindi) "छोड़ें" else "Skip")
                }
                Button(
                    onClick = onAccept,
                    enabled = canAccept,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("accept_job_${job.id}")
                ) {
                    Text(if (isHindi) "स्वीकार करें" else "Accept")
                }
            }
        }
    }
}

@Composable
private fun PartnerActiveJobCard(
    booking: Booking,
    isHindi: Boolean,
    isBusy: Boolean,
    onCallCustomer: () -> Unit,
    onAdvanceStatus: (BookingStatus) -> Unit,
    onCollectPayment: () -> Unit
) {
    val nextStep = when (booking.statusEnum) {
        BookingStatus.ACCEPTED, BookingStatus.PARTNER_ASSIGNED -> BookingStatus.ON_THE_WAY
        BookingStatus.ON_THE_WAY -> BookingStatus.WORK_STARTED
        BookingStatus.WORK_STARTED -> BookingStatus.COMPLETED
        else -> null
    }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(booking.serviceTitle(isHindi), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                BookingStatusBadge(status = booking.statusEnum, isHindi = isHindi)
            }
            Text("${booking.customerName} • ${booking.customerMobile}", style = MaterialTheme.typography.titleSmall)
            Text("${booking.address} (${booking.area})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (booking.problemDescription.isNotBlank()) {
                Text(booking.problemDescription, style = MaterialTheme.typography.bodySmall)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isHindi) "बिल: ${formatInr(booking.finalPrice)} | शुद्ध कमाई: ${formatInr(booking.effectivePartnerNetEarning)}"
                    else "Bill: ${formatInr(booking.finalPrice)} | Net: ${formatInr(booking.effectivePartnerNetEarning)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(onClick = onCallCustomer) {
                    Icon(Icons.Filled.Call, contentDescription = "Call customer", tint = MaterialTheme.colorScheme.primary)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (nextStep != null) {
                    Button(
                        onClick = { onAdvanceStatus(nextStep) },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(nextStep.label(isHindi), maxLines = 1)
                    }
                }
                if (booking.paymentStatusEnum == PaymentStatus.PENDING) {
                    OutlinedButton(
                        onClick = onCollectPayment,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (isHindi) "भुगतान मिला" else "Mark Paid", maxLines = 1)
                    }
                }
            }
        }
    }
}
