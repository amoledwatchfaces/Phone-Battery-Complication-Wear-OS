package com.weartools.phonebattcomp.ui.components

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Shop2
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.weartools.phonebattcomp.BuildConfig
import com.weartools.phonebattcomp.R

private const val WEBSITE_HOST = "amoledwatchfaces.com"
private const val WEBSITE = "https://$WEBSITE_HOST"
private const val PRIVACY_URL = "$WEBSITE/apps/privacy/phonebatterycomplication"
private const val SUPPORT_EMAIL = "support@amoledwatchfaces.com"
private const val TELEGRAM_DISCUSSION = "https://t.me/amoledwatchfacesChat"
private const val PLAY_STORE_DEV_URI = "market://dev?id=5591589606735981545"
private const val PLAY_STORE_DEV_WEB = "https://play.google.com/store/apps/dev?id=5591589606735981545"

private val socialLinks = listOf(
    Triple(R.string.about_telegram_announcements, R.drawable.social_telegram_2, "https://t.me/amoledwatchfaces"),
    Triple(R.string.info_github, R.drawable.social_github, "https://github.com/amoledwatchfaces"),
    Triple(R.string.about_facebook, R.drawable.social_facebook, "https://www.facebook.com/amoledwatchfaces"),
    Triple(R.string.about_x, R.drawable.social_x, "https://x.com/amoledwfs")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AboutLinks(
    onRateApp: () -> Unit
) {
    val context = LocalContext.current

    fun openLink(intent: Intent, fallbackUrl: String? = null) {
        try {
            context.startActivity(intent)
            return
        } catch (_: ActivityNotFoundException) {
            if (fallbackUrl != null) {
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, fallbackUrl.toUri()))
                    return
                } catch (_: ActivityNotFoundException) {
                    // Fall through to toast
                }
            }
        }
        Toast.makeText(context, R.string.about_link_open_failed, Toast.LENGTH_SHORT).show()
    }

    fun openPlayStoreListing() {
        openLink(
            Intent(Intent.ACTION_VIEW, BuildConfig.PLAY_STORE_APP_URI.toUri())
                .setPackage("com.android.vending"),
            fallbackUrl = "https://play.google.com/store/apps/details?id=${BuildConfig.APPLICATION_ID}"
        )
    }

    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = colors.secondaryContainer)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.social_telegram_2),
                        contentDescription = null,
                        modifier = Modifier.size(28.dp),
                        tint = colors.onSecondaryContainer
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.about_telegram_community),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSecondaryContainer
                        )
                        Text(
                            text = stringResource(R.string.about_telegram_description),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSecondaryContainer.copy(alpha = 0.78f)
                        )
                    }
                }
                Button(
                    onClick = { openLink(Intent(Intent.ACTION_VIEW, TELEGRAM_DISCUSSION.toUri())) },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(stringResource(R.string.about_join_discussion))
                }
            }
        }

        val rowCount = 6
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
        ) {
            AboutListRow(
                index = 0,
                count = rowCount,
                title = stringResource(R.string.leave_review),
                subtitle = stringResource(R.string.about_review_subtitle),
                icon = Icons.Rounded.Star,
                onClick = onRateApp
            )
            AboutListRow(
                index = 1,
                count = rowCount,
                title = stringResource(R.string.about_portfolio_title),
                subtitle = stringResource(R.string.about_portfolio_subtitle),
                icon = Icons.Rounded.Shop2,
                showExternalIcon = true
            ) {
                openLink(
                    Intent(Intent.ACTION_VIEW, PLAY_STORE_DEV_URI.toUri()),
                    fallbackUrl = PLAY_STORE_DEV_WEB
                )
            }
            AboutListRow(
                index = 2,
                count = rowCount,
                title = stringResource(R.string.info_website),
                subtitle = WEBSITE_HOST,
                icon = Icons.Rounded.Language,
                showExternalIcon = true
            ) {
                openLink(Intent(Intent.ACTION_VIEW, WEBSITE.toUri()))
            }
            AboutListRow(
                index = 3,
                count = rowCount,
                title = stringResource(R.string.privacy),
                subtitle = "$WEBSITE_HOST/apps/privacy/phonebatterycomplication",
                icon = Icons.Rounded.Policy,
                showExternalIcon = true
            ) {
                openLink(Intent(Intent.ACTION_VIEW, PRIVACY_URL.toUri()))
            }
            AboutListRow(
                index = 4,
                count = rowCount,
                title = stringResource(R.string.about_email_support),
                subtitle = SUPPORT_EMAIL,
                icon = Icons.Rounded.Email,
                showExternalIcon = true
            ) {
                openLink(
                    Intent(Intent.ACTION_SENDTO, "mailto:$SUPPORT_EMAIL".toUri()),
                    fallbackUrl = "$WEBSITE/contact"
                )
            }
            AboutListRow(
                index = 5,
                count = rowCount,
                title = stringResource(R.string.version),
                subtitle = BuildConfig.VERSION_NAME,
                icon = Icons.Rounded.Info,
                onClick = ::openPlayStoreListing
            )
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            socialLinks.forEach { (labelRes, iconRes, url) ->
                val label = stringResource(labelRes)
                TooltipBox(
                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                    tooltip = { PlainTooltip { Text(label) } },
                    state = rememberTooltipState()
                ) {
                    IconButton(
                        onClick = { openLink(Intent(Intent.ACTION_VIEW, url.toUri())) },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            painter = painterResource(iconRes),
                            contentDescription = label,
                            modifier = Modifier.size(24.dp),
                            tint = colors.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutListRow(
    index: Int,
    count: Int,
    title: String,
    subtitle: String,
    icon: ImageVector,
    showExternalIcon: Boolean = false,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        modifier = Modifier.fillMaxWidth(),
        colors = ListItemDefaults.segmentedColors(
            containerColor = colors.surfaceContainerHigh,
            supportingContentColor = colors.onSurfaceVariant.copy(alpha = 0.82f)
        ),
        leadingContent = { Icon(icon, contentDescription = null) },
        supportingContent = { Text(subtitle, style = MaterialTheme.typography.bodySmall) },
        trailingContent = if (showExternalIcon) {
            { Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null) }
        } else null
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium)
    }
}
