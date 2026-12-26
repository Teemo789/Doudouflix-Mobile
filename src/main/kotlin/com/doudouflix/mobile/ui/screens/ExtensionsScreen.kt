package com.doudouflix.mobile.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.doudouflix.mobile.data.MobilePluginManager
import com.doudouflix.mobile.data.RepoPlugin
import com.doudouflix.mobile.data.RepositoryManager
import com.doudouflix.mobile.ui.components.MobileEmptyState
import com.doudouflix.mobile.ui.components.MobilePill
import com.doudouflix.mobile.ui.components.MobileSectionHeader
import com.doudouflix.mobile.ui.components.PosterImage
import com.doudouflix.mobile.ui.theme.DoudouBorder
import com.doudouflix.mobile.ui.theme.DoudouMuted
import com.doudouflix.mobile.ui.theme.DoudouRed
import com.doudouflix.mobile.ui.theme.DoudouSurface
import kotlinx.coroutines.launch

@Composable
fun ExtensionsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val repositories by RepositoryManager.repositories.collectAsState()
    val catalog by RepositoryManager.catalog.collectAsState()
    val installed by RepositoryManager.installed.collectAsState()
    val syncing by RepositoryManager.syncing.collectAsState()
    val status by RepositoryManager.status.collectAsState()
    val installing by RepositoryManager.installing.collectAsState()
    val pluginStatuses by MobilePluginManager.statuses.collectAsState()
    val providersVersion by MobilePluginManager.providersVersion.collectAsState()
    val providers = remember(providersVersion) { MobilePluginManager.providers() }

    var query by rememberSaveable { mutableStateOf("") }
    var repoUrl by rememberSaveable { mutableStateOf("") }
    var repoMessage by remember { mutableStateOf<String?>(null) }
    var repoBusy by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (catalog.isEmpty() && !syncing) {
            RepositoryManager.syncCatalog()
        }
    }

    val filteredCatalog = remember(catalog, query) {
        if (query.isBlank()) catalog
        else catalog.filter {
            it.plugin.name.contains(query, ignoreCase = true) ||
                it.plugin.internalName.contains(query, ignoreCase = true) ||
                it.plugin.description.orEmpty().contains(query, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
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
                            Text("Dépôts d'extensions", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(
                                text = status.ifBlank { "${repositories.size} dépôt(s) • ${catalog.size} extension(s) • ${installed.size} installée(s)" },
                                color = DoudouMuted,
                                fontSize = 11.sp,
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(11.dp))
                                .clickable(enabled = !syncing) {
                                    scope.launch { RepositoryManager.syncCatalog() }
                                },
                            shape = RoundedCornerShape(11.dp),
                            color = DoudouRed,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                if (syncing) {
                                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                                } else {
                                    Icon(Icons.Default.Refresh, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                }
                                Text(
                                    text = if (syncing) "Sync..." else "Synchroniser",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                )
                            }
                        }
                    }
                    repositories.forEach { repo ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Default.Extension, null, tint = DoudouRed, modifier = Modifier.size(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = repo.name.ifBlank { repo.url },
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = repo.url,
                                    color = DoudouMuted,
                                    fontSize = 9.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = { RepositoryManager.removeRepository(repo.url) },
                                modifier = Modifier.size(30.dp),
                            ) {
                                Icon(Icons.Default.Delete, "Supprimer le dépôt", tint = DoudouMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = repoUrl,
                            onValueChange = { repoUrl = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            placeholder = { Text("URL repo.json ou code court", color = DoudouMuted, fontSize = 11.sp) },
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
                                .clickable(enabled = !repoBusy && repoUrl.isNotBlank()) {
                                    repoBusy = true
                                    repoMessage = null
                                    scope.launch {
                                        RepositoryManager.addRepository(repoUrl)
                                            .onSuccess {
                                                repoMessage = "Dépôt ajouté : ${it.name}"
                                                repoUrl = ""
                                                RepositoryManager.syncCatalog()
                                            }
                                            .onFailure { repoMessage = it.message ?: "Dépôt invalide" }
                                        repoBusy = false
                                    }
                                },
                            shape = RoundedCornerShape(13.dp),
                            color = DoudouRed,
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 13.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (repoBusy) {
                                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                } else {
                                    Text("Ajouter", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                    repoMessage?.let { message ->
                        Text(message, color = Color(0xFF86EFAC), fontSize = 11.sp)
                    }
                }
            }
        }

        if (providers.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MobileSectionHeader("Providers actifs (${providers.size})")
                    Text(
                        text = providers.joinToString(" • ") { it.name },
                        color = Color.White.copy(alpha = 0.84f),
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                }
            }
        }

        if (installed.isNotEmpty()) {
            item { MobileSectionHeader("Extensions installées (${installed.size})") }
            items(installed, key = { "installed_${it.internalName}" }) { ext ->
                val pluginStatus = pluginStatuses[ext.internalName]
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = DoudouSurface,
                    border = BorderStroke(
                        1.dp,
                        if (pluginStatus?.loaded == true) Color(0xFF22C55E).copy(alpha = 0.3f)
                        else if (pluginStatus?.error != null) Color(0xFFEF4444).copy(alpha = 0.35f)
                        else DoudouBorder,
                    ),
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(11.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            PosterImage(
                                url = ext.iconUrl,
                                contentDescription = ext.name,
                                modifier = Modifier.size(42.dp),
                                shape = RoundedCornerShape(12.dp),
                                fallbackIcon = Icons.Default.Extension,
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = ext.name,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    MobilePill("v${ext.version}")
                                }
                                Text(
                                    text = when {
                                        pluginStatus?.loaded == true -> "Chargée • ${providers.count { p -> p.sourcePlugin == ext.filePath }} provider(s)"
                                        pluginStatus?.error != null -> pluginStatus.error
                                        ext.enabled -> "Non chargée"
                                        else -> "Désactivée"
                                    },
                                    color = when {
                                        pluginStatus?.loaded == true -> Color(0xFF86EFAC)
                                        pluginStatus?.error != null -> Color(0xFFFFB4AB)
                                        else -> DoudouMuted
                                    },
                                    fontSize = 10.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Switch(
                                checked = ext.enabled,
                                onCheckedChange = { RepositoryManager.setExtensionEnabled(ext.internalName, it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = DoudouRed,
                                    uncheckedThumbColor = Color(0xFFB0B0B0),
                                    uncheckedTrackColor = DoudouBorder,
                                ),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (pluginStatus?.error != null && ext.enabled) {
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            val ctx = context
                                            scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                                MobilePluginManager.loadExtension(ctx, ext)
                                            }
                                        },
                                    shape = RoundedCornerShape(10.dp),
                                    color = DoudouRed.copy(alpha = 0.18f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Icon(Icons.Default.Refresh, null, tint = Color(0xFFFF8A80), modifier = Modifier.size(13.dp))
                                        Text("Recharger", color = Color(0xFFFF8A80), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    }
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        RepositoryManager.uninstallExtension(ext.internalName)
                                        Toast.makeText(context, "Extension désinstallée", Toast.LENGTH_SHORT).show()
                                    },
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.07f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(Icons.Default.Delete, null, tint = DoudouMuted, modifier = Modifier.size(13.dp))
                                    Text("Désinstaller", color = DoudouMuted, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Rechercher une extension...", color = DoudouMuted, fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = DoudouMuted, modifier = Modifier.size(18.dp)) },
                shape = RoundedCornerShape(15.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DoudouRed,
                    unfocusedBorderColor = DoudouBorder,
                    focusedContainerColor = DoudouSurface,
                    unfocusedContainerColor = DoudouSurface,
                    cursorColor = DoudouRed,
                ),
            )
        }

        if (syncing && catalog.isEmpty()) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator(color = DoudouRed, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
                    Text("Synchronisation des dépôts...", color = DoudouMuted, fontSize = 12.sp)
                }
            }
        } else if (filteredCatalog.isEmpty()) {
            item {
                MobileEmptyState(
                    icon = Icons.Default.Extension,
                    title = if (query.isBlank()) "Aucune extension" else "Aucun résultat",
                    subtitle = if (query.isBlank()) "Synchronise les dépôts ou ajoute un repo.json." else "Essaie un autre nom.",
                    actionLabel = if (query.isBlank()) "Synchroniser" else null,
                    onAction = if (query.isBlank()) {
                        { scope.launch { RepositoryManager.syncCatalog() } }
                    } else null,
                )
            }
        } else {
            item { MobileSectionHeader("Catalogue (${filteredCatalog.size})") }
            items(filteredCatalog, key = { "catalog_${it.plugin.internalName}" }) { entry ->
                CatalogExtensionRow(
                    entry = entry,
                    isInstalling = entry.plugin.internalName in installing,
                    onInstall = {
                        scope.launch {
                            RepositoryManager.installExtension(entry)
                                .onSuccess { installedExt ->
                                    Toast.makeText(
                                        context,
                                        "Extension installée : ${installedExt.name}",
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                                .onFailure { error ->
                                    Toast.makeText(
                                        context,
                                        "Installation impossible : ${error.message}",
                                        Toast.LENGTH_LONG,
                                    ).show()
                                }
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun CatalogExtensionRow(
    entry: RepoPlugin,
    isInstalling: Boolean,
    onInstall: () -> Unit,
) {
    val installed = RepositoryManager.installedFor(entry.plugin.internalName)
    val updateAvailable = installed != null && entry.plugin.version > installed.version
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = DoudouSurface,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PosterImage(
                    url = entry.plugin.iconUrl,
                    contentDescription = entry.plugin.name,
                    modifier = Modifier.size(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    fallbackIcon = Icons.Default.Extension,
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = entry.plugin.name.ifBlank { entry.plugin.internalName },
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        MobilePill("v${entry.plugin.version}")
                        if (!entry.plugin.language.isNullOrBlank()) MobilePill(entry.plugin.language ?: "")
                    }
                    Text(
                        text = entry.plugin.authors.joinToString(", ").ifBlank { entry.repo.name },
                        color = DoudouMuted,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                when {
                    isInstalling -> {
                        CircularProgressIndicator(color = DoudouRed, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                    }
                    updateAvailable -> {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onInstall),
                            shape = RoundedCornerShape(10.dp),
                            color = DoudouRed,
                        ) {
                            Text(
                                "Mettre à jour",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                            )
                        }
                    }
                    installed != null -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF4ADE80), modifier = Modifier.size(15.dp))
                            Text("Installée", color = Color(0xFF4ADE80), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    entry.plugin.status == 0 -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Default.Error, null, tint = DoudouMuted, modifier = Modifier.size(15.dp))
                            Text("Indisponible", color = DoudouMuted, fontSize = 10.sp)
                        }
                    }
                    else -> {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onInstall),
                            shape = RoundedCornerShape(10.dp),
                            color = DoudouRed,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Default.Download, null, tint = Color.White, modifier = Modifier.size(13.dp))
                                Text("Installer", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
            if (!entry.plugin.description.isNullOrBlank()) {
                Text(
                    text = entry.plugin.description ?: "",
                    color = DoudouMuted,
                    fontSize = 10.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
