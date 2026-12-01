package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.model.AgendaDate
import com.example.model.AgendaEntry
import com.example.model.EntryCategory
import com.example.model.EntryType
import com.example.model.formatTimeMinutes
import com.example.ui.theme.AgendaLegalTheme
import com.example.ui.theme.HearingAlertRed
import com.example.ui.theme.LegalHeaderNavyDark
import com.example.ui.theme.LegalHeaderNavyLight
import com.example.ui.theme.LegalHeaderNavyMid
import com.example.ui.theme.LegalNavyPrimary
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class WidgetConfigActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            setResult(
                RESULT_CANCELED,
                Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            )
        } else {
            setResult(RESULT_CANCELED)
        }

        val initialConfig = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            WidgetConfigStore.getConfig(this, appWidgetId)
        } else {
            WidgetConfigStore.getTemplateConfig(this)
        }
        val prefsRepo = UserPreferencesRepository(this)

        setContent {
            val preferences by prefsRepo.preferences.collectAsStateWithLifecycle(
                initialValue = UserPreferences()
            )
            val scope = rememberCoroutineScope()
            var showManualPinHelp by remember { mutableStateOf(false) }

            AgendaLegalTheme(themeMode = preferences.themeMode) {
                WidgetConfigScreen(
                    appWidgetId = appWidgetId,
                    initialConfig = initialConfig,
                    onClose = { finish() },
                    onApply = { finalConfig ->
                        scope.launch {
                            if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                                WidgetConfigStore.saveConfig(this@WidgetConfigActivity, finalConfig)
                                val manager = AppWidgetManager.getInstance(this@WidgetConfigActivity)
                                AgendaWidgetProvider.updateAppWidgetNow(
                                    this@WidgetConfigActivity,
                                    manager,
                                    appWidgetId
                                )
                                manager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.widget_list)
                                setResult(
                                    RESULT_OK,
                                    Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                                )
                                finish()
                            } else {
                                WidgetConfigStore.savePendingPinConfig(
                                    this@WidgetConfigActivity,
                                    finalConfig
                                )
                                val manager = AppWidgetManager.getInstance(this@WidgetConfigActivity)
                                val provider = ComponentName(
                                    this@WidgetConfigActivity,
                                    AgendaWidgetProvider::class.java
                                )
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                                    manager.isRequestPinAppWidgetSupported
                                ) {
                                    val callbackIntent = Intent(
                                        this@WidgetConfigActivity,
                                        AgendaWidgetProvider::class.java
                                    ).apply {
                                        action = AgendaWidgetProvider.ACTION_WIDGET_PINNED
                                    }
                                    val successCallback = PendingIntent.getBroadcast(
                                        this@WidgetConfigActivity,
                                        9901,
                                        callbackIntent,
                                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                                    )
                                    val requested = manager.requestPinAppWidget(
                                        provider,
                                        null,
                                        successCallback
                                    )
                                    if (requested) {
                                        Toast.makeText(
                                            this@WidgetConfigActivity,
                                            "Widget listo para añadir a tu pantalla de inicio",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        finish()
                                    } else {
                                        showManualPinHelp = true
                                    }
                                } else {
                                    showManualPinHelp = true
                                }
                            }
                        }
                    }
                )

                if (showManualPinHelp) {
                    AlertDialog(
                        onDismissRequest = {
                            showManualPinHelp = false
                            finish()
                        },
                        title = { Text("Diseño guardado") },
                        text = {
                            Text(
                                "Tu diseño personalizado se ha guardado. Para añadir el widget, mantén pulsado un espacio vacío en tu pantalla de inicio, toca Widgets y selecciona Agenda."
                            )
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    showManualPinHelp = false
                                    finish()
                                }
                            ) {
                                Text("Entendido")
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetConfigScreen(
    appWidgetId: Int,
    initialConfig: WidgetConfig,
    onClose: () -> Unit,
    onApply: (WidgetConfig) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var config by remember { mutableStateOf(initialConfig) }

    val previewEntries by produceState<List<AgendaEntry>>(
        initialValue = emptyList(),
        key1 = config.contentFilter
    ) {
        value = WidgetDataQuery.loadEntriesForWidget(context, config.contentFilter)
    }

    val isExistingWidget = appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("widget_config_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cerrar",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Configurar Widget",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (isExistingWidget) {
                            "Widget #$appWidgetId · Tamaño y transparencia"
                        } else {
                            "Nuevo widget · Tamaño y transparencia"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                shadowElevation = 6.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Button(
                        onClick = { onApply(config) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp)
                            .height(54.dp)
                            .testTag("widget_config_apply"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isExistingWidget) {
                                "Aplicar al widget"
                            } else {
                                "Agregar widget a pantalla de inicio"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Dark Legal Navy Preview Container matching screenshot layout
                WidgetLivePreviewFrame(
                    config = config,
                    entries = previewEntries
                )

                // 1. Contenido del widget (2x2)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Contenido del widget",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ContentFilterPill(
                            filter = WidgetContentFilter.TODAY,
                            selected = config.contentFilter == WidgetContentFilter.TODAY,
                            onClick = { config = config.copy(contentFilter = WidgetContentFilter.TODAY) },
                            modifier = Modifier.weight(1f)
                        )
                        ContentFilterPill(
                            filter = WidgetContentFilter.UPCOMING,
                            selected = config.contentFilter == WidgetContentFilter.UPCOMING,
                            onClick = { config = config.copy(contentFilter = WidgetContentFilter.UPCOMING) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ContentFilterPill(
                            filter = WidgetContentFilter.WORK,
                            selected = config.contentFilter == WidgetContentFilter.WORK,
                            onClick = { config = config.copy(contentFilter = WidgetContentFilter.WORK) },
                            modifier = Modifier.weight(1f)
                        )
                        ContentFilterPill(
                            filter = WidgetContentFilter.PERSONAL,
                            selected = config.contentFilter == WidgetContentFilter.PERSONAL,
                            onClick = { config = config.copy(contentFilter = WidgetContentFilter.PERSONAL) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        text = config.contentFilter.helperText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // 2. Tamaño del texto y tarjetas
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Tamaño del texto y tarjetas",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        WidgetSizeMode.entries.forEach { size ->
                            val selected = config.sizeMode == size
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { config = config.copy(sizeMode = size) }
                                    .testTag("widget_size_${size.name}"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                )
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = size.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = "También puedes arrastrar los bordes del widget en tu pantalla de inicio para cambiar sus dimensiones.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // 3. Color del fondo (Blanco / Negro / Azul)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Color del fondo",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        WidgetBgTheme.entries.forEach { bg ->
                            val selected = config.bgTheme == bg
                            val dotColor = when (bg) {
                                WidgetBgTheme.WHITE -> Color.White
                                WidgetBgTheme.BLACK -> Color(0xFF101828)
                                WidgetBgTheme.BLUE -> LegalHeaderNavyMid
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { config = config.copy(bgTheme = bg) }
                                    .testTag("widget_bg_${bg.name}"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                )
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                            .border(
                                                width = 1.dp,
                                                color = if (bg == WidgetBgTheme.WHITE) {
                                                    MaterialTheme.colorScheme.outline
                                                } else {
                                                    Color.White.copy(alpha = 0.35f)
                                                },
                                                shape = CircleShape
                                            )
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = bg.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Transparencia slider
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Transparencia",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${config.transparencyPercent}%",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = config.transparencyPercent.toFloat(),
                        onValueChange = { value ->
                            config = config.copy(transparencyPercent = value.toInt().coerceIn(0, 100))
                        },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.testTag("widget_transparency_slider")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "0% Opaco",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "100% Transparente",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // 5. Botón rápido +
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                config = config.copy(showQuickAddButton = !config.showQuickAddButton)
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Botón rápido +",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Abre directamente el menú para agendar desde el widget",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = config.showQuickAddButton,
                            onCheckedChange = { checked ->
                                config = config.copy(showQuickAddButton = checked)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("widget_quick_add_switch")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun ContentFilterPill(
    filter: WidgetContentFilter,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("widget_filter_${filter.name}"),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = filter.label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WidgetLivePreviewFrame(
    config: WidgetConfig,
    entries: List<AgendaEntry>
) {
    val baseBgColor by animateColorAsState(
        targetValue = when (config.bgTheme) {
            WidgetBgTheme.WHITE -> Color.White
            WidgetBgTheme.BLACK -> Color(0xFF101828)
            WidgetBgTheme.BLUE -> LegalHeaderNavyMid
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "widgetPreviewBg"
    )
    val bgAlpha = ((100 - config.transparencyPercent.coerceIn(0, 100)) / 100f).coerceIn(0f, 1f)
    val isDarkBg = config.bgTheme != WidgetBgTheme.WHITE
    val titleColor = if (isDarkBg) Color.White else Color(0xFF101828)
    val subtitleColor = when (config.bgTheme) {
        WidgetBgTheme.WHITE -> Color(0xFF667085)
        WidgetBgTheme.BLACK -> Color(0xFF94A3B8)
        WidgetBgTheme.BLUE -> Color(0xFFD6E6FC)
    }
    val itemBg = when (config.bgTheme) {
        WidgetBgTheme.WHITE -> Color(0xFFEEF3F9)
        WidgetBgTheme.BLACK -> Color(0xFF1B2538)
        WidgetBgTheme.BLUE -> LegalHeaderNavyLight
    }
    val btnCircleBg = when (config.bgTheme) {
        WidgetBgTheme.WHITE -> Color(0xFFE8EEF6)
        WidgetBgTheme.BLACK -> Color(0xFF24324A)
        WidgetBgTheme.BLUE -> Color(0xFF1B56AD)
    }

    val rowPaddingV by animateDpAsState(
        targetValue = when (config.sizeMode) {
            WidgetSizeMode.COMPACT -> 7.dp
            WidgetSizeMode.NORMAL -> 10.dp
            WidgetSizeMode.LARGE -> 13.dp
        },
        label = "rowPadV"
    )
    val headerSp = when (config.sizeMode) {
        WidgetSizeMode.COMPACT -> 15.sp
        WidgetSizeMode.NORMAL -> 17.sp
        WidgetSizeMode.LARGE -> 19.sp
    }
    val titleSp = when (config.sizeMode) {
        WidgetSizeMode.COMPACT -> 12.5.sp
        WidgetSizeMode.NORMAL -> 14.sp
        WidgetSizeMode.LARGE -> 15.5.sp
    }
    val subSp = when (config.sizeMode) {
        WidgetSizeMode.COMPACT -> 10.5.sp
        WidgetSizeMode.NORMAL -> 11.5.sp
        WidgetSizeMode.LARGE -> 12.5.sp
    }

    val isSignedIn = Firebase.auth.currentUser != null
    val todayEpoch = AgendaDate.today().epochDay

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        LegalHeaderNavyDark,
                        Color(0xFF0A1628),
                        LegalHeaderNavyMid.copy(alpha = 0.85f)
                    )
                )
            )
            .padding(16.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(baseBgColor.copy(alpha = bgAlpha))
                .border(
                    width = 1.dp,
                    color = Color.White.copy(alpha = if (bgAlpha < 0.3f) 0.25f else 0.08f),
                    shape = RoundedCornerShape(22.dp)
                )
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = config.contentFilter.label,
                            fontSize = headerSp,
                            fontWeight = FontWeight.Bold,
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isSignedIn) {
                                "${config.contentFilter.subtitle} · ${entries.size}"
                            } else {
                                "Inicia sesión con Google"
                            },
                            fontSize = subSp,
                            color = subtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(btnCircleBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = titleColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(btnCircleBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = null,
                                tint = titleColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        AnimatedVisibility(visible = config.showQuickAddButton) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(LegalNavyPrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                if (entries.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(itemBg)
                            .padding(vertical = 18.dp, horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isSignedIn) {
                                "Sin compromisos pendientes en esta vista"
                            } else {
                                "Inicia sesión para mostrar tu agenda aquí"
                            },
                            fontSize = subSp,
                            color = subtitleColor
                        )
                    }
                } else {
                    entries.take(2).forEach { entry ->
                        val badgeColor = if (entry.entryType == EntryType.AUDIENCIA || entry.urgent) {
                            HearingAlertRed
                        } else {
                            LegalNavyPrimary
                        }
                        val relDate = WidgetDataQuery.formatRelativeDate(entry.date, todayEpoch)
                        val typeLabel = when {
                            entry.caseNumber.isNotBlank() -> "Exp. ${entry.caseNumber}"
                            entry.entryType == EntryType.AUDIENCIA -> "Audiencia"
                            entry.entryType == EntryType.PLAZO_LEGAL -> "Plazo legal"
                            entry.entryType == EntryType.REUNION -> "Reunión"
                            entry.category == EntryCategory.TRABAJO -> "Trabajo"
                            else -> "Personal"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(itemBg)
                                .padding(horizontal = 11.dp, vertical = rowPaddingV),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(badgeColor)
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = formatTimeMinutes(entry.timeMinutes),
                                    color = Color.White,
                                    fontSize = subSp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.title,
                                    fontSize = titleSp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = titleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$relDate · Pendiente · $typeLabel",
                                    fontSize = subSp,
                                    color = subtitleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
