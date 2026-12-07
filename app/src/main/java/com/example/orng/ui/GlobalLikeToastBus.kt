package com.example.orng.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class LikeToastEvent(
    val id: Long = 0L,
    val liked: Boolean = true,
    val trackTitle: String = ""
)

object GlobalLikeToastBus {
    private val _event = MutableStateFlow<LikeToastEvent?>(null)
    val event = _event.asStateFlow()

    fun emit(liked: Boolean, trackTitle: String) {
        _event.value = LikeToastEvent(System.currentTimeMillis(), liked, trackTitle)
    }

    fun clear() {
        _event.value = null
    }
}

@Composable
fun GlobalTopLikeToastOverlay(modifier: Modifier = Modifier) {
    val tokens = LocalOrngTokens.current
    val evt by GlobalLikeToastBus.event.collectAsState()

    LaunchedEffect(evt?.id) {
        if (evt != null) {
            delay(1_900L)
            GlobalLikeToastBus.clear()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 10.dp, start = 16.dp, end = 16.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = evt != null,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut()
        ) {
            val current = evt ?: return@AnimatedVisibility
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (current.liked) Color(0xFFCCFF00) else Color(0xFF1A1D28))
                    .border(2.5.dp, Color.Black, RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (current.liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = null,
                    tint = if (current.liked) Color(0xFFFF2E6C) else Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (current.liked) {
                        "LIKED • ${current.trackTitle.take(28)}"
                    } else {
                        "REMOVED FROM LIKED • ${current.trackTitle.take(24)}"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = tokens.monoFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = if (current.liked) Color.Black else Color.White,
                    maxLines = 1
                )
            }
        }
    }
}
