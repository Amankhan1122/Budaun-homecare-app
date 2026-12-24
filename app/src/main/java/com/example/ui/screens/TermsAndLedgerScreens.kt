package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.NotificationRecord
import com.example.data.PlatformSettings
import com.example.data.SettlementStatus
import com.example.data.TC_VERSION
import com.example.data.TransactionRecord
import com.example.data.TransactionType
import com.example.data.UiState
import com.example.data.UserRole
import com.example.data.formatInr
import java.text.SimpleDateFormat
import java.util.Locale

private fun formatRateLabel(rate: Double): String {
    return if (rate % 1.0 == 0.0) "${rate.toInt()}%" else String.format(Locale.US, "%.1f%%", rate)
}

@Composable
fun TermsAndConditionsDialog(
    role: UserRole,
    settings: PlatformSettings,
    isHindi: Boolean,
    requireConsent: Boolean,
    isBusy: Boolean = false,
    onAccept: () -> Unit,
    onDismiss: () -> Unit
) {
    var checked by remember { mutableStateOf(false) }
    val isPartner = role == UserRole.PARTNER
    val partnerRate = formatRateLabel(settings.partnerCommissionPercent)

    val title = when {
        isPartner && isHindi -> "पार्टनर नियम और शर्तें"
        isPartner -> "Partner Terms & Conditions"
        isHindi -> "ग्राहक नियम और शर्तें"
        else -> "Customer Terms & Conditions"
    }

    val clauses: List<Pair<String, String>> = when {
        isPartner && isHindi -> listOf(
            "1. सफल कार्य पर कमीशन नीति" to
                "प्रत्येक सफलतापूर्वक पूर्ण की गई बुकिंग पर $partnerRate प्लेटफॉर्म कमीशन लागू होता है। यह कटौती आपकी शुद्ध कमाई से पहले कमाई विवरण में स्पष्ट रूप से रुपये (₹) में दिखाई जाती है।",
            "2. रद्द या असफल बुकिंग पर शून्य शुल्क" to
                "किसी भी रद्द, अस्वीकृत या असफल बुकिंग पर आपसे कोई कमीशन (₹0) नहीं लिया जाएगा।",
            "3. मार्केटप्लेस घोषणा" to
                "बदायूँ होमकेयर एक लोकल सर्विस मार्केटप्लेस है जो ग्राहकों को स्वतंत्र सेवा विशेषज्ञों से जोड़ता है।",
            "4. एक बार भुगतान और पारदर्शी रिकॉर्ड" to
                "ग्राहक से भुगतान केवल एक बार (नकद या UPI) लिया जाए। सभी भुगतान और निपटान आपके लेन-देन रिकॉर्ड में सुरक्षित रखे जाते हैं।",
            "5. सेवा गुणवत्ता और ग्राहक सुरक्षा" to
                "स्वीकार की गई बुकिंग का विवरण गोपनीय रखें, समय पर पहुँचें और एडमिन सत्यापन नियमों का पालन करें।"
        )
        isPartner -> listOf(
            "1. Successful-Job Commission Policy" to
                "A $partnerRate platform commission applies per successfully completed service booking. Deductions are clearly itemized in rupees (₹) in your earnings statement.",
            "2. Zero Commission on Cancelled or Unsuccessful Jobs" to
                "No partner commission (₹0) is ever charged on cancelled, rejected, or unsuccessful jobs.",
            "3. Marketplace Disclosure" to
                "Budaun HomeCare operates as a local service marketplace connecting customers with independent service professionals.",
            "4. Single-Payment & Transparent Records" to
                "Collect payment from the customer only once (Cash or UPI). Every payment, deduction, and settlement is logged in your transaction ledger.",
            "5. Service Quality & Privacy" to
                "Keep assigned customer contact details confidential, arrive on schedule, and maintain verified KYC records."
        )
        isHindi -> listOf(
            "1. ग्राहक के लिए शून्य प्लेटफॉर्म कमीशन" to
                "बदायूँ होमकेयर पर ग्राहक से कोई प्लेटफॉर्म कमीशन या छिपा हुआ शुल्क (₹0 / 0%) नहीं लिया जाता। आप केवल सहमति प्राप्त सेवा मूल्य का भुगतान करते हैं।",
            "2. एकल भुगतान सुरक्षा" to
                "एक बुकिंग के लिए केवल एक बार भुगतान (नकद या UPI) करें। दोबारा भुगतान नहीं लिया जाता।",
            "3. रद्द करने की नीति" to
                "काम शुरू होने से पहले बुकिंग रद्द की जा सकती है। सभी भुगतान और रद्द रिकॉर्ड आपके भुगतान इतिहास में सुरक्षित रहते हैं।",
            "4. मार्केटप्लेस सूचना" to
                "बदायूँ होमकेयर केवल ग्राहकों और स्थानीय सेवा विशेषज्ञों को जोड़ने वाला प्लेटफॉर्म है।",
            "5. पारदर्शी बिलिंग" to
                "हर लेन-देन का पूरा विवरण आपके प्रोफ़ाइल के 'भुगतान इतिहास' अनुभाग में उपलब्ध रहता है।"
        )
        else -> listOf(
            "1. Zero Customer Platform Commission" to
                "Customers pay 0% platform commission (₹0 platform fee) with no hidden charges. You pay only the agreed service price.",
            "2. Single-Payment Protection" to
                "Each booking is paid only once via Cash or UPI. You will never be charged twice for the same service.",
            "3. Cancellation Policy" to
                "Bookings can be cancelled before work begins. All payments and cancellations are recorded transparently in your payment history.",
            "4. Marketplace Notice" to
                "Budaun HomeCare is a local service marketplace connecting customers with independent technicians across Budaun district.",
            "5. Transparent Billing & Records" to
                "Complete payment history and receipt records remain accessible anytime from your Profile."
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(10.dp).size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isHindi) "संस्करण: $TC_VERSION" else "Policy Version: $TC_VERSION",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                HorizontalDivider()
                Spacer(Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VerifiedUser,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = when {
                                    isPartner && isHindi ->
                                        "स्पष्ट शुल्क नीति: केवल सफलतापूर्वक पूर्ण सेवाओं पर $partnerRate कमीशन। रद्द या असफल कार्यों पर ₹0 शुल्क।"
                                    isPartner ->
                                        "Clear Fee Policy: $partnerRate commission applies only to successfully completed jobs. Cancelled or unsuccessful jobs incur ₹0."
                                    isHindi ->
                                        "ग्राहक शुल्क नीति: ग्राहक के लिए 0% कमीशन (₹0 प्लेटफॉर्म शुल्क)। कोई छिपा हुआ शुल्क नहीं।"
                                    else ->
                                        "Customer Fee Policy: 0% platform commission (₹0 fee) for customers. No hidden charges."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    clauses.forEach { (heading, body) ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = heading,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(Modifier.height(10.dp))

                if (requireConsent) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { checked = !checked }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { checked = it },
                            modifier = Modifier.testTag("tc_accept_checkbox")
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isHindi) {
                                "मैंने उपरोक्त नियम और शर्तें तथा लागू शुल्क नीति पढ़ और समझ ली है।"
                            } else {
                                "I have read and agree to these Terms & Conditions and the applicable fee policy."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("tc_decline_button")
                        ) {
                            Text(if (isHindi) "रद्द करें" else "Cancel")
                        }
                        Button(
                            onClick = onAccept,
                            enabled = checked && !isBusy,
                            modifier = Modifier
                                .weight(1.3f)
                                .heightIn(min = 48.dp)
                                .testTag("tc_accept_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Text(if (isHindi) "स्वीकार करें" else "Accept & Continue")
                            }
                        }
                    }
                } else {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("tc_close_button")
                    ) {
                        Text(if (isHindi) "बंद करें" else "Close")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerPaymentHistoryScreen(
    transactionsState: UiState<List<TransactionRecord>>,
    isHindi: Boolean,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (isHindi) "भुगतान इतिहास" else "Payment History",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("payment_history_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isHindi) "वापस" else "Back"
                        )
                    }
                }
            )
        }
    ) { padding ->
        TransactionLedgerBody(
            transactionsState = transactionsState,
            isHindi = isHindi,
            viewAsPartner = false,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        )
    }
}

@Composable
fun TransactionLedgerBody(
    transactionsState: UiState<List<TransactionRecord>>,
    isHindi: Boolean,
    viewAsPartner: Boolean,
    modifier: Modifier = Modifier
) {
    when (transactionsState) {
        is UiState.Loading -> {
            Column(
                modifier = modifier.padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            Column(
                modifier = modifier.padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = transactionsState.message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        is UiState.Success -> {
            val records = transactionsState.data
            if (records.isEmpty()) {
                Column(
                    modifier = modifier.padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = if (isHindi) "अभी कोई लेन-देन रिकॉर्ड नहीं है" else "No transaction records yet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (isHindi) {
                            "भुगतान, पूर्ण कार्य निपटान और रद्द रिकॉर्ड यहाँ दिखाई देंगे।"
                        } else {
                            "Payments, job settlements, and cancellation records will appear here."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = modifier,
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(records, key = { it.id }) { tx ->
                        TransactionRecordCard(
                            tx = tx,
                            isHindi = isHindi,
                            viewAsPartner = viewAsPartner
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TransactionRecordCard(
    tx: TransactionRecord,
    isHindi: Boolean,
    viewAsPartner: Boolean,
    showAdminAudit: Boolean = false,
    onMarkSettled: (() -> Unit)? = null
) {
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US) }
    val dateLabel = tx.createdAt?.toDate()?.let { dateFormat.format(it) } ?: ""
    val isCancelled = tx.typeEnum == TransactionType.BOOKING_CANCELLED_NO_COMMISSION
    val isSettlement = tx.typeEnum == TransactionType.JOB_COMPLETED_SETTLEMENT
    val accent = when {
        isCancelled -> MaterialTheme.colorScheme.error
        isSettlement -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.tertiary
    }
    val icon = when {
        isCancelled -> Icons.Rounded.Cancel
        isSettlement -> Icons.Rounded.CheckCircle
        else -> Icons.Outlined.Payments
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = tx.serviceTitle(isHindi).ifBlank { if (isHindi) "सेवा" else "Service" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isHindi) tx.typeEnum.labelHi else tx.typeEnum.labelEn,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
                    }
                }
                Text(
                    text = if (viewAsPartner) formatInr(tx.partnerNetEarning)
                    else formatInr(tx.customerPaidTotal),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isCancelled) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.primary
                )
            }

            HorizontalDivider()

            if (viewAsPartner) {
                LedgerRow(
                    label = if (isHindi) "सेवा मूल्य" else "Service Value",
                    value = formatInr(tx.grossServiceAmount)
                )
                LedgerRow(
                    label = if (isHindi) "लागू कटौती" else "Applicable Deductions",
                    value = if (isCancelled) "₹0" else "- ${formatInr(tx.partnerDeduction)}"
                )
                LedgerRow(
                    label = if (isHindi) "शुद्ध कमाई" else "Net Earning",
                    value = formatInr(tx.partnerNetEarning),
                    bold = true
                )
            } else {
                LedgerRow(
                    label = if (isHindi) "सेवा मूल्य" else "Service Value",
                    value = formatInr(tx.grossServiceAmount)
                )
                LedgerRow(
                    label = if (isHindi) "लागू सेवा शुल्क" else "Applicable Charges",
                    value = formatInr(tx.applicableCustomerCharge)
                )
                LedgerRow(
                    label = if (isHindi) "कुल देय / भुगतान" else "Total Paid",
                    value = formatInr(tx.customerPaidTotal),
                    bold = true
                )
                if (showAdminAudit) {
                    LedgerRow(
                        label = if (isHindi) "पार्टनर कटौती" else "Partner Commission",
                        value = formatInr(tx.partnerDeduction)
                    )
                    LedgerRow(
                        label = if (isHindi) "पार्टनर शुद्ध कमाई" else "Partner Net",
                        value = formatInr(tx.partnerNetEarning)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${tx.paymentMethod} • ${tx.reference.ifBlank { "-" }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (dateLabel.isNotBlank()) {
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (showAdminAudit && !isCancelled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusBadge(
                        text = if (isHindi) tx.settlementEnum.labelHi else tx.settlementEnum.labelEn,
                        bgColor = if (tx.settlementEnum == SettlementStatus.SETTLED) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.tertiaryContainer,
                        fgColor = if (tx.settlementEnum == SettlementStatus.SETTLED) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    if (tx.settlementEnum == SettlementStatus.PENDING && onMarkSettled != null) {
                        OutlinedButton(
                            onClick = onMarkSettled,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(if (isHindi) "निपटान पूर्ण करें" else "Mark Settled")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsDialog(
    notifications: List<NotificationRecord>,
    isHindi: Boolean,
    onMarkRead: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.US) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isHindi) "सूचनाएं" else "Notifications",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                HorizontalDivider()
                if (notifications.isEmpty()) {
                    Text(
                        text = if (isHindi) "अभी कोई नई सूचना नहीं है।" else "No notifications yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        notifications.forEach { n ->
                            val ts = n.createdAt?.toDate()?.let { dateFormat.format(it) } ?: ""
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (n.read) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { if (!n.read) onMarkRead(n.id) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = n.title(isHindi),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (ts.isNotBlank()) {
                                            Text(
                                                text = ts,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(
                                        text = n.body(isHindi),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text(if (isHindi) "बंद करें" else "Close")
                }
            }
        }
    }
}

@Composable
private fun LedgerRow(
    label: String,
    value: String,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
