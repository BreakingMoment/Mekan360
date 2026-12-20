package com.mekan360.app.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mekan360.app.model.AppCurrency
import com.mekan360.app.model.Listing
import com.mekan360.app.model.formatListingPrice
import com.mekan360.app.ui.components.LocalUriImage
import com.mekan360.app.ui.theme.*

private enum class ArchiveFilter(val label: String) {
    ALL("Tümü"),
    SOLD("Satıldı"),
    RENTED("Kiralandı")
}

@Composable
fun ArchivedListingsScreen(
    archivedListings: List<Listing>,
    currency: AppCurrency = AppCurrency.TRY,
    onBackClick: () -> Unit,
    onListingClick: (Listing) -> Unit
) {
    var selectedFilter by remember { mutableStateOf(ArchiveFilter.ALL) }

    val filtered = remember(archivedListings, selectedFilter) {
        when (selectedFilter) {
            ArchiveFilter.ALL -> archivedListings
            ArchiveFilter.SOLD -> archivedListings.filter { it.statusLabel == "Satıldı" }
            ArchiveFilter.RENTED -> archivedListings.filter { it.statusLabel == "Kiralandı" }
        }
    }

    Scaffold(
        containerColor = SurfaceMuted,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BackGroundWhite)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "← Geri",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextMuted,
                        modifier = Modifier
                            .clickable { onBackClick() }
                            .padding(vertical = 4.dp)
                    )

                    Text(
                        text = "Geçmiş İlanlarım",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextMain
                    )

                    Surface(
                        color = BrandTerracotta.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "Arşiv",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BrandTerracotta,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ArchiveFilter.entries.forEach { filter ->
                        val isSelected = selectedFilter == filter
                        Surface(
                            onClick = { selectedFilter = filter },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) BrandInk else BackGroundWhite,
                            border = if (isSelected) null else BorderStroke(1.dp, BorderSubtle)
                        ) {
                            Text(
                                text = filter.label,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isSelected) Color.White else TextMain,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(BorderSubtle)
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    Surface(
                        color = BackGroundWhite,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 40.dp, horizontal = 24.dp)
                        ) {
                            Text(
                                text = "Henüz geçmiş ilanınız yok.",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextMain
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Satıldı veya Kiralandı olarak işaretlediğiniz ilanlar burada arşivlenir.",
                                fontSize = 13.sp,
                                color = TextMuted
                            )
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { listing ->
                    Surface(
                        onClick = { onListingClick(listing) },
                        color = BackGroundWhite,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(156.dp)
                                    .background(Color(listing.coverTintHex))
                            ) {
                                if (listing.photoUris.isNotEmpty()) {
                                    LocalUriImage(
                                        uriString = listing.photoUris.first(),
                                        contentDescription = listing.title,
                                        modifier = Modifier.fillMaxSize(),
                                        placeholderColor = Color(listing.coverTintHex)
                                    )
                                }

                                Surface(
                                    color = BrandTerracotta,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = listing.statusLabel,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = formatListingPrice(listing.priceValue, listing.type, currency),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextMain
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = listing.title,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextMain,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${listing.district}, ${listing.city}  ·  ${listing.rooms}  ·  ${listing.areaSqm} m²",
                                    fontSize = 13.sp,
                                    color = TextMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
