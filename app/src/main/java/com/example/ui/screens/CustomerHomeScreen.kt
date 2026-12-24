package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.OfferBanner
import com.example.data.PlatformSettings
import com.example.data.ServiceCategory
import com.example.data.ServiceItem

@Composable
fun CustomerHomeScreen(
    isHindi: Boolean,
    categories: List<ServiceCategory>,
    services: List<ServiceItem>,
    offers: List<OfferBanner>,
    settings: PlatformSettings,
    onToggleLanguage: () -> Unit,
    unreadNotifications: Int = 0,
    onOpenNotifications: (() -> Unit)? = null,
    onSelectService: (ServiceItem) -> Unit,
    onOpenSupport: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }

    val activeCategories = remember(categories) { categories.filter { it.active } }
    val activeOffers = remember(offers) { offers.filter { it.active } }
    val categoryMap = remember(categories) { categories.associateBy { it.id } }

    val filteredServices by remember(services, searchQuery, selectedCategoryId) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            services.filter { svc ->
                svc.active &&
                    (selectedCategoryId == null || svc.categoryId == selectedCategoryId) &&
                    (q.isEmpty() ||
                        svc.titleHi.lowercase().contains(q) ||
                        svc.titleEn.lowercase().contains(q) ||
                        svc.descriptionHi.lowercase().contains(q) ||
                        svc.descriptionEn.lowercase().contains(q))
            }
        }
    }

    val popularServices by remember(services) {
        derivedStateOf { services.filter { it.active && it.popular }.take(6) }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Brand Bar
        item {
            BudaunBrandBar(
                isHindi = isHindi,
                subtitle = if (isHindi) "बदायूँ, उत्तर प्रदेश" else "Budaun, Uttar Pradesh",
                onToggleLanguage = onToggleLanguage,
                unreadNotifications = unreadNotifications,
                onOpenNotifications = onOpenNotifications
            )
        }

        // Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = if (isHindi) "कार मैकेनिक, प्लंबर, RO, सफाई खोजें..."
                        else "Search car mechanic, plumber, RO, cleaning...",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = if (isHindi) "खोजें" else "Search",
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = if (isHindi) "साफ करें" else "Clear"
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("home_search_input")
            )
        }

        // Hero Banner
        if (searchQuery.isBlank() && selectedCategoryId == null) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(168.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_budaun),
                            contentDescription = "Budaun HomeCare technician banner",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xFF064E4A).copy(alpha = 0.90f),
                                            Color(0xFF0A6B66).copy(alpha = 0.62f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .fillMaxWidth(0.68f)
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiary,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = if (isHindi) "₹0 ग्राहक शुल्क • डोरस्टेप सेवा"
                                    else "₹0 Customer Fee • Doorstep",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = if (isHindi) "घर पर भरोसेमंद\nहोम व कार सेवा"
                                else "Doorstep Home &\nCar Care in Budaun",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = null,
                                    tint = Color(0xFF99F6E4),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isHindi) "सत्यापित लोकल पार्टनर" else "Verified local pros",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFE6FFFA)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Offers & Announcements Carousel
        if (activeOffers.isNotEmpty() && searchQuery.isBlank() && selectedCategoryId == null) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isHindi) "ऑफर और घोषणाएं" else "Offers & Announcements",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(activeOffers, key = { it.id }) { offer ->
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                modifier = Modifier.width(276.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.tertiaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.LocalOffer,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isHindi) offer.titleHi else offer.titleEn,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isHindi) offer.subtitleHi else offer.subtitleEn,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (offer.couponCode.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = if (isHindi) "कोड: ${offer.couponCode} (${offer.discountPercent.toInt()}% छूट)"
                                                else "Code: ${offer.couponCode} (${offer.discountPercent.toInt()}% OFF)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 12 Service Categories Grid
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isHindi) "सेवा श्रेणियाँ (${activeCategories.size})"
                        else "Service Categories (${activeCategories.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (selectedCategoryId != null) {
                        TextButton(onClick = { selectedCategoryId = null }) {
                            Text(if (isHindi) "सभी देखें" else "Show All")
                        }
                    }
                }

                // 3-column adaptive grid inside LazyColumn
                val rows = activeCategories.chunked(3)
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { category ->
                            val selected = selectedCategoryId == category.id
                            CategoryTile(
                                category = category,
                                isHindi = isHindi,
                                selected = selected,
                                onClick = {
                                    selectedCategoryId = if (selected) null else category.id
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(3 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Quick Popular Filter Chips when browsing
        if (selectedCategoryId != null) {
            item {
                val catName = categoryMap[selectedCategoryId]?.displayName(isHindi) ?: ""
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = true,
                        onClick = { selectedCategoryId = null },
                        label = { Text(catName) },
                        trailingIcon = {
                            Icon(Icons.Filled.Close, contentDescription = "Clear filter", modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }
        }

        // Popular Services Section Header
        item {
            Text(
                text = when {
                    searchQuery.isNotBlank() ->
                        if (isHindi) "खोज परिणाम (${filteredServices.size})" else "Search Results (${filteredServices.size})"
                    selectedCategoryId != null ->
                        if (isHindi) "उपलब्ध सेवाएं (${filteredServices.size})" else "Available Services (${filteredServices.size})"
                    else ->
                        if (isHindi) "लोकप्रिय सेवाएं" else "Popular Services"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        val displayedList = if (searchQuery.isBlank() && selectedCategoryId == null) {
            popularServices.ifEmpty { filteredServices }
        } else {
            filteredServices
        }

        if (displayedList.isEmpty()) {
            item {
                EmptyStateView(
                    title = if (isHindi) "कोई सेवा नहीं मिली" else "No services found",
                    subtitle = if (isHindi) "कृपया अलग शब्द खोजें या सभी श्रेणियाँ देखें।"
                    else "Try a different search term or clear your category filter."
                )
            }
        } else {
            items(displayedList, key = { it.id }) { service ->
                val iconKey = categoryMap[service.categoryId]?.iconKey ?: "build"
                ServiceCard(
                    service = service,
                    isHindi = isHindi,
                    categoryIconKey = iconKey,
                    onBookClick = { onSelectService(service) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        // Show all other services below Popular when unfiltered
        if (searchQuery.isBlank() && selectedCategoryId == null && filteredServices.size > displayedList.size) {
            item {
                Text(
                    text = if (isHindi) "अन्य सभी सेवाएं" else "All Services",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            val rest = filteredServices.filterNot { svc -> displayedList.any { it.id == svc.id } }
            items(rest, key = { "all_${it.id}" }) { service ->
                val iconKey = categoryMap[service.categoryId]?.iconKey ?: "build"
                ServiceCard(
                    service = service,
                    isHindi = isHindi,
                    categoryIconKey = iconKey,
                    onBookClick = { onSelectService(service) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        // Help & Support CTA
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable(onClick = onOpenSupport)
                    .testTag("home_support_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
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
                            text = if (isHindi) "मदद और सहायता चाहिए?" else "Need Help & Support?",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = if (isHindi) "बुकिंग या भुगतान सहायता के लिए हमसे संपर्क करें।"
                            else "Contact our Budaun support desk for bookings or payments.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryTile(
    category: ServiceCategory,
    isHindi: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(98.dp)
            .testTag("category_tile_${category.id}"),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.secondaryContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIconFor(category.iconKey),
                    contentDescription = category.displayName(isHindi),
                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = category.displayName(isHindi),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
