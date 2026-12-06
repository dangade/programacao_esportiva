package br.com.esportesnatv.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.esportesnatv.domain.model.BroadcastChannel
import br.com.esportesnatv.domain.model.BroadcastType
import br.com.esportesnatv.ui.theme.LocalEsportesColors

@Composable
fun ChannelBadge(
    channel: BroadcastChannel,
    modifier: Modifier = Modifier,
    clickableLink: Boolean = true
) {
    val colors = LocalEsportesColors.current
    val context = LocalContext.current

    val (accent, icon) = when (channel.type) {
        BroadcastType.TV_ABERTA -> colors.tvAbertaBlue to Icons.Rounded.Tv
        BroadcastType.TV_FECHADA -> colors.tvFechadaAmber to Icons.Rounded.LiveTv
        BroadcastType.YOUTUBE -> colors.youtubeRed to Icons.Rounded.PlayArrow
        BroadcastType.STREAMING -> colors.streamingPurple to Icons.Rounded.Public
    }

    val bg = accent.copy(alpha = if (colors.isDark) 0.14f else 0.10f)
    val border = accent.copy(alpha = 0.35f)
    val hasLink = clickableLink && !channel.url.isNullOrBlank()

    Surface(
        modifier = modifier.then(
            if (hasLink) {
                Modifier.clickable {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(channel.url)))
                    }
                }
            } else {
                Modifier
            }
        ),
        shape = RoundedCornerShape(6.dp),
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = channel.type.label,
                tint = accent,
                modifier = Modifier.size(11.dp)
            )
            Text(
                text = if (channel.isYouTube && !channel.name.contains("youtube", ignoreCase = true)) {
                    "${channel.name} • YT"
                } else {
                    channel.name
                },
                color = if (colors.isDark) Color(0xFFF4F4F5) else Color(0xFF18181B),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChannelBadgeRow(
    channels: List<BroadcastChannel>,
    modifier: Modifier = Modifier
) {
    val colors = LocalEsportesColors.current
    if (channels.isEmpty()) {
        Text(
            text = "Transmissão a confirmar",
            color = colors.textMuted,
            fontSize = 11.sp,
            modifier = modifier
        )
        return
    }
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        channels.forEach { channel ->
            ChannelBadge(channel = channel)
        }
    }
}
