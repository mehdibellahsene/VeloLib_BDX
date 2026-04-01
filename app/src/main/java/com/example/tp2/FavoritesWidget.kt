package com.example.tp2

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class FavoritesWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val prefs = context.getSharedPreferences("velolib_prefs", Context.MODE_PRIVATE)
        val favNames = prefs.getStringSet("favorites", emptySet()) ?: emptySet()

        val favStations: List<V3Record> = if (favNames.isNotEmpty()) {
            try {
                withContext(Dispatchers.IO) {
                    val api = Retrofit.Builder()
                        .baseUrl("https://opendata.bordeaux-metropole.fr/")
                        .addConverterFactory(GsonConverterFactory.create())
                        .build()
                        .create(VeloApi::class.java)
                    api.getStations().records.filter { favNames.contains(it.fields.nom) }
                }
            } catch (_: Exception) {
                emptyList()
            }
        } else emptyList()

        provideContent {
            WidgetContent(favStations)
        }
    }
}

private val BurgundyColor = android.graphics.Color.parseColor("#8B1A2B")
private val GreenColor = android.graphics.Color.parseColor("#2E7D32")
private val OrangeColor = android.graphics.Color.parseColor("#C0581A")

@Composable
private fun WidgetContent(stations: List<V3Record>) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(16.dp)
            .background(ColorProvider(android.graphics.Color.WHITE))
            .clickable(actionStartActivity<MainActivity>())
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(14.dp)
        ) {
            // Header
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "\u2764 VeloLib BDX - Favoris",
                    style = TextStyle(
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = ColorProvider(BurgundyColor)
                    )
                )
            }

            Spacer(modifier = GlanceModifier.height(10.dp))

            if (stations.isEmpty()) {
                Text(
                    "Ajoutez des favoris dans l'app",
                    style = TextStyle(
                        fontSize = 12.sp,
                        color = ColorProvider(android.graphics.Color.GRAY)
                    )
                )
            } else {
                stations.take(4).forEach { record ->
                    WidgetStationRow(record.fields)
                    Spacer(modifier = GlanceModifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun WidgetStationRow(fields: V3Fields) {
    val veloColor = if (fields.nbvelos > 0) GreenColor else android.graphics.Color.RED

    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                fields.nom,
                style = TextStyle(
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                ),
                maxLines = 1
            )
        }
        Spacer(modifier = GlanceModifier.width(8.dp))
        // Velos badge
        Box(
            modifier = GlanceModifier
                .cornerRadius(4.dp)
                .background(ColorProvider(veloColor))
                .padding(horizontal = 8.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "${fields.nbvelos}",
                style = TextStyle(
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = ColorProvider(android.graphics.Color.WHITE)
                )
            )
        }
        Spacer(modifier = GlanceModifier.width(4.dp))
        // Places badge
        Box(
            modifier = GlanceModifier
                .cornerRadius(4.dp)
                .background(ColorProvider(OrangeColor))
                .padding(horizontal = 8.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "${fields.nbplaces}",
                style = TextStyle(
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = ColorProvider(android.graphics.Color.WHITE)
                )
            )
        }
    }
}

class FavoritesWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FavoritesWidget()
}
