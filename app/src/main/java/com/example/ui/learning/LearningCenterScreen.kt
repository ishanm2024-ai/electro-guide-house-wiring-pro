package com.example.ui.learning

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLanguage
import com.example.core.LocalAppStrings
import com.example.data.local.LearningTopicEntity
import com.example.ui.components.ElectroTopBar
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.SafetyGreen

@Composable
fun LearningCenterScreen(
    topics: List<LearningTopicEntity>,
    language: AppLanguage,
    onBack: () -> Unit,
) {
    val strings = LocalAppStrings.current
    var expandedId by remember { mutableStateOf<String?>(topics.firstOrNull()?.id) }

    Scaffold(
        topBar = {
            ElectroTopBar(
                title = strings.learningCenter,
                subtitle = "Bilingual EN / සිංහල + Diagrams",
                onBack = onBack,
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Image(
                    painter = painterResource(id = R.drawable.img_learning_banner_1797831477814),
                    contentDescription = "Electrical learning center banner",
                    modifier = Modifier.fillMaxWidth().height(145.dp).clip(RoundedCornerShape(18.dp)),
                    contentScale = ContentScale.Crop,
                )
            }

            items(topics, key = { it.id }) { topic ->
                val isOpen = expandedId == topic.id
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable { expandedId = if (isOpen) null else topic.id },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, if (isOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(topic.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Text(if (language == AppLanguage.SI) topic.titleSi else topic.titleEn, style = MaterialTheme.typography.titleMedium)
                                Text(if (language == AppLanguage.SI) topic.summarySi else topic.summaryEn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(if (isOpen) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
                        }
                        AnimatedVisibility(visible = isOpen) {
                            Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SchematicDiagramBox(diagramType = topic.diagramType)
                                Text(
                                    text = if (language == AppLanguage.SI) topic.bodySi else topic.bodyEn,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                                    Text(
                                        text = if (language == AppLanguage.SI) topic.bodyEn else topic.bodySi,
                                        modifier = Modifier.padding(10.dp),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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

@Composable
private fun SchematicDiagramBox(diagramType: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(128.dp)
            .background(Color(0xFF0A0F1A), RoundedCornerShape(12.dp)),
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
            val w = size.width
            val h = size.height
            val tp = Paint().apply {
                isAntiAlias = true
                color = android.graphics.Color.WHITE
                textSize = 22f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }
            fun label(txt: String, x: Float, y: Float, c: Int = android.graphics.Color.rgb(156, 198, 255)) {
                tp.color = c
                drawContext.canvas.nativeCanvas.drawText(txt, x, y, tp)
            }

            when (diagramType) {
                "TWO_WAY" -> {
                    val yTop = h * 0.25f; val yMid = h * 0.52f; val yBot = h * 0.78f
                    drawLine(Color(0xFFFF5252), Offset(20f, yMid), Offset(w * 0.22f, yMid), 5f)
                    drawLine(ElectricBlue, Offset(w * 0.22f, yTop), Offset(w * 0.58f, yTop), 4f)
                    drawLine(ElectricCyan, Offset(w * 0.22f, yBot), Offset(w * 0.58f, yBot), 4f)
                    drawLine(CautionAmber, Offset(w * 0.58f, yMid), Offset(w * 0.85f, yMid), 5f)
                    drawCircle(Color.White, 22f, Offset(w * 0.85f, yMid), style = Stroke(3f))
                    drawRect(ElectricBlue, Offset(w * 0.16f, yTop - 10f), Size(28f, yBot - yTop + 20f), style = Stroke(3f))
                    label("SW1", w * 0.18f, yBot + 36f)
                    drawRect(ElectricBlue, Offset(w * 0.54f, yTop - 10f), Size(28f, yBot - yTop + 20f), style = Stroke(3f))
                    label("SW2", w * 0.56f, yBot + 36f)
                    label("L1 ↔ L1", w * 0.38f, yTop - 10f)
                    label("L2 ↔ L2", w * 0.38f, yBot + 24f)
                    label("LAMP", w * 0.85f, yMid + 46f)
                }
                "EARTHING" -> {
                    drawLine(SafetyGreen, Offset(w * 0.2f, h * 0.28f), Offset(w * 0.55f, h * 0.28f), 6f)
                    drawLine(SafetyGreen, Offset(w * 0.55f, h * 0.28f), Offset(w * 0.55f, h * 0.86f), 6f)
                    drawLine(Color(0xFFCD7F32), Offset(w * 0.55f, h * 0.5f), Offset(w * 0.55f, h * 0.92f), 12f)
                    drawLine(Color.Gray, Offset(w * 0.32f, h * 0.5f), Offset(w * 0.88f, h * 0.5f), 3f)
                    label("DB MET", w * 0.2f, h * 0.18f)
                    label("CPC (G/Y)", w * 0.38f, h * 0.18f)
                    label("COPPER ROD", w * 0.75f, h * 0.78f)
                    label("GROUND LEVEL", w * 0.76f, h * 0.44f)
                }
                "PROTECTION", "DB_BOARD", "BASIC_WIRING" -> {
                    val blocks = listOf("METER", "MAIN", "RCCB", "MCB 1", "MCB 2")
                    val step = w / blocks.size
                    blocks.forEachIndexed { idx, txt ->
                        val bx = idx * step + 12f
                        val bw = step - 24f
                        val col = when (idx) { 2 -> SafetyGreen; 1 -> Color(0xFFFF5252); else -> ElectricBlue }
                        drawRoundRect(col.copy(alpha = 0.22f), Offset(bx, h * 0.25f), Size(bw, h * 0.48f))
                        drawRoundRect(col, Offset(bx, h * 0.25f), Size(bw, h * 0.48f), style = Stroke(3f))
                        label(txt, bx + bw / 2f, h * 0.54f, android.graphics.Color.WHITE)
                        if (idx < blocks.lastIndex) {
                            drawLine(Color.White, Offset(bx + bw, h * 0.49f), Offset(bx + bw + 24f, h * 0.49f), 4f)
                        }
                    }
                    label("BUSBAR → FINAL CIRCUITS", w * 0.5f, h * 0.9f)
                }
                else -> {
                    // Clean schematic flow line
                    val nodes = listOf("SUPPLY", "PROTECT", "CONDUIT", "LOAD")
                    val step = w / nodes.size
                    nodes.forEachIndexed { i, n ->
                        val cx = i * step + step * 0.5f
                        drawCircle(ElectricBlue.copy(alpha = 0.2f), 30f, Offset(cx, h * 0.46f))
                        drawCircle(ElectricCyan, 30f, Offset(cx, h * 0.46f), style = Stroke(3f))
                        label(n, cx, h * 0.86f)
                        if (i < nodes.lastIndex) {
                            drawLine(ElectricBlue, Offset(cx + 30f, h * 0.46f), Offset(cx + step - 30f, h * 0.46f), 4f)
                        }
                    }
                }
            }
        }
    }
}
