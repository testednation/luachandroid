package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.calendar.DailyStudyEngine
import com.example.ui.theme.HebrewTextStyle
import com.example.ui.theme.LocalLuachColors

/**
 * Interactive 8-Night Chanukah Menorah Guide:
 * Shows right-to-left candle placement, left-to-right lighting order,
 * local lighting time, and all 3 blessings in Hebrew, transliteration & English.
 */
@Composable
fun ChanukahMenorahView(
    defaultNight: Int,
    lightingTimeFormatted: String,
    cityName: String
) {
    val luachColors = LocalLuachColors.current
    var selectedNight by remember(defaultNight) { mutableIntStateOf(defaultNight.coerceIn(1, 8)) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("chanukah_menorah_card"),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, luachColors.cardBorder)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "CHANUKAH MENORAH GUIDE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Night $selectedNight • $selectedNight ${if (selectedNight == 1) "Candle" else "Candles"} + Shamash",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "חנוכה",
                        style = HebrewTextStyle(22),
                        color = luachColors.goldAccent
                    )
                }

                // Interactive Canvas Menorah
                val brassColor = luachColors.goldAccent
                val primaryColor = MaterialTheme.colorScheme.primary
                val unlitColor = MaterialTheme.colorScheme.outlineVariant

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val baseY = h * 0.86f
                    val barY = h * 0.64f
                    val centerX = w / 2f

                    // Base pedestal
                    drawRoundRect(
                        color = brassColor,
                        topLeft = Offset(centerX - w * 0.2f, baseY),
                        size = Size(w * 0.4f, 12f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    // Center stem
                    drawRoundRect(
                        color = brassColor,
                        topLeft = Offset(centerX - 6f, barY - 26f),
                        size = Size(12f, baseY - barY + 28f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    // Horizontal crossbar
                    drawRoundRect(
                        color = brassColor,
                        topLeft = Offset(w * 0.08f, barY),
                        size = Size(w * 0.84f, 10f),
                        cornerRadius = CornerRadius(5f, 5f)
                    )

                    // 9 positions: indices 0..3 left side (nights 8..5), 4 = shamash (center), 5..8 right side (nights 4..1)
                    val positions = List(9) { i -> w * (0.11f + i * (0.78f / 8f)) }

                    fun drawCandle(x: Float, cupY: Float, lit: Boolean, isShamash: Boolean) {
                        // Cup
                        drawRoundRect(
                            color = brassColor,
                            topLeft = Offset(x - 8f, cupY - 8f),
                            size = Size(16f, 10f),
                            cornerRadius = CornerRadius(3f, 3f)
                        )
                        if (lit) {
                            val candleH = if (isShamash) 44f else 38f
                            drawRoundRect(
                                color = if (isShamash) primaryColor else Color(0xFFF3E6C8),
                                topLeft = Offset(x - 5.5f, cupY - 8f - candleH),
                                size = Size(11f, candleH),
                                cornerRadius = CornerRadius(3f, 3f)
                            )
                            // Warm glow halo
                            val flameTopY = cupY - 8f - candleH - 22f
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0x99FFB74D), Color.Transparent),
                                    center = Offset(x, flameTopY + 10f),
                                    radius = 28f
                                ),
                                radius = 28f,
                                center = Offset(x, flameTopY + 10f)
                            )
                            // Flame teardrop
                            val flamePath = Path().apply {
                                moveTo(x, flameTopY)
                                cubicTo(x + 9f, flameTopY + 12f, x + 7f, flameTopY + 22f, x, flameTopY + 23f)
                                cubicTo(x - 7f, flameTopY + 22f, x - 9f, flameTopY + 12f, x, flameTopY)
                                close()
                            }
                            drawPath(flamePath, color = Color(0xFFFFA726))
                            drawCircle(color = Color(0xFFFFF8E1), radius = 3.2f, center = Offset(x, flameTopY + 15f))
                        } else {
                            drawRoundRect(
                                color = unlitColor.copy(alpha = 0.45f),
                                topLeft = Offset(x - 4f, cupY - 20f),
                                size = Size(8f, 12f),
                                cornerRadius = CornerRadius(2f, 2f)
                            )
                        }
                    }

                    // Shamash in center (elevated)
                    drawCandle(positions[4], barY - 22f, lit = true, isShamash = true)

                    // 8 night slots: right-to-left (slot 8 = night 1, slot 7 = night 2, ..., slot 0 = night 8)
                    val nightSlotIndices = listOf(8, 7, 6, 5, 3, 2, 1, 0)
                    nightSlotIndices.forEachIndexed { nightZeroIdx, posIndex ->
                        val nightNum = nightZeroIdx + 1
                        drawCandle(positions[posIndex], barY, lit = nightNum <= selectedNight, isShamash = false)
                    }
                }

                // Night selector chips (1..8)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    (1..8).forEach { n ->
                        FilterChip(
                            selected = selectedNight == n,
                            onClick = { selectedNight = n },
                            label = { Text("$n", style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = luachColors.goldSurface.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Placement & Lighting Order",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "Place $selectedNight ${if (selectedNight == 1) "candle" else "candles"} from RIGHT to LEFT. Recite the blessings, then kindle from LEFT to RIGHT (newest candle first). Local lighting around $lightingTimeFormatted in $cityName (before Shabbat on Friday).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        // Chanukah Blessings
        DailyStudyEngine.CHANUKAH_BLESSINGS
            .filter { !it.firstNightOnly || selectedNight == 1 }
            .forEach { b ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, luachColors.cardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = b.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        HorizontalDivider(color = luachColors.hairlineRule)
                        Text(
                            text = b.hebrew,
                            style = HebrewTextStyle(19),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.End,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = b.transliteration,
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = b.english,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
    }
}
