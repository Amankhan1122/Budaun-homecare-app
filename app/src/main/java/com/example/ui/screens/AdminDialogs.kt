package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.Booking
import com.example.data.BookingStatus
import com.example.data.OfferBanner
import com.example.data.PartnerProfile
import com.example.data.ServiceCategory
import com.example.data.ServiceItem

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminServiceEditorDialog(
    initial: ServiceItem?,
    categories: List<ServiceCategory>,
    isHindi: Boolean,
    onDismiss: () -> Unit,
    onSave: (ServiceItem) -> Unit
) {
    var categoryId by remember { mutableStateOf(initial?.categoryId ?: categories.firstOrNull()?.id ?: "car_mechanic") }
    var titleHi by remember { mutableStateOf(initial?.titleHi.orEmpty()) }
    var titleEn by remember { mutableStateOf(initial?.titleEn.orEmpty()) }
    var descHi by remember { mutableStateOf(initial?.descriptionHi.orEmpty()) }
    var descEn by remember { mutableStateOf(initial?.descriptionEn.orEmpty()) }
    var price by remember { mutableStateOf(initial?.basePrice?.toInt()?.toString() ?: "499") }
    var discount by remember { mutableStateOf(initial?.discountPercent?.toInt()?.toString() ?: "0") }
    var duration by remember { mutableStateOf(initial?.durationLabel ?: "45-60 min") }
    var popular by remember { mutableStateOf(initial?.popular ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initial == null) (if (isHindi) "नई सेवा जोड़ें" else "Add New Service")
                else (if (isHindi) "सेवा संपादित करें" else "Edit Service")
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(if (isHindi) "श्रेणी" else "Category", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = categoryId == cat.id,
                            onClick = { categoryId = cat.id },
                            label = { Text(cat.displayName(isHindi), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(value = titleHi, onValueChange = { titleHi = it }, label = { Text("शीर्षक (हिंदी) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = titleEn, onValueChange = { titleEn = it }, label = { Text("Title (English) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = descHi, onValueChange = { descHi = it }, label = { Text("विवरण (हिंदी)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = descEn, onValueChange = { descEn = it }, label = { Text("Description (English)") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it.filter(Char::isDigit) },
                        label = { Text("Price (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = discount,
                        onValueChange = { discount = it.filter(Char::isDigit) },
                        label = { Text("Disc %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(value = duration, onValueChange = { duration = it }, label = { Text("Duration") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = popular, onCheckedChange = { popular = it })
                    Text(if (isHindi) "लोकप्रिय सेवा" else "Mark as Popular")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val item = ServiceItem(
                        id = initial?.id.orEmpty(),
                        categoryId = categoryId,
                        titleHi = titleHi.ifBlank { titleEn },
                        titleEn = titleEn.ifBlank { titleHi },
                        descriptionHi = descHi.ifBlank { descEn },
                        descriptionEn = descEn.ifBlank { descHi },
                        basePrice = price.toDoubleOrNull() ?: 0.0,
                        discountPercent = (discount.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 90.0),
                        durationLabel = duration.ifBlank { "45 min" },
                        popular = popular,
                        active = true
                    )
                    onSave(item)
                },
                enabled = titleHi.isNotBlank() || titleEn.isNotBlank()
            ) {
                Text(if (isHindi) "सुरक्षित करें" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isHindi) "रद्द करें" else "Cancel") }
        }
    )
}

@Composable
fun AdminOfferEditorDialog(
    initial: OfferBanner?,
    isHindi: Boolean,
    onDismiss: () -> Unit,
    onSave: (OfferBanner) -> Unit
) {
    var titleHi by remember { mutableStateOf(initial?.titleHi.orEmpty()) }
    var titleEn by remember { mutableStateOf(initial?.titleEn.orEmpty()) }
    var subHi by remember { mutableStateOf(initial?.subtitleHi.orEmpty()) }
    var subEn by remember { mutableStateOf(initial?.subtitleEn.orEmpty()) }
    var coupon by remember { mutableStateOf(initial?.couponCode.orEmpty()) }
    var discount by remember { mutableStateOf(initial?.discountPercent?.toInt()?.toString() ?: "10") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isHindi) "ऑफर / कूपन प्रबंधित करें" else "Manage Offer / Coupon") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = titleHi, onValueChange = { titleHi = it }, label = { Text("शीर्षक (हिंदी) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = titleEn, onValueChange = { titleEn = it }, label = { Text("Title (English) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subHi, onValueChange = { subHi = it }, label = { Text("उप-शीर्षक (हिंदी)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subEn, onValueChange = { subEn = it }, label = { Text("Subtitle (English)") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = coupon, onValueChange = { coupon = it.uppercase() }, label = { Text("Coupon Code") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(
                        value = discount,
                        onValueChange = { discount = it.filter(Char::isDigit) },
                        label = { Text("Disc %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        OfferBanner(
                            id = initial?.id.orEmpty(),
                            titleHi = titleHi.ifBlank { titleEn },
                            titleEn = titleEn.ifBlank { titleHi },
                            subtitleHi = subHi,
                            subtitleEn = subEn,
                            couponCode = coupon.trim().uppercase(),
                            discountPercent = (discount.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 90.0),
                            active = true
                        )
                    )
                },
                enabled = titleHi.isNotBlank() || titleEn.isNotBlank()
            ) {
                Text(if (isHindi) "सुरक्षित करें" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isHindi) "रद्द करें" else "Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminManageBookingDialog(
    booking: Booking,
    approvedPartners: List<PartnerProfile>,
    isHindi: Boolean,
    onDismiss: () -> Unit,
    onAssignPartner: (PartnerProfile) -> Unit,
    onChangeStatus: (BookingStatus) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${booking.serviceTitle(isHindi)} (#${booking.id.take(6).uppercase()})") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (isHindi) "स्टेटस बदलें" else "Change Booking Status", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    BookingStatus.entries.forEach { st ->
                        FilterChip(
                            selected = booking.statusEnum == st,
                            onClick = { onChangeStatus(st); onDismiss() },
                            label = { Text(st.label(isHindi), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Text(if (isHindi) "स्वीकृत पार्टनर नियुक्त करें" else "Assign Approved Partner", style = MaterialTheme.typography.titleSmall)
                if (approvedPartners.isEmpty()) {
                    Text(
                        if (isHindi) "अभी कोई स्वीकृत पार्टनर उपलब्ध नहीं है।" else "No approved partners available yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    approvedPartners.forEach { p ->
                        TextButton(
                            onClick = { onAssignPartner(p); onDismiss() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("${p.fullName} (${p.serviceArea})")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(if (isHindi) "बंद करें" else "Close") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminCategoryEditorDialog(
    initial: ServiceCategory?,
    isHindi: Boolean,
    onDismiss: () -> Unit,
    onSave: (ServiceCategory) -> Unit
) {
    var catId by remember { mutableStateOf(initial?.id.orEmpty()) }
    var nameHi by remember { mutableStateOf(initial?.nameHi.orEmpty()) }
    var nameEn by remember { mutableStateOf(initial?.nameEn.orEmpty()) }
    var iconKey by remember { mutableStateOf(initial?.iconKey ?: "home_repair_service") }
    var sortOrder by remember { mutableStateOf(initial?.sortOrder?.toString() ?: "15") }
    var active by remember { mutableStateOf(initial?.active ?: true) }
    val iconChoices = listOf(
        "car_repair", "ac_unit", "auto_awesome", "local_car_wash", "battery_charging",
        "two_wheeler", "plumbing", "electrical_services", "cleaning_services", "water_drop",
        "kitchen", "local_laundry_service", "home_repair_service"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initial == null) (if (isHindi) "नई श्रेणी जोड़ें" else "Add Category")
                else (if (isHindi) "श्रेणी संपादित करें" else "Edit Category")
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (initial == null) {
                    OutlinedTextField(
                        value = catId,
                        onValueChange = { catId = it.lowercase().filter { c -> c.isLetterOrDigit() || c == '_' } },
                        label = { Text("Category ID (e.g. solar_repair)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(value = nameHi, onValueChange = { nameHi = it }, label = { Text("नाम (हिंदी) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text("Name (English) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = sortOrder,
                    onValueChange = { sortOrder = it.filter(Char::isDigit).take(3) },
                    label = { Text("Sort Order") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(if (isHindi) "आइकन चुनें" else "Icon", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    iconChoices.forEach { key ->
                        FilterChip(
                            selected = iconKey == key,
                            onClick = { iconKey = key },
                            label = { Text(key.replace("_", " "), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = active, onCheckedChange = { active = it })
                    Text(if (isHindi) "सक्रिय (दिखाएँ)" else "Active (Enabled)")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val resolvedId = if (initial != null) initial.id
                    else catId.ifBlank { nameEn.lowercase().replace(Regex("[^a-z0-9]+"), "_") }
                    onSave(
                        ServiceCategory(
                            id = resolvedId,
                            nameHi = nameHi.ifBlank { nameEn },
                            nameEn = nameEn.ifBlank { nameHi },
                            iconKey = iconKey,
                            sortOrder = sortOrder.toLongOrNull() ?: 15L,
                            active = active
                        )
                    )
                },
                enabled = nameHi.isNotBlank() || nameEn.isNotBlank()
            ) {
                Text(if (isHindi) "सुरक्षित करें" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isHindi) "रद्द करें" else "Cancel") }
        }
    )
}

