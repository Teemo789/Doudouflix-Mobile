package com.doudouflix.mobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.doudouflix.mobile.ui.MobileTab
import com.doudouflix.mobile.ui.theme.DoudouBorder
import com.doudouflix.mobile.ui.theme.DoudouMuted
import com.doudouflix.mobile.ui.theme.DoudouRed
import com.doudouflix.mobile.ui.theme.DoudouSurface
import java.util.Locale

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 Mo"
    val kb = 1024.0
    val mb = kb * kb
    val gb = mb * kb
    return when {
        bytes >= gb -> String.format(Locale.US, "%.2f Go", bytes / gb)
        bytes >= mb -> String.format(Locale.US, "%.0f Mo", bytes / mb)
        else -> String.format(Locale.US, "%.0f Ko", bytes / kb)
    }
}

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "--:--"
    val totalSeconds = ms / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    else String.format(Locale.US, "%d:%02d", minutes, seconds)
}

@Composable
fun PosterImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(16.dp),
    fallbackIcon: ImageVector = Icons.Default.VideoLibrary,
) {
    val context = LocalPlatformContext.current
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF2A0A0D), Color(0xFF120607), Color(0xFF080808)),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(url)
                    .crossfade(false)
                    .build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = fallbackIcon,
                contentDescription = contentDescription,
                tint = Color.White.copy(alpha = 0.35f),
                modifier = Modifier.size(32.dp),
            )
        }
    }
}

@Composable
fun MobileSectionHeader(
    title: String,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            fontWeight = FontWeight.Bold,
        )
        if (!action.isNullOrBlank()) {
            Text(
                text = action,
                color = DoudouRed,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onAction?.invoke() }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
fun MobilePill(
    text: String,
    containerColor: Color = Color.White.copy(alpha = 0.10f),
    contentColor: Color = Color.White.copy(alpha = 0.86f),
) {
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = containerColor,
    ) {
        Text(
            text = text,
            color = contentColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
        )
    }
}

@Composable
fun MobileLoadingState(
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CircularProgressIndicator(color = DoudouRed, strokeWidth = 3.dp, modifier = Modifier.size(30.dp))
        Text(text = label, color = DoudouMuted, fontSize = 12.sp)
    }
}

@Composable
fun MobileEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = DoudouMuted,
            modifier = Modifier.size(42.dp),
        )
        Text(
            text = title,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
        )
        Text(
            text = subtitle,
            color = DoudouMuted,
            fontSize = 12.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        if (actionLabel != null) {
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onAction?.invoke() },
                shape = RoundedCornerShape(12.dp),
                color = DoudouRed,
            ) {
                Text(
                    text = actionLabel,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                )
            }
        }
    }
}

@Composable
fun MobileTopBar(
    title: String,
    subtitle: String? = null,
    showBack: Boolean,
    onBack: () -> Unit,
    onSearch: (() -> Unit)? = null,
    onSettings: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showBack) {
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.07f),
                modifier = Modifier.size(38.dp),
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Retour",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(DoudouRed, Color(0xFF8B0009)))),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "D",
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 22.sp,
                )
            }
        }
        Column(modifier = Modifier.weight(1f).padding(start = 11.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!showBack) {
                    Box(
                        modifier = Modifier
                            .padding(start = 7.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF4ADE80)),
                    )
                }
            }
            Text(
                text = subtitle ?: "DOUDOUFLIX MOBILE",
                style = MaterialTheme.typography.labelSmall,
                color = DoudouMuted,
                letterSpacing = 1.4.sp,
                maxLines = 1,
            )
        }
        if (onSearch != null) {
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.07f),
                modifier = Modifier.size(38.dp),
            ) {
                IconButton(onClick = onSearch) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Rechercher",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
        if (onSettings != null) {
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.07f),
                modifier = Modifier
                    .padding(start = if (onSearch != null) 8.dp else 0.dp)
                    .size(38.dp),
            ) {
                IconButton(onClick = onSettings) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Réglages",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
    }
}

private fun tabLabel(tab: MobileTab): String = when (tab) {
    MobileTab.HOME -> "Accueil"
    MobileTab.SEARCH -> "Recherche"
    MobileTab.DOWNLOADS -> "Hors-ligne"
    MobileTab.LIBRARY -> "Ma Liste"
    MobileTab.SETTINGS -> "Réglages"
}

private fun tabIcon(tab: MobileTab): ImageVector = when (tab) {
    MobileTab.HOME -> Icons.Default.Home
    MobileTab.SEARCH -> Icons.Default.Search
    MobileTab.DOWNLOADS -> Icons.Default.CloudOff
    MobileTab.LIBRARY -> Icons.Default.VideoLibrary
    MobileTab.SETTINGS -> Icons.Default.Settings
}

@Composable
fun MobileBottomBar(
    selectedTab: MobileTab,
    onSelect: (MobileTab) -> Unit,
) {
    Surface(
        color = Color(0xFF090909).copy(alpha = 0.98f),
        tonalElevation = 0.dp,
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.07f)),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MobileTab.entries.forEach { tab ->
                    val selected = tab == selectedTab
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelect(tab) }
                            .background(if (selected) DoudouRed.copy(alpha = 0.16f) else Color.Transparent)
                            .padding(vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = tabIcon(tab),
                            contentDescription = tabLabel(tab),
                            tint = if (selected) DoudouRed else DoudouMuted,
                            modifier = Modifier.size(21.dp),
                        )
                        Text(
                            text = tabLabel(tab),
                            color = if (selected) Color.White else DoudouMuted,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MobileChipRow(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelect(option) },
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) DoudouRed else DoudouSurface,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (isSelected) DoudouRed else DoudouBorder,
                ),
            ) {
                Text(
                    text = option,
                    color = if (isSelected) Color.White else DoudouMuted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun SettingsLabel(text: String) {
    Text(
        text = text.uppercase(),
        color = DoudouMuted,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        modifier = Modifier.padding(top = 4.dp, start = 2.dp),
    )
}

@Composable
fun MobileDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .height(1.dp)
            .background(Color.White.copy(alpha = 0.06f)),
    )
}
