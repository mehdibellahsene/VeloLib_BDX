package com.example.tp2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.tp2.ui.theme.TP2Theme
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET

// --- DATA CLASSES ---

data class V3Response(val records: List<V3Record>)

data class V3Record(val fields: V3Fields)

data class V3Fields(
    val nom: String,
    val nbvelos: Int,
    val nbplaces: Int,
    val etat: String
)

// --- RETROFIT API INTERFACE ---

interface VeloApi {
    @GET("api/records/1.0/search/?dataset=ci_vcub_p&rows=100")
    suspend fun getStations(): V3Response
}

// --- ACTIVITY ---

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TP2Theme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    HomeScreen(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

// --- HOME SCREEN ---

@Composable
fun HomeScreen(modifier: Modifier = Modifier) {
    // --- ETATS ---
    var listeStations by remember { mutableStateOf(listOf<V3Record>()) }
    var searchQuery by remember { mutableStateOf("") }
    var isRefreshing by remember { mutableStateOf(false) }
    var messageStatus by remember { mutableStateOf("Chargement...") }

    val scope = rememberCoroutineScope()

    // --- LOGIQUE RESEAU ---
    fun loadData() {
        isRefreshing = true
        scope.launch {
            try {
                val retrofit = Retrofit.Builder()
                    .baseUrl("https://opendata.bordeaux-metropole.fr/")
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                val api = retrofit.create(VeloApi::class.java)
                val response = api.getStations()
                listeStations = response.records
                val heure = java.time.LocalTime.now()
                    .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
                messageStatus = "Mis a jour a $heure"
            } catch (e: Exception) {
                messageStatus = "Erreur : ${e.localizedMessage}"
            } finally {
                isRefreshing = false
            }
        }
    }

    // Chargement initial
    LaunchedEffect(Unit) { loadData() }

    // --- LOGIQUE DE FILTRAGE ---
    val stationsFiltrees = listeStations
        .filter { it.fields.nom.contains(searchQuery, ignoreCase = true) }
        .sortedByDescending { it.fields.nbvelos }

    // --- INTERFACE (UI) ---
    Column(modifier = modifier.fillMaxSize()) {
        // Barre d'outils : Recherche + bouton Refresh
        Row(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.weight(1f).padding(8.dp),
                placeholder = { Text("Rechercher une station...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                colors = TextFieldDefaults.colors(
                    unfocusedContainerColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent
                )
            )
            IconButton(onClick = { loadData() }, enabled = !isRefreshing) {
                if (isRefreshing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp), strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Default.Refresh, contentDescription = "Rafraichir")
                }
            }
        }

        Text(
            text = if (searchQuery.isEmpty()) messageStatus
            else "${stationsFiltrees.size} resultats",
            modifier = Modifier.padding(horizontal = 16.dp),
            style = MaterialTheme.typography.labelMedium,
            color = Color.Gray
        )

        // Liste des resultats filtres
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(stationsFiltrees) { record ->
                StationCard(
                    nom = record.fields.nom,
                    velos = record.fields.nbvelos,
                    places = record.fields.nbplaces,
                    etat = record.fields.etat
                )
            }
        }
    }
}

// --- STATION CARD ---

@Composable
fun StationCard(nom: String, velos: Int, places: Int, etat: String) {
    val estDeconnectee = etat != "CONNECTEE"

    Card(
        modifier = Modifier.fillMaxWidth().padding(8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (estDeconnectee) Color(0xFFF1F1F1) else Color.White
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = nom,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (estDeconnectee) Color.Gray else Color.Unspecified
                )
                if (estDeconnectee) {
                    Text(
                        "HORS SERVICE", color = Color.Red,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$velos velos",
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (velos > 0) Color(0xFF2E7D32) else Color.Red
                )
                Text(
                    "$places places libres",
                    style = MaterialTheme.typography.bodySmall
                )
                if (places == 0) {
                    Text(
                        text = "Complet",
                        color = Color(0xFFC0581A),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier
                            .background(
                                color = Color(0xFFFEF9EC),
                                shape = RoundedCornerShape(4.dp)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

// --- PREVIEW ---

@Preview(showBackground = true)
@Composable
fun HomeScreenPreview() {
    TP2Theme {
        HomeScreen()
    }
}
