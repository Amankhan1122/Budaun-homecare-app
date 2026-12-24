package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.BookOnline
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AccountStatus
import com.example.data.ApprovalStatus
import com.example.data.Booking
import com.example.data.BookingStatus
import com.example.data.DEFAULT_CUSTOMER_FEE_PERCENT
import com.example.data.DEFAULT_PARTNER_COMMISSION_PERCENT
import com.example.data.OfferBanner
import com.example.data.PartnerProfile
import com.example.data.PaymentStatus
import com.example.data.PlatformSettings
import com.example.data.ServiceCategory
import com.example.data.ServiceItem
import com.example.data.SettlementStatus
import com.example.data.TcAcceptance
import com.example.data.TransactionRecord
import com.example.data.TransactionType
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.formatInr
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun AdminDashboardScreen(
    isVerifiedAdmin: Boolean,
    isHindi: Boolean,
    isBusy: Boolean,
    categories: List<ServiceCategory>,
    services: List<ServiceItem>,
    offers: List<OfferBanner>,
    settings: PlatformSettings,
    usersState: UiState<List<UserProfile>>,
    partnersState: UiState<List<PartnerProfile>>,
    bookingsState: UiState<List<Booking>>,
    transactionsState: UiState<List<TransactionRecord>>,
    tcAcceptancesState: UiState<List<TcAcceptance>>,
    onToggleLanguage: () -> Unit,
    onExitAdmin: () -> Unit,
    onSeedCatalog: () -> Unit,
    onUpdatePartnerApproval: (String, ApprovalStatus) -> Unit,
    onUpdateUserStatus: (String, AccountStatus) -> Unit,
    onAssignPartner: (String, PartnerProfile) -> Unit,
    onUpdateBookingStatus: (Booking, BookingStatus) -> Unit,
    onUpdateBookingPayment: (String, PaymentStatus) -> Unit,
    onSaveCategory: (ServiceCategory) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onSaveService: (ServiceItem) -> Unit,
    onDeleteService: (String) -> Unit,
    onSaveOffer: (OfferBanner) -> Unit,
    onDeleteOffer: (String) -> Unit,
    onMarkTransactionSettled: (String) -> Unit,
    onSaveSettings: (Double, Double, String, String) -> Unit
) {
    BackHandler(onBack = onExitAdmin)

    // Strict hard security wall in UI (mirrors Firestore rules)
    if (!isVerifiedAdmin) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ErrorBanner(
                message = if (isHindi) "पहुंच अस्वीकृत: केवल अधिकृत एडमिन ही इस पैनल का उपयोग कर सकते हैं।"
                else "Access denied: Only authorized admins can view this dashboard."
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onExitAdmin) { Text(if (isHindi) "वापस जाएं" else "Go Back") }
        }
        return
    }

    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var editingCategory by remember { mutableStateOf<ServiceCategory?>(null) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var editingService by remember { mutableStateOf<ServiceItem?>(null) }
    var showServiceDialog by remember { mutableStateOf(false) }
    var editingOffer by remember { mutableStateOf<OfferBanner?>(null) }
    var showOfferDialog by remember { mutableStateOf(false) }
    var managingBooking by remember { mutableStateOf<Booking?>(null) }

    val users = (usersState as? UiState.Success)?.data ?: emptyList()
    val partners = (partnersState as? UiState.Success)?.data ?: emptyList()
    val approvedPartners = remember(partners) { partners.filter { it.approvalEnum == ApprovalStatus.APPROVED } }
    val pendingPartners = remember(partners) { partners.filter { it.approvalEnum == ApprovalStatus.PENDING } }
    val bookings = (bookingsState as? UiState.Success)?.data ?: emptyList()
    val allTransactions = (transactionsState as? UiState.Success)?.data ?: emptyList()

    val completedBookings = remember(bookings) { bookings.filter { it.statusEnum == BookingStatus.COMPLETED } }
    val pendingBookings = remember(bookings) {
        bookings.filter { it.statusEnum in listOf(BookingStatus.NEW, BookingStatus.PENDING, BookingStatus.ACCEPTED, BookingStatus.PARTNER_ASSIGNED) }
    }
    val cancelledBookings = remember(bookings) { bookings.filter { it.statusEnum == BookingStatus.CANCELLED } }
    val totalServiceValue = remember(completedBookings) { completedBookings.sumOf { it.grossAfterDiscount } }
    val custFees = remember(completedBookings) { completedBookings.sumOf { it.effectiveCustomerFee } }
    val partnerComm = remember(completedBookings) { completedBookings.sumOf { it.effectivePartnerCommission } }
    val totalRevenue = custFees + partnerComm
    val pendingSettlementsCount = remember(allTransactions) {
        allTransactions.count {
            it.settlementEnum == SettlementStatus.PENDING &&
                it.type != TransactionType.BOOKING_CANCELLED_NO_COMMISSION.name
        }
    }

    val nowMs = System.currentTimeMillis()
    val dailyRev = remember(completedBookings) {
        completedBookings.filter { (nowMs - (it.createdAt?.toDate()?.time ?: nowMs)) <= 86_400_000L }
            .sumOf { it.effectiveCustomerFee + it.effectivePartnerCommission }
    }
    val weeklyRev = remember(completedBookings) {
        completedBookings.filter { (nowMs - (it.createdAt?.toDate()?.time ?: nowMs)) <= 7L * 86_400_000L }
            .sumOf { it.effectiveCustomerFee + it.effectivePartnerCommission }
    }
    val monthlyRev = remember(completedBookings) {
        completedBookings.filter { (nowMs - (it.createdAt?.toDate()?.time ?: nowMs)) <= 30L * 86_400_000L }
            .sumOf { it.effectiveCustomerFee + it.effectivePartnerCommission }
    }

    val tabs = if (isHindi) listOf("ओवरव्यू", "बुकिंग्स", "पार्टनर्स", "प्राइस", "लेजर")
    else listOf("Overview", "Bookings", "Partners", "Pricing", "Ledger")

    Column(modifier = Modifier.fillMaxSize()) {
        BudaunBrandBar(
            isHindi = isHindi,
            subtitle = if (isHindi) "प्राइवेट एडमिन डैशबोर्ड" else "Private Admin Dashboard",
            onToggleLanguage = onToggleLanguage
        )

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
            0 -> { // Overview & Revenue Reports
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Button(
                            onClick = onSeedCatalog,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("seed_catalog_button")
                        ) {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isHindi) "डिफ़ॉल्ट 14 श्रेणियाँ व सेवाएं सिंक करें" else "Sync Default 14 Categories & Services")
                        }
                    }
                    item {
                        OutlinedButton(
                            onClick = {
                                val csv = buildBookingsCsv(bookings)
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/csv"
                                    putExtra(Intent.EXTRA_SUBJECT, "Budaun HomeCare Report")
                                    putExtra(Intent.EXTRA_TEXT, csv)
                                }
                                context.startActivity(
                                    Intent.createChooser(
                                        sendIntent,
                                        if (isHindi) "CSV रिपोर्ट साझा करें" else "Export CSV Report"
                                    )
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("export_csv_button")
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isHindi) "बुकिंग और कमीशन रिपोर्ट निर्यात करें (CSV)" else "Export Bookings & Commission CSV")
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            StatKpiCard(if (isHindi) "कुल ग्राहक" else "Customers", "${users.size}", Icons.Filled.Groups, StatusInfo, Modifier.weight(1f))
                            StatKpiCard(if (isHindi) "स्वीकृत पार्टनर्स" else "Approved Partners", "${approvedPartners.size}", Icons.Filled.VerifiedUser, StatusSuccess, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            StatKpiCard(if (isHindi) "लंबित आवेदन" else "Pending Apps", "${pendingPartners.size}", Icons.Filled.Engineering, StatusWarning, Modifier.weight(1f))
                            StatKpiCard(if (isHindi) "कुल बुकिंग" else "Total Bookings", "${bookings.size}", Icons.Filled.BookOnline, StatusInfo, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            StatKpiCard(if (isHindi) "पूर्ण बुकिंग" else "Completed", "${completedBookings.size}", Icons.Filled.CheckCircle, StatusSuccess, Modifier.weight(1f))
                            StatKpiCard(if (isHindi) "रद्द बुकिंग" else "Cancelled", "${cancelledBookings.size}", Icons.Filled.Cancel, StatusError, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            StatKpiCard(if (isHindi) "कुल सेवा मूल्य" else "Service Value", formatInr(totalServiceValue), Icons.Filled.AttachMoney, StatusInfo, Modifier.weight(1f))
                            StatKpiCard(if (isHindi) "प्लेटफॉर्म कमीशन" else "Platform Commission", formatInr(partnerComm), Icons.Filled.Percent, StatusSuccess, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            StatKpiCard(if (isHindi) "कुल आय" else "Total Revenue", formatInr(totalRevenue), Icons.Filled.AttachMoney, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                            StatKpiCard(if (isHindi) "लंबित निपटान" else "Pending Settlements", "$pendingSettlementsCount", Icons.Filled.HourglassTop, StatusWarning, Modifier.weight(1f))
                        }
                    }
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(if (isHindi) "आय रिपोर्ट (केवल पूर्ण कार्य; रद्द पर ₹0 कमीशन)" else "Earnings Reports (Completed jobs only; ₹0 on cancelled)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(if (isHindi) "दैनिक आय: ${formatInr(dailyRev)}" else "Daily Earnings: ${formatInr(dailyRev)}", style = MaterialTheme.typography.bodyMedium)
                                Text(if (isHindi) "साप्ताहिक आय: ${formatInr(weeklyRev)}" else "Weekly Earnings: ${formatInr(weeklyRev)}", style = MaterialTheme.typography.bodyMedium)
                                Text(if (isHindi) "मासिक आय: ${formatInr(monthlyRev)}" else "Monthly Earnings: ${formatInr(monthlyRev)}", style = MaterialTheme.typography.bodyMedium)
                                Text(if (isHindi) "ग्राहक शुल्क दर: ${settings.customerFeePercent}% | कुल: ${formatInr(custFees)}" else "Customer Fee Rate: ${settings.customerFeePercent}% | Total: ${formatInr(custFees)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                                Text(if (isHindi) "पार्टनर कमीशन दर: ${settings.partnerCommissionPercent}% | कुल: ${formatInr(partnerComm)}" else "Partner Commission Rate: ${settings.partnerCommissionPercent}% | Total: ${formatInr(partnerComm)}", style = MaterialTheme.typography.bodyMedium, color = StatusSuccess)
                            }
                        }
                    }
                    item {
                        OutlinedButton(onClick = onExitAdmin, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(if (isHindi) "ग्राहक ऐप पर वापस जाएं" else "Return to Customer App")
                        }
                    }
                }
            }

            1 -> { // Bookings Management
                if (bookings.isEmpty()) {
                    EmptyStateView(
                        title = if (isHindi) "कोई बुकिंग नहीं" else "No bookings yet",
                        subtitle = if (isHindi) "सभी ग्राहक बुकिंग्स यहां दिखेंगी।" else "All customer bookings appear here in real time."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(bookings, key = { it.id }) { booking ->
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(booking.serviceTitle(isHindi), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                        BookingStatusBadge(booking.statusEnum, isHindi)
                                    }
                                    Text("${booking.customerName} • ${booking.customerMobile}", style = MaterialTheme.typography.bodySmall)
                                    Text("${booking.address} (${booking.area})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("Partner: ${booking.partnerName.ifBlank { "Unassigned" }} | ${formatInr(booking.finalPrice)} (${booking.paymentStatus})", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = { managingBooking = booking }, shape = RoundedCornerShape(10.dp)) {
                                            Text(if (isHindi) "प्रबंधित करें" else "Manage")
                                        }
                                        if (booking.paymentStatusEnum == PaymentStatus.PENDING) {
                                            OutlinedButton(onClick = { onUpdateBookingPayment(booking.id, PaymentStatus.PAID) }, shape = RoundedCornerShape(10.dp)) {
                                                Text(if (isHindi) "Paid करें" else "Mark Paid")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> { // Partners Management
                if (partners.isEmpty()) {
                    EmptyStateView(
                        title = if (isHindi) "कोई पार्टनर पंजीकृत नहीं" else "No partners registered",
                        subtitle = if (isHindi) "नए पार्टनर आवेदन यहां सत्यापन के लिए दिखेंगे।" else "Partner KYC applications appear here for approval."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(partners, key = { it.id }) { partner ->
                            val pCompleted = completedBookings.count { it.partnerId == partner.userId }
                            val pComm = completedBookings.filter { it.partnerId == partner.userId }.sumOf { it.effectivePartnerCommission }
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(partner.fullName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                        ApprovalStatusBadge(partner.approvalEnum, isHindi)
                                    }
                                    Text("${partner.mobile} • ${partner.serviceArea}", style = MaterialTheme.typography.bodySmall)
                                    Text("KYC: ${partner.idDocType} • ${partner.idDocNumber}", style = MaterialTheme.typography.bodySmall)
                                    Text("Payout (${partner.payoutMethod}): ${partner.upiOrAccount}", style = MaterialTheme.typography.bodySmall)
                                    Text(if (isHindi) "पूर्ण कार्य: $pCompleted | कमीशन: ${formatInr(pComm)}" else "Completed: $pCompleted | Commission: ${formatInr(pComm)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { onUpdatePartnerApproval(partner.id, ApprovalStatus.APPROVED) },
                                            enabled = !isBusy && partner.approvalEnum != ApprovalStatus.APPROVED,
                                            colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess),
                                            shape = RoundedCornerShape(10.dp)
                                        ) { Text(if (isHindi) "मंजूर" else "Approve") }
                                        OutlinedButton(
                                            onClick = { onUpdatePartnerApproval(partner.id, ApprovalStatus.REJECTED) },
                                            enabled = !isBusy,
                                            shape = RoundedCornerShape(10.dp)
                                        ) { Text(if (isHindi) "अस्वीकार" else "Reject") }
                                        OutlinedButton(
                                            onClick = { onUpdatePartnerApproval(partner.id, ApprovalStatus.SUSPENDED) },
                                            enabled = !isBusy,
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusError),
                                            shape = RoundedCornerShape(10.dp)
                                        ) { Text(if (isHindi) "निलंबित" else "Suspend") }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            3 -> { // Pricing, Fees, Offers & Customer Accounts
                var custFeeInput by remember(settings.customerFeePercent) { mutableStateOf(settings.customerFeePercent.toString()) }
                var partCommInput by remember(settings.partnerCommissionPercent) { mutableStateOf(settings.partnerCommissionPercent.toString()) }
                var supportPhoneInput by remember(settings.supportPhone) { mutableStateOf(settings.supportPhone) }

                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(if (isHindi) "प्लेटफॉर्म शुल्क सेटिंग्स" else "Platform Fee Settings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = custFeeInput, onValueChange = { custFeeInput = it }, label = { Text("Customer Fee %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = partCommInput, onValueChange = { partCommInput = it }, label = { Text("Partner Comm %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                                }
                                OutlinedTextField(value = supportPhoneInput, onValueChange = { supportPhoneInput = it }, label = { Text("Support Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                Button(
                                    onClick = {
                                        onSaveSettings(
                                            custFeeInput.toDoubleOrNull() ?: DEFAULT_CUSTOMER_FEE_PERCENT,
                                            partCommInput.toDoubleOrNull() ?: DEFAULT_PARTNER_COMMISSION_PERCENT,
                                            supportPhoneInput,
                                            settings.supportEmail
                                        )
                                    },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text(if (isHindi) "शुल्क सुरक्षित करें" else "Save Fee Settings") }
                            }
                        }
                    }

                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.Category, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(if (isHindi) "सेवा श्रेणियाँ (${categories.size})" else "Service Categories (${categories.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { editingCategory = null; showCategoryDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("add_category_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Text(if (isHindi) "जोड़ें" else "Add")
                            }
                        }
                    }

                    items(categories, key = { "adm_cat_${it.id}" }) { cat ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                        ) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(cat.displayName(isHindi), style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "${cat.id} • #${cat.sortOrder}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusBadge(
                                    text = if (cat.active) (if (isHindi) "सक्रिय" else "Active") else (if (isHindi) "बंद" else "Disabled"),
                                    bgColor = if (cat.active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    fgColor = if (cat.active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                IconButton(
                                    onClick = { onSaveCategory(cat.copy(active = !cat.active)) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = if (cat.active) "Disable category" else "Enable category",
                                        tint = if (cat.active) StatusSuccess else MaterialTheme.colorScheme.outline
                                    )
                                }
                                IconButton(onClick = { editingCategory = cat; showCategoryDialog = true }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit category")
                                }
                                IconButton(onClick = { onDeleteCategory(cat.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete category", tint = StatusError)
                                }
                            }
                        }
                    }

                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (isHindi) "सेवाएं और मूल्य (${services.size})" else "Services & Pricing (${services.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Button(onClick = { editingService = null; showServiceDialog = true }, shape = RoundedCornerShape(12.dp), modifier = Modifier.heightIn(min = 48.dp)) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Text(if (isHindi) "जोड़ें" else "Add")
                            }
                        }
                    }

                    items(services, key = { "adm_svc_${it.id}" }) { svc ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                        ) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(svc.displayTitle(isHindi), style = MaterialTheme.typography.titleSmall)
                                    Text("${formatInr(svc.basePrice)} (${svc.discountPercent.toInt()}% off)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = { editingService = svc; showServiceDialog = true }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit service")
                                }
                                IconButton(onClick = { onDeleteService(svc.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete service", tint = StatusError)
                                }
                            }
                        }
                    }

                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (isHindi) "ऑफर और कूपन (${offers.size})" else "Offers & Coupons (${offers.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Button(onClick = { editingOffer = null; showOfferDialog = true }, shape = RoundedCornerShape(12.dp)) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Text(if (isHindi) "ऑफर" else "Offer")
                            }
                        }
                    }

                    items(offers, key = { "adm_off_${it.id}" }) { offer ->
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(if (isHindi) offer.titleHi else offer.titleEn, style = MaterialTheme.typography.titleSmall)
                                    Text("${offer.couponCode} • ${offer.discountPercent.toInt()}% OFF", style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(onClick = { editingOffer = offer; showOfferDialog = true }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit offer")
                                }
                                IconButton(onClick = { onDeleteOffer(offer.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete offer", tint = StatusError)
                                }
                            }
                        }
                    }

                    item {
                        Text(if (isHindi) "ग्राहक खाते (${users.size})" else "Customer Accounts (${users.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    items(users, key = { "adm_usr_${it.id}" }) { usr ->
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(usr.name, style = MaterialTheme.typography.titleSmall)
                                    Text("${usr.email} • ${usr.role}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                val isSuspended = usr.accountStatus == AccountStatus.SUSPENDED.name
                                OutlinedButton(
                                    onClick = {
                                        onUpdateUserStatus(
                                            usr.id,
                                            if (isSuspended) AccountStatus.ACTIVE else AccountStatus.SUSPENDED
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(if (isSuspended) "Activate" else "Suspend")
                                }
                            }
                        }
                    }
                }
            }

            4 -> { // Transactions Ledger & T&C Acceptances Audit
                val txList = (transactionsState as? UiState.Success)?.data ?: emptyList()
                val tcList = (tcAcceptancesState as? UiState.Success)?.data ?: emptyList()
                val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US) }
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text(
                            text = if (isHindi) "लेन-देन रिकॉर्ड (${txList.size})" else "Transactions Ledger (${txList.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (txList.isEmpty()) {
                        item {
                            Text(
                                text = if (isHindi) "अभी कोई लेन-देन रिकॉर्ड नहीं है।" else "No transactions logged yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(txList, key = { "adm_tx_${it.id}" }) { tx ->
                            TransactionRecordCard(
                                tx = tx,
                                isHindi = isHindi,
                                viewAsPartner = false,
                                showAdminAudit = true,
                                onMarkSettled = { onMarkTransactionSettled(tx.id) }
                            )
                        }
                    }

                    item {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (isHindi) "T&C स्वीकृति रिकॉर्ड (${tcList.size})" else "T&C Acceptances Audit (${tcList.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (tcList.isEmpty()) {
                        item {
                            Text(
                                text = if (isHindi) "अभी कोई T&C स्वीकृति रिकॉर्ड नहीं है।" else "No T&C acceptance records yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(tcList, key = { "adm_tc_${it.id}" }) { tc ->
                            val ts = tc.acceptedAt?.toDate()?.let { dateFmt.format(it) } ?: ""
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${tc.userName} (${tc.role})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(tc.tcVersion, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Text(tc.userEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = "Snapshot • Customer Fee: ${tc.customerFeePercentSnapshot}% | Partner Comm: ${tc.partnerCommissionPercentSnapshot}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StatusSuccess
                                    )
                                    if (ts.isNotBlank()) {
                                        Text(ts, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCategoryDialog) {
        AdminCategoryEditorDialog(
            initial = editingCategory,
            isHindi = isHindi,
            onDismiss = { showCategoryDialog = false },
            onSave = { onSaveCategory(it); showCategoryDialog = false }
        )
    }
    if (showServiceDialog) {
        AdminServiceEditorDialog(
            initial = editingService,
            categories = categories,
            isHindi = isHindi,
            onDismiss = { showServiceDialog = false },
            onSave = { onSaveService(it); showServiceDialog = false }
        )
    }
    if (showOfferDialog) {
        AdminOfferEditorDialog(
            initial = editingOffer,
            isHindi = isHindi,
            onDismiss = { showOfferDialog = false },
            onSave = { onSaveOffer(it); showOfferDialog = false }
        )
    }
    val bk = managingBooking
    if (bk != null) {
        AdminManageBookingDialog(
            booking = bk,
            approvedPartners = approvedPartners,
            isHindi = isHindi,
            onDismiss = { managingBooking = null },
            onAssignPartner = { p -> onAssignPartner(bk.id, p) },
            onChangeStatus = { st -> onUpdateBookingStatus(bk, st) }
        )
    }
}

private fun csvEscape(value: String): String {
    val clean = value.replace("\"", "\"\"").replace("\n", " ").replace("\r", " ")
    return "\"$clean\""
}

private fun buildBookingsCsv(bookings: List<Booking>): String {
    val sb = StringBuilder()
    sb.appendLine("BookingID,Date,Time,Service,Customer,Mobile,Area,Partner,Status,PaymentMethod,PaymentStatus,ServiceAmount,CustomerFee,FinalPayable,PartnerCommission,PartnerNet,SettlementStatus")
    for (b in bookings) {
        sb.appendLine(
            listOf(
                b.id,
                b.bookingDate,
                b.preferredTime,
                b.serviceTitleEn.ifBlank { b.serviceTitleHi },
                b.customerName,
                b.customerMobile,
                b.area,
                b.partnerName.ifBlank { "Unassigned" },
                b.status,
                b.paymentMethod,
                b.paymentStatus,
                b.grossAfterDiscount.toString(),
                b.effectiveCustomerFee.toString(),
                b.finalPrice.toString(),
                b.effectivePartnerCommission.toString(),
                b.effectivePartnerNetEarning.toString(),
                b.settlementStatus
            ).joinToString(",") { csvEscape(it) }
        )
    }
    return sb.toString()
}
