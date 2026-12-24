package com.example.ui.screens

import android.app.DatePickerDialog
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import coil.compose.AsyncImage
import com.example.data.Booking
import com.example.data.BookingStatus
import com.example.data.DefaultCatalog
import com.example.data.PaymentMethod
import com.example.data.PaymentStatus
import com.example.data.PlatformSettings
import com.example.data.ServiceItem
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.calculatePricing
import com.example.data.formatInr
import com.example.data.isValidIndianMobile
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BookingFormScreen(
    service: ServiceItem,
    userProfile: UserProfile?,
    settings: PlatformSettings,
    isHindi: Boolean,
    isBusy: Boolean,
    hasAcceptedCustomerTc: Boolean,
    onOpenCustomerTc: () -> Unit,
    onBack: () -> Unit,
    onSubmitBooking: (
        customerName: String,
        customerMobile: String,
        address: String,
        area: String,
        bookingDate: String,
        preferredTime: String,
        problemDescription: String,
        problemPhotoUri: String,
        paymentMethod: PaymentMethod
    ) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val sdf = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val today = remember { Calendar.getInstance() }

    var name by remember { mutableStateOf(userProfile?.name.orEmpty()) }
    var mobile by remember { mutableStateOf(userProfile?.mobile.orEmpty()) }
    var address by remember { mutableStateOf(userProfile?.address.orEmpty()) }
    var selectedArea by remember { mutableStateOf(DefaultCatalog.budaunAreas.first()) }
    var bookingDate by remember { mutableStateOf(sdf.format(today.time)) }
    var selectedTime by remember { mutableStateOf(DefaultCatalog.timeSlots[1]) }
    var problem by remember { mutableStateOf("") }
    var problemPhotoUri by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var formError by remember { mutableStateOf<String?>(null) }

    val problemPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) problemPhotoUri = uri.toString()
    }

    val pricing = remember(service, settings) {
        calculatePricing(
            basePrice = service.basePrice,
            discountPercent = service.discountPercent,
            customerFeePercent = settings.customerFeePercent,
            partnerCommissionPercent = settings.partnerCommissionPercent
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isHindi) "सेवा बुक करें" else "Book Service") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("booking_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isHindi) "पीछे" else "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Selected Service Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = service.displayTitle(isHindi),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = service.displayDescription(isHindi),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(service.durationLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            if (formError != null) {
                ErrorBanner(message = formError!!)
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; formError = null },
                label = { Text(if (isHindi) "पूरा नाम *" else "Full Name *") },
                leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("booking_name_input")
            )

            OutlinedTextField(
                value = mobile,
                onValueChange = { if (it.length <= 10) mobile = it.filter(Char::isDigit); formError = null },
                label = { Text(if (isHindi) "मोबाइल नंबर (10 अंक) *" else "Mobile Number (10 digits) *") },
                leadingIcon = { Icon(Icons.Filled.Call, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                isError = mobile.isNotEmpty() && !isValidIndianMobile(mobile),
                supportingText = {
                    if (mobile.isNotEmpty() && !isValidIndianMobile(mobile)) {
                        Text(if (isHindi) "मान्य भारतीय मोबाइल नंबर दर्ज करें (6-9 से शुरू)" else "Must be 10 digits starting with 6-9")
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("booking_mobile_input")
            )

            OutlinedTextField(
                value = address,
                onValueChange = { address = it; formError = null },
                label = { Text(if (isHindi) "पूरा पता (बदायूँ) *" else "Complete Address (Budaun) *") },
                leadingIcon = { Icon(Icons.Filled.LocationOn, contentDescription = null) },
                minLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("booking_address_input")
            )

            // Area selection
            Text(
                text = if (isHindi) "अपना क्षेत्र चुनें *" else "Select Area in Budaun *",
                style = MaterialTheme.typography.titleSmall
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                DefaultCatalog.budaunAreas.take(10).forEach { area ->
                    FilterChip(
                        selected = selectedArea == area,
                        onClick = { selectedArea = area },
                        label = { Text(area, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            // Date Picker Row
            OutlinedButton(
                onClick = {
                    val cal = Calendar.getInstance()
                    DatePickerDialog(
                        context,
                        { _, year, month, dayOfMonth ->
                            val picked = Calendar.getInstance().apply { set(year, month, dayOfMonth) }
                            bookingDate = sdf.format(picked.time)
                        },
                        cal.get(Calendar.YEAR),
                        cal.get(Calendar.MONTH),
                        cal.get(Calendar.DAY_OF_MONTH)
                    ).apply {
                        datePicker.minDate = System.currentTimeMillis() - 1000L
                    }.show()
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("booking_date_picker")
            ) {
                Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isHindi) "बुकिंग तिथि: $bookingDate" else "Booking Date: $bookingDate",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            // Preferred Time Slots
            Text(
                text = if (isHindi) "पसंदीदा समय चुनें *" else "Preferred Time Slot *",
                style = MaterialTheme.typography.titleSmall
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                DefaultCatalog.timeSlots.forEach { slot ->
                    FilterChip(
                        selected = selectedTime == slot,
                        onClick = { selectedTime = slot },
                        label = { Text(slot, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            OutlinedTextField(
                value = problem,
                onValueChange = { problem = it },
                label = { Text(if (isHindi) "समस्या का विवरण लिखें" else "Describe the Problem") },
                minLines = 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("booking_problem_input")
            )

            // Optional problem photo via zero-permission Android Photo Picker
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        problemPhotoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("booking_photo_picker")
                ) {
                    Icon(Icons.Filled.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (problemPhotoUri.isBlank()) {
                            if (isHindi) "समस्या की फोटो जोड़ें (वैकल्पिक)" else "Attach Problem Photo (Optional)"
                        } else {
                            if (isHindi) "फोटो बदलें" else "Change Photo"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                if (problemPhotoUri.isNotBlank()) {
                    IconButton(
                        onClick = { problemPhotoUri = "" },
                        modifier = Modifier.testTag("booking_photo_clear")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = if (isHindi) "फोटो हटाएं" else "Remove photo"
                        )
                    }
                }
            }
            if (problemPhotoUri.isNotBlank()) {
                AsyncImage(
                    model = problemPhotoUri,
                    contentDescription = if (isHindi) "समस्या की फोटो" else "Attached problem photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            }

            // Payment Method Selection
            Text(
                text = if (isHindi) "भुगतान का तरीका" else "Payment Method",
                style = MaterialTheme.typography.titleSmall
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PaymentMethod.entries.forEach { method ->
                    val selected = paymentMethod == method
                    Surface(
                        onClick = { paymentMethod = method },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            if (selected) 2.dp else 1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Payments,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isHindi) method.labelHi else method.labelEn,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            FeeBreakdownCard(pricing = pricing, isHindi = isHindi)

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (hasAcceptedCustomerTc) StatusSuccessBg else MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(
                    1.dp,
                    if (hasAcceptedCustomerTc) StatusSuccess.copy(alpha = 0.4f)
                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenCustomerTc)
                    .testTag("booking_tc_banner")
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
                            imageVector = if (hasAcceptedCustomerTc) Icons.Filled.CheckCircle else Icons.Filled.Lock,
                            contentDescription = null,
                            tint = if (hasAcceptedCustomerTc) StatusSuccess else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = when {
                                hasAcceptedCustomerTc && isHindi -> "ग्राहक नियम और शर्तें स्वीकृत"
                                hasAcceptedCustomerTc -> "Customer Terms & Conditions Accepted"
                                isHindi -> "बुकिंग से पहले ग्राहक नियम और शर्तें पढ़ें व स्वीकार करें"
                                else -> "Review & accept Customer Terms & Conditions before booking"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = if (hasAcceptedCustomerTc) StatusSuccess else MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    TextButton(onClick = onOpenCustomerTc) {
                        Text(
                            text = if (hasAcceptedCustomerTc) (if (isHindi) "देखें" else "View")
                            else (if (isHindi) "स्वीकार करें" else "Review"),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            Button(
                onClick = {
                    when {
                        name.trim().length < 2 -> formError = if (isHindi) "कृपया पूरा नाम दर्ज करें।" else "Please enter your full name."
                        !isValidIndianMobile(mobile) -> formError = if (isHindi) "कृपया 10 अंकों का मान्य मोबाइल नंबर दर्ज करें।" else "Please enter a valid 10-digit Indian mobile number."
                        address.trim().length < 5 -> formError = if (isHindi) "कृपया बदायूँ का पूरा पता लिखें।" else "Please enter your complete Budaun address."
                        !hasAcceptedCustomerTc -> onOpenCustomerTc()
                        else -> onSubmitBooking(
                            name.trim(),
                            mobile.trim(),
                            address.trim(),
                            selectedArea,
                            bookingDate,
                            selectedTime,
                            problem.trim(),
                            problemPhotoUri,
                            paymentMethod
                        )
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("submit_booking_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.5.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Text(
                    text = when {
                        !hasAcceptedCustomerTc && isHindi -> "नियम स्वीकार करें और बुक करें • ${formatInr(pricing.finalCustomerPayable)}"
                        !hasAcceptedCustomerTc -> "Accept Terms & Book • ${formatInr(pricing.finalCustomerPayable)}"
                        isHindi -> "बुकिंग कन्फर्म करें • ${formatInr(pricing.finalCustomerPayable)}"
                        else -> "Confirm Booking • ${formatInr(pricing.finalCustomerPayable)}"
                    },
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun MyBookingsScreen(
    state: UiState<List<Booking>>,
    isHindi: Boolean,
    onSelectBooking: (Booking) -> Unit,
    onExploreHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isHindi) "मेरी बुकिंग्स" else "My Bookings",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }

        when (state) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            is UiState.Error -> Box(Modifier.padding(16.dp)) {
                ErrorBanner(message = state.message)
            }
            is UiState.Success -> {
                if (state.data.isEmpty()) {
                    EmptyStateView(
                        title = if (isHindi) "अभी कोई बुकिंग नहीं है" else "No bookings yet",
                        subtitle = if (isHindi) "बदायूँ में अपनी पहली होम या कार सेवा बुक करें।"
                        else "Book your first doorstep car or home service in Budaun.",
                        actionLabel = if (isHindi) "सेवाएं देखें" else "Explore Services",
                        onAction = onExploreHome
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.data, key = { it.id }) { booking ->
                            BookingSummaryCard(
                                booking = booking,
                                isHindi = isHindi,
                                onClick = { onSelectBooking(booking) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingDetailScreen(
    booking: Booking,
    isHindi: Boolean,
    isBusy: Boolean,
    onBack: () -> Unit,
    onCancelBooking: (String) -> Unit,
    onConfirmPayment: (PaymentMethod, String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var showCancelDialog by remember { mutableStateOf(false) }
    var cancelReason by remember { mutableStateOf("") }
    var showPayDialog by remember { mutableStateOf(false) }
    var selectedPayMethod by remember { mutableStateOf(booking.paymentMethodEnum) }
    var payRef by remember { mutableStateOf("") }

    val lifecycleSteps = listOf(
        BookingStatus.NEW,
        BookingStatus.PENDING,
        BookingStatus.ACCEPTED,
        BookingStatus.PARTNER_ASSIGNED,
        BookingStatus.ON_THE_WAY,
        BookingStatus.WORK_STARTED,
        BookingStatus.COMPLETED
    )
    val currentOrder = booking.statusEnum.stepOrder

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isHindi) "बुकिंग विवरण" else "Booking Details") },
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Summary header
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = booking.serviceTitle(isHindi),
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.weight(1f)
                        )
                        BookingStatusBadge(status = booking.statusEnum, isHindi = isHindi)
                    }
                    Text(
                        text = "#${booking.id.take(8).uppercase()} • ${booking.bookingDate} • ${booking.preferredTime}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${booking.address} (${booking.area})",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (booking.problemDescription.isNotBlank()) {
                        Text(
                            text = if (isHindi) "समस्या: ${booking.problemDescription}" else "Problem: ${booking.problemDescription}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (booking.problemPhotoUri.isNotBlank()) {
                        AsyncImage(
                            model = booking.problemPhotoUri,
                            contentDescription = if (isHindi) "समस्या की फोटो" else "Problem photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                }
            }

            // Assigned partner card
            if (booking.partnerId.isNotBlank()) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SupportAgent,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isHindi) "नियुक्त पार्टनर" else "Assigned Partner",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = booking.partnerName.ifBlank { "Verified Technician" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (booking.partnerMobile.isNotBlank()) {
                                Text(booking.partnerMobile, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        if (booking.partnerMobile.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    context.startActivity(
                                        Intent(Intent.ACTION_DIAL, Uri.parse("tel:${booking.partnerMobile}"))
                                    )
                                }
                            ) {
                                Icon(Icons.Filled.Call, contentDescription = "Call partner", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            // 8-Step Status Timeline
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isHindi) "बुकिंग ट्रैकिंग स्थिति" else "Live Status Timeline",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (booking.statusEnum == BookingStatus.CANCELLED) {
                        ErrorBanner(
                            message = if (isHindi) "यह बुकिंग रद्द कर दी गई है। ${booking.cancelledReason}"
                            else "This booking was cancelled. ${booking.cancelledReason}"
                        )
                    } else {
                        lifecycleSteps.forEach { step ->
                            val reached = currentOrder >= step.stepOrder
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (reached) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (reached) {
                                        Icon(
                                            Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = step.label(isHindi),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (step == booking.statusEnum) FontWeight.Bold else FontWeight.Normal,
                                    color = if (reached) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Payment Section (Single-payment lock!)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isHindi) "भुगतान विवरण" else "Payment Summary",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        StatusBadge(
                            text = if (isHindi) booking.paymentStatusEnum.labelHi else booking.paymentStatusEnum.labelEn,
                            bgColor = if (booking.paymentStatusEnum == PaymentStatus.PAID) StatusSuccessBg else MaterialTheme.colorScheme.tertiaryContainer,
                            fgColor = if (booking.paymentStatusEnum == PaymentStatus.PAID) StatusSuccess else MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    Text(
                        text = if (booking.customerFeeAmount <= 0.0) {
                            if (isHindi) "सेवा मूल्य: ${formatInr(booking.grossAfterDiscount)} + ग्राहक प्लेटफॉर्म शुल्क: ₹0"
                            else "Service: ${formatInr(booking.grossAfterDiscount)} + Customer Platform Fee: ₹0"
                        } else {
                            if (isHindi) "सेवा मूल्य: ${formatInr(booking.grossAfterDiscount)} + ग्राहक प्लेटफॉर्म शुल्क: ${formatInr(booking.customerFeeAmount)}"
                            else "Service: ${formatInr(booking.grossAfterDiscount)} + Customer Platform Fee: ${formatInr(booking.customerFeeAmount)}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (booking.customerFeeAmount <= 0.0) StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (isHindi) "कुल देय राशि: ${formatInr(booking.finalPrice)} (${booking.paymentMethodEnum.labelHi})"
                        else "Total Payable: ${formatInr(booking.finalPrice)} (${booking.paymentMethodEnum.labelEn})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )

                    if (booking.paymentStatusEnum == PaymentStatus.PAID) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = StatusSuccess, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isHindi) "भुगतान पूर्ण व सुरक्षित (${booking.paymentReference})। दोबारा भुगतान नहीं लिया जाएगा।"
                                else "Payment locked & recorded (${booking.paymentReference}). Double charging is blocked.",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusSuccess
                            )
                        }
                    } else if (booking.statusEnum != BookingStatus.CANCELLED) {
                        Button(
                            onClick = { showPayDialog = true },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("record_payment_button")
                        ) {
                            Text(
                                text = if (isHindi) "भुगतान दर्ज करें (${formatInr(booking.finalPrice)})"
                                else "Confirm Payment (${formatInr(booking.finalPrice)})"
                            )
                        }
                    }
                }
            }

            // Cancel button for cancellable statuses
            if (booking.statusEnum in listOf(
                    BookingStatus.NEW,
                    BookingStatus.PENDING,
                    BookingStatus.ACCEPTED,
                    BookingStatus.PARTNER_ASSIGNED
                )
            ) {
                OutlinedButton(
                    onClick = { showCancelDialog = true },
                    enabled = !isBusy,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusError),
                    border = BorderStroke(1.dp, StatusError.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("cancel_booking_button")
                ) {
                    Text(if (isHindi) "बुकिंग रद्द करें" else "Cancel Booking")
                }
            }
        }
    }

    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text(if (isHindi) "बुकिंग रद्द करें?" else "Cancel Booking?") },
            text = {
                OutlinedTextField(
                    value = cancelReason,
                    onValueChange = { cancelReason = it },
                    label = { Text(if (isHindi) "कारण (वैकल्पिक)" else "Reason (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCancelDialog = false
                        onCancelBooking(cancelReason)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusError)
                ) {
                    Text(if (isHindi) "हाँ, रद्द करें" else "Yes, Cancel")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false }) {
                    Text(if (isHindi) "नहीं" else "No")
                }
            }
        )
    }

    if (showPayDialog) {
        AlertDialog(
            onDismissRequest = { showPayDialog = false },
            title = { Text(if (isHindi) "भुगतान दर्ज करें" else "Confirm Single Payment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isHindi) "यह सिर्फ भुगतान की पुष्टि दर्ज करता है (कोई गेटवे ऑटो-चार्ज नहीं)। एक बार PAID होने पर दोबारा भुगतान नहीं लिया जाएगा।"
                        else "Records your Cash/UPI payment confirmation once in Firestore. Double payment is blocked automatically.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PaymentMethod.entries.forEach { method ->
                            FilterChip(
                                selected = selectedPayMethod == method,
                                onClick = { selectedPayMethod = method },
                                label = { Text(if (isHindi) method.labelHi else method.labelEn) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = payRef,
                        onValueChange = { payRef = it },
                        label = { Text(if (isHindi) "UPI UTR / रसीद नोट" else "UPI UTR / Cash Note") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPayDialog = false
                        onConfirmPayment(selectedPayMethod, payRef)
                    }
                ) {
                    Text(if (isHindi) "पुष्टि करें" else "Mark Paid")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPayDialog = false }) {
                    Text(if (isHindi) "रद्द करें" else "Close")
                }
            }
        )
    }
}
