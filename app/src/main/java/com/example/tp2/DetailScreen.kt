package com.example.tp2

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tp2.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    viewModel: VeloViewModel,
    stationIndex: Int,
    onBack: () -> Unit
) {
    val stations by viewModel.stations.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val context = LocalContext.current

    if (stationIndex < 0 || stationIndex >= stations.size) {
        onBack(); return
    }

    val station = stations[stationIndex].fields
    val estConnectee = station.etat == "CONNECTEE"
    val isFav = favorites.contains(station.nom)
    val total = station.nbvelos + station.nbplaces

    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour", tint = Burgundy)
                    }
                },
                actions = {
                    Text("VeloLib BDX", fontWeight = FontWeight.Bold, color = Burgundy)
                    Spacer(Modifier.width(8.dp))
                    IconButton(onClick = { viewModel.toggleFavorite(context, station.nom) }) {
                        Icon(
                            if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            "Favori",
                            tint = Burgundy
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(SurfaceLight)
        ) {
            // Header gradient banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Burgundy, BurgundyLight)
                        )
                    ),
                contentAlignment = Alignment.BottomStart
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        station.nom,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Statut chip
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Statut", style = MaterialTheme.typography.labelLarge, color = StatusGrey)
                    Spacer(Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (estConnectee) StatusGreen.copy(0.15f) else StatusRed.copy(0.15f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            station.etat,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (estConnectee) StatusGreen else StatusRed
                        )
                    }
                }

                // Velos card
                StatCard(
                    label = "VELOS DISPONIBLES",
                    value = station.nbvelos,
                    total = total,
                    color = if (station.nbvelos > 0) StatusGreen else StatusRed,
                    icon = Icons.AutoMirrored.Filled.DirectionsBike,
                    emptyText = if (station.nbvelos == 0) "Aucun velo disponible" else null
                )

                // Places card
                StatCard(
                    label = "PLACES LIBRES",
                    value = station.nbplaces,
                    total = total,
                    color = if (station.nbplaces > 0) Burgundy else StatusOrange,
                    icon = Icons.Default.LocalParking,
                    emptyText = if (station.nbplaces == 0) "Station complete" else null
                )

                Spacer(Modifier.weight(1f))

                // Retour button
                Button(
                    onClick = onBack,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Burgundy)
                ) {
                    Text("Retour a la liste", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    label: String,
    value: Int,
    total: Int,
    color: Color,
    icon: ImageVector,
    emptyText: String? = null
) {
    val progress = if (total > 0) value.toFloat() / total else 0f

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = StatusGrey)
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    "$value",
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
                Text(
                    " / $total",
                    fontSize = 16.sp,
                    color = StatusGrey,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                color = color,
                trackColor = color.copy(alpha = 0.12f)
            )
            if (emptyText != null) {
                Spacer(Modifier.height(4.dp))
                Text(emptyText, fontSize = 12.sp, color = StatusRed)
            }
        }
    }
}
