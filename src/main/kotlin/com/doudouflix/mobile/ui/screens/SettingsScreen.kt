package com.doudouflix.mobile.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doudouflix.mobile.data.HistoryStore
import com.doudouflix.mobile.data.MobilePluginManager
import com.doudouflix.mobile.data.MobilePrefs
import com.doudouflix.mobile.data.RepositoryManager
import com.doudouflix.mobile.data.StremioManager
import com.doudouflix.mobile.ui.components.HotReloadProbeLabel
import com.doudouflix.mobile.ui.components.MobileDivider
import com.doudouflix.mobile.ui.components.MobilePill
import com.doudouflix.mobile.ui.components.SettingsLabel
import com.doudouflix.mobile.ui.theme.DoudouBorder
import com.doudouflix.mobile.ui.theme.DoudouMuted
import com.doudouflix.mobile.ui.theme.DoudouRed
import com.doudouflix.mobile.ui.theme.DoudouSurface
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    onOpenExtensions: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val installed by RepositoryManager.installed.collectAsState()
    val addons by StremioManager.addons.collectAsState()
    val providersVersion by MobilePluginManager.providersVersion.collectAsState()
    val providers = remember(providersVersion) { MobilePluginManager.providers() }
    val history by HistoryStore.items.collectAsState()

    var performanceMode by rememberSaveable { mutableStateOf(MobilePrefs.getBoolean("performance_mode", false)) }
    var wifiOnly by rememberSaveable { mutableStateOf(MobilePrefs.getBoolean("wifi_only_downloads", true)) }
    var autoNext by rememberSaveable { mutableStateOf(MobilePrefs.getBoolean("auto_next", true)) }
    var addonUrl by rememberSaveable { mutableStateOf("") }
    var addonMessage by remember { mutableStateOf<String?>(null) }
    var addonBusy by remember { mutableStateOf(false) }
    var refreshingAddons by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Réglages",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                )
                Text(
                    text = "DoudouFlix Mobile 1.0.0 • profil principal",
                    color = DoudouMuted,
                    fontSize = 12.sp,
                )
            }
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = DoudouSurface,
                border = BorderStroke(1.dp, DoudouBorder),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(13.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(DoudouRed, Color(0xFF8B0009)))),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("N", color = Color.White, fontWeight = FontWeight.Black, fontSize = 21.sp)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Noura", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text("Profil principal • Écran d'accueil", color = DoudouMuted, fontSize = 11.sp)
                    }
                    MobilePill(
                        text = "ACTIF",
                        containerColor = DoudouRed.copy(alpha = 0.18f),
                        contentColor = Color(0xFFFF8A80),
                    )
                }
            }
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF0D1F14),
                border = BorderStroke(1.dp, Color(0xFF22C55E).copy(alpha = 0.35f)),
            ) {
                Row(
                    modifier = Modifier.padding(15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(11.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF4ADE80)),
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Compose Hot Reload actif", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        HotReloadProbeLabel()
                    }
                    Icon(Icons.Default.AutoAwesome, null, tint = Color(0xFF4ADE80), modifier = Modifier.size(20.dp))
                }
            }
        }
        item { SettingsLabel("Extensions & providers") }
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpenExtensions),
                shape = RoundedCornerShape(20.dp),
                color = DoudouSurface,
                border = BorderStroke(1.dp, DoudouBorder),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(11.dp),
                    ) {
                        Icon(Icons.Default.Extension, null, tint = DoudouRed, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Gérer les extensions CloudStream", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(
                                text = "${installed.size} installée(s) • ${providers.size} provider(s) actif(s) • dépôts & .cs3",
                                color = DoudouMuted,
                                fontSize = 10.sp,
                            )
                        }
                        Icon(Icons.Default.ChevronRight, null, tint = DoudouMuted, modifier = Modifier.size(19.dp))
                    }
                    if (providers.isNotEmpty()) {
                        MobileDivider()
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("Providers chargés", color = DoudouMuted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = providers.joinToString(" • ") { it.name },
                                color = Color.White.copy(alpha = 0.86f),
                                fontSize = 11.sp,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
        item { SettingsLabel("Stremio / Cinemeta") }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = DoudouSurface,
                border = BorderStroke(1.dp, DoudouBorder),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Addons Stremio", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(
                                "Métadonnées, affiches, bannières et catalogues (Cinemeta par défaut).",
                                color = DoudouMuted,
                                fontSize = 10.sp,
                            )
                        }
                        IconButton(
                            onClick = {
                                if (!refreshingAddons) {
                                    refreshingAddons = true
                                    scope.launch {
                                        StremioManager.refreshAddonManifests()
                                        refreshingAddons = false
                                    }
                                }
                            },
                            modifier = Modifier.size(34.dp),
                        ) {
                            if (refreshingAddons) {
                                CircularProgressIndicator(color = DoudouRed, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            } else {
                                Icon(Icons.Default.Refresh, "Rafraîchir", tint = DoudouMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    addons.forEachIndexed { index, addon ->
                        if (index > 0) MobileDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = addon.name,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (!addon.version.isNullOrBlank()) MobilePill(addon.version)
                                }
                                Text(
                                    text = addon.manifestUrl,
                                    color = DoudouMuted,
                                    fontSize = 9.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Switch(
                                checked = addon.enabled,
                                onCheckedChange = { StremioManager.toggleAddon(addon.manifestUrl, it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = DoudouRed,
                                    uncheckedThumbColor = Color(0xFFB0B0B0),
                                    uncheckedTrackColor = DoudouBorder,
                                ),
                            )
                            IconButton(
                                onClick = { StremioManager.removeAddon(addon.manifestUrl) },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.Default.Delete, "Supprimer", tint = DoudouMuted, modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = addonUrl,
                            onValueChange = { addonUrl = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            placeholder = { Text("https://.../manifest.json", color = DoudouMuted, fontSize = 11.sp) },
                            shape = RoundedCornerShape(13.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = DoudouRed,
                                unfocusedBorderColor = DoudouBorder,
                                focusedContainerColor = Color(0xFF161616),
                                unfocusedContainerColor = Color(0xFF161616),
                                cursorColor = DoudouRed,
                            ),
                        )
                        Surface(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .clickable(enabled = !addonBusy && addonUrl.isNotBlank()) {
                                    addonBusy = true
                                    addonMessage = null
                                    scope.launch {
                                        StremioManager.addAddon(addonUrl)
                                            .onSuccess {
                                                addonMessage = "Addon ajouté : ${it.name}"
                                                addonUrl = ""
                                            }
                                            .onFailure { addonMessage = it.message ?: "Addon invalide" }
                                        addonBusy = false
                                    }
                                },
                            shape = RoundedCornerShape(13.dp),
                            color = DoudouRed,
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (addonBusy) {
                                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                } else {
                                    Text("Ajouter", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                    addonMessage?.let { message ->
                        Text(message, color = Color(0xFF86EFAC), fontSize = 11.sp)
                    }
                }
            }
        }
        item { SettingsLabel("Lecture & performance") }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = DoudouSurface,
                border = BorderStroke(1.dp, DoudouBorder),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    ToggleSettingRow(
                        title = "Mode Performance",
                        subtitle = "Réduit animations et effets sur les appareils plus modestes",
                        icon = Icons.Default.AutoAwesome,
                        checked = performanceMode,
                        onCheckedChange = {
                            performanceMode = it
                            MobilePrefs.putBoolean("performance_mode", it)
                        },
                    )
                    MobileDivider()
                    ToggleSettingRow(
                        title = "Lecture auto de l'épisode suivant",
                        subtitle = "Enchaîne les épisodes d'une même saison",
                        icon = Icons.Default.PlayArrow,
                        checked = autoNext,
                        onCheckedChange = {
                            autoNext = it
                            MobilePrefs.putBoolean("auto_next", it)
                        },
                    )
                    MobileDivider()
                    ToggleSettingRow(
                        title = "Télécharger en Wi-Fi uniquement",
                        subtitle = "Évite les gros téléchargements en données mobiles",
                        icon = Icons.Default.Settings,
                        checked = wifiOnly,
                        onCheckedChange = {
                            wifiOnly = it
                            MobilePrefs.putBoolean("wifi_only_downloads", it)
                        },
                    )
                }
            }
        }
        item { SettingsLabel("Données") }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = DoudouSurface,
                border = BorderStroke(1.dp, DoudouBorder),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { HistoryStore.clear() }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(11.dp),
                ) {
                    Icon(Icons.Default.History, null, tint = DoudouRed, modifier = Modifier.size(19.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Effacer l'historique", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Text("${history.size} entrée(s) de lecture", color = DoudouMuted, fontSize = 10.sp)
                    }
                    Icon(Icons.Default.ChevronRight, null, tint = DoudouMuted, modifier = Modifier.size(19.dp))
                }
            }
        }
        item {
            Text(
                text = "DoudouFlix Mobile • 1.0.0\nExtensions CloudStream, Stremio/Cinemeta, lecteur Media3 et stockage local.",
                color = DoudouMuted,
                fontSize = 11.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        Icon(icon, null, tint = DoudouRed, modifier = Modifier.size(19.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Text(subtitle, color = DoudouMuted, fontSize = 10.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = DoudouRed,
                uncheckedThumbColor = Color(0xFFB0B0B0),
                uncheckedTrackColor = DoudouBorder,
            ),
        )
    }
}
