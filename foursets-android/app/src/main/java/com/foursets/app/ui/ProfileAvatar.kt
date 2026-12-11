package com.foursets.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.foursets.app.data.Avatar
import com.foursets.app.data.Sex

/**
 * The person's profile picture: their assigned avatar, cropped to a circle, or the
 * outlined placeholder when none is assigned or the stored id is unknown.
 */
@Composable
fun ProfileAvatar(id: String?, size: Dp, modifier: Modifier = Modifier, placeholderSize: Dp = size) {
    val avatar = Avatar.of(id)
    if (avatar == null) {
        Icon(Icons.Outlined.AccountCircle, null, tint = Brand.ink, modifier = modifier.size(placeholderSize))
    } else {
        Image(
            painterResource(avatar.drawable), contentDescription = null, contentScale = ContentScale.Crop,
            modifier = modifier.size(size).clip(CircleShape),
        )
    }
}

/** A row of avatars to choose from, for the sex given (or all of them). */
@Composable
fun AvatarPicker(selected: String?, sex: Sex?, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    val choices = Avatar.choices(sex)
    val scroll = rememberScrollState()
    val step = with(LocalDensity.current) { (62.dp + 10.dp).roundToPx() }
    // Open with the current avatar in view.
    LaunchedEffect(Unit) {
        val index = choices.indexOfFirst { it.id == selected }
        if (index > 0) scroll.scrollTo(((index - 1) * step).coerceAtMost(scroll.maxValue))
    }
    Row(
        modifier.horizontalScroll(scroll).padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        choices.forEachIndexed { index, avatar ->
            val chosen = avatar.id == selected
            val ring by animateColorAsState(if (chosen) Brand.ink else Color.Transparent, tween(200), label = "avatarRing")
            val inner by animateDpAsState(if (chosen) 52.dp else 62.dp, tween(240, easing = Motion.Emphasized), label = "avatarInset")
            Box(
                Modifier.size(62.dp).clip(CircleShape)
                    .border(2.5.dp, ring, CircleShape)
                    .pressable(role = Role.RadioButton) { onSelect(avatar.id) }
                    .semantics { this.selected = chosen; contentDescription = "Avatar ${index + 1} of ${choices.size}" },
                contentAlignment = Alignment.Center,
            ) { ProfileAvatar(avatar.id, inner) }
        }
    }
}
