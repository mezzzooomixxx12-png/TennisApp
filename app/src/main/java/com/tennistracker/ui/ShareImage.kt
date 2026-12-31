package com.tennistracker.ui

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.tennistracker.data.MatchRecord
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SharePayload(
    val title: String,
    val subtitle: String,
    val stats: List<Pair<String, String>>,
    val radarLabels: List<String>,
    val primaryValues: List<Float>,
    val primaryLabelValues: List<String>,
    val secondaryValues: List<Float>?,
    val legendPrimary: String,
    val legendSecondary: String?,
    val matches: List<MatchRecord>
)

@OptIn(ExperimentalGraphicsApi::class)
@Composable
fun SharePreviewDialog(
    payload: SharePayload,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val graphicsLayer = rememberGraphicsLayer()
    var sharing by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = PaperCard,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawWithContent {
                            graphicsLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            drawLayer(graphicsLayer)
                        }
                ) {
                    ShareCard(payload)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(4.dp)
                    ) { Text("Schließen") }
                    Button(
                        onClick = {
                            if (!sharing) {
                                sharing = true
                                scope.launch {
                                    try {
                                        val bitmap = graphicsLayer.toImageBitmap()
                                        shareBitmap(context, bitmap.asAndroidBitmap())
                                    } catch (e: Exception) {
                                        Toast.makeText(
                                            context,
                                            "Share fehlgeschlagen: ${e.message}",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    } finally {
                                        sharing = false
                                    }
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        enabled = !sharing,
                        shape = RoundedCornerShape(4.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Clay,
                            contentColor = PaperCard
                        )
                    ) {
                        Text(if (sharing) "Erstelle…" else "Als Bild teilen")
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareCard(payload: SharePayload) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(Parchment)
            .border(1.dp, RuleLine, RoundedCornerShape(6.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("TENNIS JOURNAL", style = MaterialTheme.typography.labelSmall, color = InkSoft)
        Text(payload.title, style = MaterialTheme.typography.headlineMedium, color = Ink)
        Text(payload.subtitle, style = MaterialTheme.typography.labelMedium, color = Clay)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            payload.stats.take(4).forEach { (label, value) ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(4.dp))
                        .background(PaperCard)
                        .border(1.dp, RuleLine, RoundedCornerShape(4.dp))
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        value,
                        style = MaterialTheme.typography.titleMedium,
                        color = Ink,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSoft
                    )
                }
            }
        }

        PlaystyleRadarChart(
            labels = payload.radarLabels,
            primaryValues = payload.primaryValues,
            primaryLabelValues = payload.primaryLabelValues,
            secondaryValues = payload.secondaryValues,
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    Modifier
                        .size(9.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Clay)
                )
                Text(payload.legendPrimary, style = MaterialTheme.typography.labelSmall, color = InkSoft)
            }
            if (payload.legendSecondary != null) {
                Spacer(Modifier.width(14.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        Modifier
                            .size(9.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Forest)
                    )
                    Text(payload.legendSecondary, style = MaterialTheme.typography.labelSmall, color = InkSoft)
                }
            }
        }

        if (payload.matches.isNotEmpty()) {
            Text("LAST MATCHES", style = MaterialTheme.typography.labelMedium, color = Clay)
            payload.matches.take(4).forEach { m ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(4.dp))
                        .background(PaperCard)
                        .border(1.dp, RuleLine, RoundedCornerShape(4.dp))
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(m.timestamp)),
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSoft
                        )
                        Text(
                            when {
                                m.isTraining -> "TRAINING"
                                m.wonMatch -> "WIN"
                                else -> "LOSS"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                m.isTraining -> Clay
                                m.wonMatch -> Forest
                                else -> Clay
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    ScoreboardBlock(m, compact = true, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        Text("Erstellt mit Tennis Journal", style = MaterialTheme.typography.labelSmall, color = InkSoft)
    }
}

private fun shareBitmap(context: Context, bitmap: android.graphics.Bitmap) {
    val file = File(context.cacheDir, "tennis-share-${System.currentTimeMillis()}.png")
    FileOutputStream(file).use { out ->
        bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
    }
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Teilen"))
}
