package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.cloud.UserProfile
import com.example.ui.CloudUiState
import com.example.ui.theme.SavoirExtras
import com.example.util.LocationHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.hypot

@Composable
fun AdminLocationsPane(
    state: CloudUiState<List<UserProfile>>,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCity by remember { mutableStateOf("all") }
    var selectedMapUser by remember { mutableStateOf<UserProfile?>(null) }
    val dateFmt = remember { SimpleDateFormat("dd/MM · HH:mm", Locale.FRANCE) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when (state) {
            is CloudUiState.Loading -> {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }

            is CloudUiState.Error -> {
                item {
                    Text(state.message, color = MaterialTheme.colorScheme.error)
                }
            }

            is CloudUiState.Success -> {
                val users = state.data
                val gpsUsers = users.filter { it.locationShared && it.latitude != null && it.longitude != null }
                val distinctCities = users.map { it.city.trim() }.filter { it.isNotEmpty() }.distinct().sorted()

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LocationMetricCard("GPS partagé", "${gpsUsers.size}", SavoirExtras.semantic.success, Modifier.weight(1f))
                        LocationMetricCard("Ville déclarée", "${users.size}", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                        LocationMetricCard("Villes", "${distinctCities.size}", MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                    }
                }

                // Native interactive coordinate radar map (zero API keys)
                item {
                    UserLocationsRadarCard(
                        gpsUsers = gpsUsers,
                        selectedUser = selectedMapUser,
                        onSelectUser = { selectedMapUser = it },
                        onOpenSelectedInMaps = { user ->
                            val lat = user.latitude
                            val lon = user.longitude
                            if (lat != null && lon != null) {
                                LocationHelper.openCoordinatesInMaps(
                                    context,
                                    lat,
                                    lon,
                                    user.effectiveName.ifBlank { user.city },
                                ).onFailure { onNotify("Impossible d’ouvrir l’application de carte.") }
                            }
                        },
                    )
                }

                // City filters
                if (distinctCities.isNotEmpty()) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedCity == "all",
                                    onClick = { selectedCity = "all" },
                                    label = { Text("Toutes villes") },
                                )
                            }
                            items(distinctCities) { city ->
                                FilterChip(
                                    selected = selectedCity == city,
                                    onClick = { selectedCity = city },
                                    label = { Text(city) },
                                )
                            }
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Rechercher nom, ville, quartier…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Effacer")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_locations_search_input"),
                    )
                }

                val q = searchQuery.trim()
                val filtered = users.filter { u ->
                    val matchesCity = selectedCity == "all" || u.city.equals(selectedCity, ignoreCase = true)
                    val matchesSearch = q.isEmpty() ||
                        u.effectiveName.contains(q, ignoreCase = true) ||
                        u.city.contains(q, ignoreCase = true) ||
                        u.neighborhood.contains(q, ignoreCase = true) ||
                        (u.locationLabel?.contains(q, ignoreCase = true) == true)
                    matchesCity && matchesSearch
                }.sortedByDescending { it.locationShared && it.latitude != null }

                // Zones summary grouped by city
                val groupedByCity = filtered.groupBy { it.city.ifBlank { "Non renseignée" } }
                    .entries.sortedByDescending { it.value.size }
                if (groupedByCity.isNotEmpty()) {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Répartition par zone", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                groupedByCity.take(6).forEach { (city, members) ->
                                    val gpsCount = members.count { it.locationShared && it.latitude != null }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("$city (${members.size})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            val neighborhoods = members.map { it.neighborhood.trim() }.filter { it.isNotEmpty() }.distinct().take(4).joinToString(", ")
                                            if (neighborhoods.isNotEmpty()) {
                                                Text(
                                                    "$neighborhoods · $gpsCount GPS",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                LocationHelper.openCityInMaps(context, city, "")
                                                    .onFailure { onNotify("Impossible d’ouvrir la carte.") }
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        ) {
                                            Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Zone")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        Text(
                            "Aucun utilisateur ne correspond à cette zone.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(filtered, key = { "loc_" + it.id.ifBlank { it.userId } }) { user ->
                        UserLocationDetailCard(
                            user = user,
                            dateFmt = dateFmt,
                            onOpenGps = { lat, lon ->
                                LocationHelper.openCoordinatesInMaps(context, lat, lon, user.effectiveName)
                                    .onFailure { onNotify("Impossible d’ouvrir la carte.") }
                            },
                            onOpenCity = {
                                LocationHelper.openCityInMaps(context, user.city, user.neighborhood)
                                    .onFailure { onNotify("Impossible d’ouvrir la carte.") }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LocationMetricCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = accent)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun UserLocationsRadarCard(
    gpsUsers: List<UserProfile>,
    selectedUser: UserProfile?,
    onSelectUser: (UserProfile?) -> Unit,
    onOpenSelectedInMaps: (UserProfile) -> Unit,
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val bgColor = MaterialTheme.colorScheme.surfaceContainerLow

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.GpsFixed, contentDescription = null, tint = primaryColor, modifier = Modifier.size(18.dp))
                Text("Aperçu géographique (positions consenties)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }

            if (gpsUsers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(bgColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.LocationOff, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "Aucune position GPS partagée pour l’instant.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                val minLat = gpsUsers.minOf { it.latitude ?: 0.0 }
                val maxLat = gpsUsers.maxOf { it.latitude ?: 0.0 }
                val minLon = gpsUsers.minOf { it.longitude ?: 0.0 }
                val maxLon = gpsUsers.maxOf { it.longitude ?: 0.0 }
                val latSpan = (maxLat - minLat).coerceAtLeast(0.05)
                val lonSpan = (maxLon - minLon).coerceAtLeast(0.05)

                val pointsHolder = remember(gpsUsers) { mutableListOf<Pair<UserProfile, Offset>>() }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(bgColor)
                        .pointerInput(gpsUsers) {
                            detectTapGestures { tap ->
                                val hit = pointsHolder.minByOrNull { (_, pos) ->
                                    hypot(tap.x - pos.x, tap.y - pos.y)
                                }
                                if (hit != null && hypot(tap.x - hit.second.x, tap.y - hit.second.y) <= 64f) {
                                    onSelectUser(hit.first)
                                }
                            }
                        },
                ) {
                    val pad = 28f
                    val drawW = (size.width - pad * 2).coerceAtLeast(1f)
                    val drawH = (size.height - pad * 2).coerceAtLeast(1f)
                    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)

                    // Subtle coordinate grid
                    for (i in 0..3) {
                        val y = pad + (drawH / 3f) * i
                        drawLine(gridColor, Offset(pad, y), Offset(size.width - pad, y), strokeWidth = 1.5f, pathEffect = dash)
                        val x = pad + (drawW / 3f) * i
                        drawLine(gridColor, Offset(x, pad), Offset(x, size.height - pad), strokeWidth = 1.5f, pathEffect = dash)
                    }

                    pointsHolder.clear()
                    gpsUsers.forEach { u ->
                        val lat = u.latitude ?: 0.0
                        val lon = u.longitude ?: 0.0
                        val nx = if (gpsUsers.size == 1) 0.5f else ((lon - minLon) / lonSpan).toFloat()
                        val ny = if (gpsUsers.size == 1) 0.5f else (1f - ((lat - minLat) / latSpan).toFloat())
                        val px = pad + nx * drawW
                        val py = pad + ny * drawH
                        val pos = Offset(px, py)
                        pointsHolder.add(u to pos)
                        val isSel = selectedUser?.userId == u.userId && selectedUser.userId.isNotBlank()
                        drawCircle(
                            color = (if (isSel) secondaryColor else primaryColor).copy(alpha = 0.22f),
                            radius = if (isSel) 26f else 18f,
                            center = pos,
                        )
                        drawCircle(
                            color = if (isSel) secondaryColor else primaryColor,
                            radius = if (isSel) 11f else 8f,
                            center = pos,
                        )
                    }
                }

                Text(
                    "Touchez un point pour voir le participant et ouvrir sa position sur une carte.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                selectedUser?.let { sel ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sel.effectiveName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    sel.locationLabel?.takeIf { it.isNotBlank() } ?: "${sel.city}, ${sel.neighborhood}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            OutlinedButton(
                                onClick = { onOpenSelectedInMaps(sel) },
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Carte")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UserLocationDetailCard(
    user: UserProfile,
    dateFmt: SimpleDateFormat,
    onOpenGps: (Double, Double) -> Unit,
    onOpenCity: () -> Unit,
) {
    val hasGps = user.locationShared && user.latitude != null && user.longitude != null
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = if (hasGps) Icons.Rounded.LocationOn else Icons.Rounded.LocationCity,
                        contentDescription = null,
                        tint = if (hasGps) SavoirExtras.semantic.success else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(user.effectiveName.ifBlank { "Participant" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (hasGps) SavoirExtras.semantic.successContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Text(
                        text = if (hasGps) "GPS partagé" else "Ville déclarée",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasGps) SavoirExtras.semantic.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }

            Text(
                text = "Adresse déclarée : ${user.city}, quartier ${user.neighborhood}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            if (hasGps) {
                val lat = user.latitude ?: 0.0
                val lon = user.longitude ?: 0.0
                val coords = String.format(Locale.US, "%.4f, %.4f", lat, lon)
                val whenText = user.locationUpdatedAtMillis?.takeIf { it > 0L }?.let { dateFmt.format(Date(it)) }
                Text(
                    text = buildString {
                        append("Position approximative : $coords")
                        if (!user.locationLabel.isNullOrBlank()) append(" (${user.locationLabel})")
                        if (whenText != null) append(" · $whenText")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = SavoirExtras.semantic.success,
                )
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (hasGps && user.latitude != null && user.longitude != null) {
                    OutlinedButton(
                        onClick = { onOpenGps(user.latitude, user.longitude) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("admin_open_gps_${user.userId}"),
                    ) {
                        Icon(Icons.Rounded.GpsFixed, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ouvrir sur la carte")
                    }
                }
                OutlinedButton(
                    onClick = onOpenCity,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Voir la ville")
                }
            }
        }
    }
}
