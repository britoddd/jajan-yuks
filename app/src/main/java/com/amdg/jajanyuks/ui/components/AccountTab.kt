package com.amdg.jajanyuks.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.amdg.jajanyuks.JajanYuksApp
import com.amdg.jajanyuks.R
import com.amdg.jajanyuks.data.UserProfile
import com.amdg.jajanyuks.domain.RatingSummary
import com.amdg.jajanyuks.domain.Role
import com.amdg.jajanyuks.ui.theme.JajanTheme
import com.amdg.jajanyuks.ui.theme.Spacing

/** Shared Account tab showing the signed-in profile and optional seller rating. */
@Composable
fun AccountTab(
    rating: RatingSummary? = null,
    showRating: Boolean = false,
) {
    val users = (LocalContext.current.applicationContext as JajanYuksApp).container.userRepository
    var profile by remember { mutableStateOf<UserProfile?>(null) }
    LaunchedEffect(Unit) { profile = runCatching { users.currentProfile() }.getOrNull() }

    Column(
        modifier = Modifier.fillMaxSize().padding(Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(Spacing.md))
        JajanLogo(size = 96.dp)
        JajanCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(
                    profile?.name?.ifBlank { null } ?: stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium,
                )
                profile?.email?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                profile?.role?.let { role ->
                    StatusBadge(
                        text = stringResource(if (role == Role.SELLER) R.string.role_seller else R.string.role_buyer),
                        textColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                    )
                }
                if (showRating) {
                    Text(stringResource(R.string.seller_rating_title), style = MaterialTheme.typography.titleSmall)
                    RatingSummaryText(rating)
                }
            }
        }
    }
}

/** Red exit-door item in the bottom NavigationBar. */
@Composable
fun RowScope.LogoutNavItem(onClick: () -> Unit) {
    val red = JajanTheme.extra.closed
    NavigationBarItem(
        selected = false,
        onClick = onClick,
        icon = { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = stringResource(R.string.logout)) },
        label = { Text(stringResource(R.string.logout)) },
        colors = NavigationBarItemDefaults.colors(
            unselectedIconColor = red,
            unselectedTextColor = red,
        ),
    )
}

/** Confirmation dialog before signing out, or a reminder to stop live selling first. */
@Composable
fun LogoutConfirmDialog(
    isLiveBlocked: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    if (isLiveBlocked) {
        AlertDialog(
            onDismissRequest = onDismiss,
            text = { Text(stringResource(R.string.account_stop_live_hint)) },
            confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.ok)) } },
        )
    } else {
        AlertDialog(
            onDismissRequest = onDismiss,
            text = { Text(stringResource(R.string.logout_confirm_title)) },
            confirmButton = {
                TextButton(onClick = onConfirm) {
                    Text(stringResource(R.string.logout), color = JajanTheme.extra.closed)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}
