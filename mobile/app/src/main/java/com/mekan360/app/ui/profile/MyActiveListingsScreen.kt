package com.mekan360.app.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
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

@Composable
fun MyActiveListingsScreen(
    listings: List<Listing>,
    currency: AppCurrency = AppCurrency.TRY,
    onBackClick: () -> Unit,
    onAddListingClick: () -> Unit,
    onListingClick: (Listing) -> Unit
) {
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
                        text = "Aktif İlanlarım (${listings.size})",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextMain
                    )

                    Surface(
                        onClick = onAddListingClick,
                        color = BrandInk,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "+ Ekle",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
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
            if (listings.isEmpty()) {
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
                                text = "Henüz yayında olan ilanınız yok.",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextMain
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Sağ üstteki \"+ Ekle\" butonuyla ilk ilanınızı yayınlayabilirsiniz.",
                                fontSize = 13.sp,
                                color = TextMuted
                            )
                        }
                    }
                }
            } else {
                items(listings, key = { it.id }) { listing ->
                    val locationText = listOf(listing.neighborhood, listing.district, listing.city)
                        .filter { it.isNotBlank() }
                        .joinToString(", ")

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
                                    color = BrandInk,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = listing.type.label,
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
                                    text = "$locationText  ·  ${listing.rooms}  ·  ${listing.areaSqm} m²",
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
