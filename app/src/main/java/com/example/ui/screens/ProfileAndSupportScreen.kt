package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AppMode
import com.example.data.PlatformSettings
import com.example.data.UserProfile
import com.example.data.isValidIndianMobile
import com.example.ui.theme.StatusError

@Composable
fun CustomerProfileScreen(
    userProfile: UserProfile?,
    userEmail: String,
    isHindi: Boolean,
    isVerifiedAdmin: Boolean,
    isBusy: Boolean,
    onSaveProfile: (name: String, mobile: String, address: String) -> Unit,
    onToggleLanguage: () -> Unit,
    onSwitchMode: (AppMode) -> Unit,
    onOpenPaymentHistory: () -> Unit,
    onOpenCustomerTc: () -> Unit,
    onOpenSupport: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var name by remember(userProfile?.name) { mutableStateOf(userProfile?.name.orEmpty()) }
    var mobile by remember(userProfile?.mobile) { mutableStateOf(userProfile?.mobile.orEmpty()) }
    var address by remember(userProfile?.address) { mutableStateOf(userProfile?.address.orEmpty()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile Header
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = userProfile?.name?.ifBlank { "Customer" } ?: "Customer",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = userEmail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    StatusBadge(
                        text = if (isVerifiedAdmin) (if (isHindi) "अधिकृत एडमिन" else "Authorized Admin")
                        else (if (isHindi) "ग्राहक खाता" else "Customer Account"),
                        bgColor = MaterialTheme.colorScheme.surface,
                        fgColor = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Editable Profile Form
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isHindi) "प्रोफ़ाइल जानकारी" else "Profile Information",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (isHindi) "पूरा नाम" else "Full Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = mobile,
                    onValueChange = { if (it.length <= 10) mobile = it.filter(Char::isDigit) },
                    label = { Text(if (isHindi) "मोबाइल नंबर" else "Mobile Number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    isError = mobile.isNotEmpty() && !isValidIndianMobile(mobile),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(if (isHindi) "बदायूँ का पता" else "Budaun Address") },
                    minLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { onSaveProfile(name, mobile, address) },
                    enabled = !isBusy && name.isNotBlank() && (mobile.isEmpty() || isValidIndianMobile(mobile)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("save_profile_button")
                ) {
                    Text(if (isHindi) "प्रोफ़ाइल सुरक्षित करें" else "Save Profile")
                }
            }
        }

        // Interface Switcher (Admin portal STRICTLY hidden unless isVerifiedAdmin == true!)
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (isHindi) "पार्टनर व सेटिंग्स" else "Portals & Preferences",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
                ProfileMenuRow(
                    icon = Icons.Filled.Engineering,
                    title = if (isHindi) "पार्टनर ऐप खोलें" else "Open Partner App",
                    subtitle = if (isHindi) "सर्विस प्रोफेशनल के रूप में जुड़ें या काम करें"
                    else "Register or manage your service jobs",
                    onClick = { onSwitchMode(AppMode.PARTNER) },
                    modifier = Modifier.testTag("switch_to_partner_button")
                )
                if (isVerifiedAdmin) {
                    ProfileMenuRow(
                        icon = Icons.Filled.AdminPanelSettings,
                        title = if (isHindi) "प्राइवेट एडमिन डैशबोर्ड" else "Private Admin Dashboard",
                        subtitle = if (isHindi) "केवल अधिकृत एडमिन के लिए" else "Authorized owner portal only",
                        onClick = { onSwitchMode(AppMode.ADMIN) },
                        modifier = Modifier.testTag("switch_to_admin_button")
                    )
                }
                ProfileMenuRow(
                    icon = Icons.Filled.Translate,
                    title = if (isHindi) "भाषा बदलें (अभी: हिंदी)" else "Language (Current: English)",
                    subtitle = if (isHindi) "English में बदलने के लिए टैप करें" else "Tap to switch to हिंदी",
                    onClick = onToggleLanguage
                )
                ProfileMenuRow(
                    icon = Icons.Filled.ReceiptLong,
                    title = if (isHindi) "भुगतान इतिहास" else "Payment History",
                    subtitle = if (isHindi) "सभी भुगतान और रद्द रसीदें देखें" else "View transparent payments & receipts",
                    onClick = onOpenPaymentHistory,
                    modifier = Modifier.testTag("open_payment_history_button")
                )
                ProfileMenuRow(
                    icon = Icons.Filled.Description,
                    title = if (isHindi) "ग्राहक नियम और शर्तें" else "Customer Terms & Conditions",
                    subtitle = if (isHindi) "लागू सेवा शुल्क और नीति देखें" else "Review fee policy & marketplace terms",
                    onClick = onOpenCustomerTc,
                    modifier = Modifier.testTag("open_customer_tc_button")
                )
                ProfileMenuRow(
                    icon = Icons.Filled.SupportAgent,
                    title = if (isHindi) "मदद और सहायता" else "Help & Support",
                    subtitle = if (isHindi) "बदायूँ होमकेयर सपोर्ट से संपर्क करें" else "Call, email, and FAQs",
                    onClick = onOpenSupport
                )
            }
        }

        // Sign Out
        OutlinedButton(
            onClick = onSignOut,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusError),
            border = BorderStroke(1.dp, StatusError.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button")
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (isHindi) "लॉग आउट करें" else "Sign Out")
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun ProfileMenuRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpSupportScreen(
    settings: PlatformSettings,
    isHindi: Boolean,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isHindi) "मदद और सहायता" else "Help & Support") },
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
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isHindi) "Budaun HomeCare सहायता केंद्र" else "Budaun HomeCare Support Desk",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isHindi) "पूरे बदायूँ जिले में सुबह 8:00 से रात 8:00 बजे तक उपलब्ध।"
                        else "Serving entire Budaun district from 8:00 AM to 8:00 PM.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Button(
                onClick = {
                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${settings.supportPhone}")))
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Icon(Icons.Filled.Call, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isHindi) "कॉल करें: ${settings.supportPhone}" else "Call: ${settings.supportPhone}")
            }

            OutlinedButton(
                onClick = {
                    context.startActivity(
                        Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${settings.supportEmail}"))
                    )
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Icon(Icons.Filled.Email, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(settings.supportEmail)
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isHindi) "हमारा मार्केटप्लेस मॉडल" else "About Our Marketplace",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = if (isHindi)
                            "Budaun HomeCare ग्राहकों को स्थानीय सत्यापित सर्विस प्रोफेशनल्स से जोड़ता है। लागू शुल्क विवरण बुकिंग से पहले और नियम व शर्तों में स्पष्ट रूप से दिखाया जाता है। हम सीधे मैकेनिक नियुक्त नहीं करते।"
                        else
                            "Budaun HomeCare is a service marketplace connecting Budaun residents with independent local professionals. Applicable charge details are shown clearly in Terms & Conditions and before booking confirmation.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
