package com.example.tp2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.tp2.ui.theme.*
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import org.osmdroid.config.Configuration

@OptIn(ExperimentalMaterial3Api::class)
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        Configuration.getInstance().load(
            applicationContext,
            androidx.preference.PreferenceManager.getDefaultSharedPreferences(applicationContext)
        )
        Configuration.getInstance().userAgentValue = packageName

        setContent {
            VeloLibTheme {
                val navController = rememberNavController()
                val viewModel: VeloViewModel = viewModel()
                val context = LocalContext.current

                LaunchedEffect(Unit) { viewModel.loadFavorites(context) }

                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route
                val bottomItems = listOf(BottomNavItem.Liste, BottomNavItem.Carte)

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    topBar = {
                        if (currentRoute in bottomItems.map { it.route }) {
                            CenterAlignedTopAppBar(
                                title = {
                                    Text(
                                        "VeloLib BDX",
                                        fontWeight = FontWeight.Bold,
                                        color = Burgundy
                                    )
                                },
                                actions = {
                                    IconButton(onClick = { viewModel.loadData() }) {
                                        Icon(Icons.Default.Refresh, "Rafraichir", tint = Burgundy)
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = Color.White
                                )
                            )
                        }
                    },
                    bottomBar = {
                        if (currentRoute in bottomItems.map { it.route }) {
                            NavigationBar(
                                containerColor = Color.White,
                                tonalElevation = 8.dp
                            ) {
                                bottomItems.forEach { item ->
                                    NavigationBarItem(
                                        selected = currentRoute == item.route,
                                        onClick = {
                                            navController.navigate(item.route) {
                                                popUpTo(Routes.HOME) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            if (currentRoute == item.route) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(Burgundy)
                                                        .padding(horizontal = 16.dp, vertical = 6.dp)
                                                ) {
                                                    Icon(item.icon, item.label, tint = Color.White)
                                                }
                                            } else {
                                                Icon(item.icon, item.label, tint = StatusGrey)
                                            }
                                        },
                                        label = {
                                            Text(
                                                item.label,
                                                color = if (currentRoute == item.route) Burgundy else StatusGrey,
                                                fontWeight = if (currentRoute == item.route) FontWeight.Bold else FontWeight.Normal,
                                                fontSize = 11.sp
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            indicatorColor = Color.Transparent
                                        )
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME,
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable(Routes.HOME) {
                            HomeScreen(
                                viewModel = viewModel,
                                onStationClick = { record ->
                                    val index = viewModel.stations.value.indexOf(record)
                                    navController.navigate(Routes.detail(index))
                                }
                            )
                        }
                        composable(Routes.MAP) {
                            MapScreen(
                                viewModel = viewModel,
                                onMarkerClick = { record ->
                                    val index = viewModel.stations.value.indexOf(record)
                                    navController.navigate(Routes.detail(index))
                                }
                            )
                        }
                        composable(Routes.DETAIL) { backStackEntry ->
                            val id = backStackEntry.arguments
                                ?.getString("stationId")?.toInt() ?: 0
                            DetailScreen(
                                viewModel = viewModel,
                                stationIndex = id,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}

// --- HOME SCREEN ---

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    viewModel: VeloViewModel = viewModel(),
    onStationClick: (V3Record) -> Unit = {}
) {
    val stations by viewModel.stations.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val messageStatus by viewModel.messageStatus.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val sortByDistance by viewModel.sortByDistance.collectAsStateWithLifecycle()
    val userLocation by viewModel.userLocation.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val locationPermission = rememberPermissionState(
        android.Manifest.permission.ACCESS_FINE_LOCATION
    )

    val stationsFiltrees = stations
        .filter { it.fields.nom.contains(searchQuery, ignoreCase = true) }
        .let { liste ->
            val loc = userLocation
            if (sortByDistance && loc != null) {
                liste.sortedBy { viewModel.distanceKm(it.fields, loc.latitude, loc.longitude) }
            } else liste
        }
        .sortedByDescending { favorites.contains(it.fields.nom) }

    Column(modifier = modifier.fillMaxSize().background(SurfaceLight)) {
        // Search bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { viewModel.onSearchQueryChange(it) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            placeholder = { Text("Rechercher une station...", color = StatusGrey) },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = StatusGrey) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = Color.White,
                focusedContainerColor = Color.White,
                unfocusedBorderColor = Color(0xFFE0E0E0),
                focusedBorderColor = Burgundy
            )
        )

        // Chip "Pres de moi"
        Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)) {
            FilterChip(
                selected = sortByDistance,
                onClick = {
                    if (locationPermission.status.isGranted) {
                        if (sortByDistance) viewModel.toggleSortByDistance()
                        else viewModel.fetchUserLocation(context)
                    } else locationPermission.launchPermissionRequest()
                },
                label = { Text("Pres de moi", fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Default.LocationOn, null, Modifier.size(14.dp)) },
                shape = RoundedCornerShape(20.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Burgundy,
                    selectedLabelColor = Color.White,
                    selectedLeadingIconColor = Color.White
                )
            )
        }

        // Status
        Text(
            text = if (searchQuery.isEmpty()) messageStatus
            else "${stationsFiltrees.size} resultat(s)",
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = StatusGrey
        )

        // List
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(stationsFiltrees) { record ->
                val loc = userLocation
                val dist = if (loc != null)
                    viewModel.distanceKm(record.fields, loc.latitude, loc.longitude)
                else null
                val isFav = favorites.contains(record.fields.nom)

                StationCard(
                    nom = record.fields.nom,
                    velos = record.fields.nbvelos,
                    places = record.fields.nbplaces,
                    etat = record.fields.etat,
                    distanceKm = dist,
                    isFavorite = isFav,
                    onFavoriteClick = { viewModel.toggleFavorite(context, record.fields.nom) },
                    onClick = { onStationClick(record) }
                )
            }
        }
    }
}

// --- STATION CARD ---

@Composable
fun StationCard(
    nom: String, velos: Int, places: Int, etat: String,
    distanceKm: Float? = null,
    isFavorite: Boolean = false,
    onFavoriteClick: () -> Unit = {},
    onClick: () -> Unit = {}
) {
    val estDeconnectee = etat != "CONNECTEE"
    val accentColor = when {
        estDeconnectee -> StatusGrey
        velos == 0 -> StatusRed
        else -> StatusGreen
    }
    val statusLabel = when {
        estDeconnectee -> "HORS SERVICE"
        places == 0 -> "COMPLET"
        else -> "DISPONIBLE"
    }
    val statusColor = when {
        estDeconnectee -> StatusGrey
        places == 0 -> StatusOrange
        else -> StatusGreen
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            // Left accent bar
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(accentColor)
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: name + status + distance
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = nom,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (estDeconnectee) StatusGrey else Color.Black
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(statusColor.copy(alpha = 0.15f))
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            Text(
                                statusLabel,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = statusColor
                            )
                        }
                        if (distanceKm != null) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (distanceKm < 1f) "${(distanceKm * 1000).toInt()} m"
                                else "${String.format("%.1f", distanceKm)} km",
                                fontSize = 11.sp,
                                color = StatusGrey
                            )
                        }
                    }
                }

                // Right: velos + places
                Column(horizontalAlignment = Alignment.End) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            "$velos",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (velos > 0) StatusGreen else StatusRed
                        )
                        Spacer(Modifier.width(3.dp))
                        Text("VELOS", fontSize = 8.sp, color = StatusGrey,
                            modifier = Modifier.padding(bottom = 3.dp))
                    }
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            "$places",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.DarkGray
                        )
                        Spacer(Modifier.width(3.dp))
                        Text("PLACES", fontSize = 8.sp, color = StatusGrey,
                            modifier = Modifier.padding(bottom = 2.dp))
                    }
                }

                Spacer(Modifier.width(8.dp))

                // Heart
                IconButton(
                    onClick = onFavoriteClick,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favori",
                        tint = if (isFavorite) Burgundy else StatusGrey,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
