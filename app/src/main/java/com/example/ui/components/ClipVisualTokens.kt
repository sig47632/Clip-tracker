package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SentimentVerySatisfied
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.ClipCategory
import com.example.data.ClipPlatform
import com.example.data.ClipStatus
import com.example.ui.theme.CatHoror
import com.example.ui.theme.CatHororBg
import com.example.ui.theme.CatLucu
import com.example.ui.theme.CatLucuBg
import com.example.ui.theme.CatMeme
import com.example.ui.theme.CatMemeBg
import com.example.ui.theme.CatRage
import com.example.ui.theme.CatRageBg
import com.example.ui.theme.StatusDraft
import com.example.ui.theme.StatusDraftBg
import com.example.ui.theme.StatusEdit
import com.example.ui.theme.StatusEditBg
import com.example.ui.theme.StatusPosted
import com.example.ui.theme.StatusPostedBg
import com.example.ui.theme.StatusReady
import com.example.ui.theme.StatusReadyBg

data class BadgeColors(
    val content: Color,
    val container: Color
)

fun ClipStatus.colors(): BadgeColors = when (this) {
    ClipStatus.DRAFT -> BadgeColors(StatusDraft, StatusDraftBg)
    ClipStatus.EDIT -> BadgeColors(StatusEdit, StatusEditBg)
    ClipStatus.READY -> BadgeColors(StatusReady, StatusReadyBg)
    ClipStatus.POSTED -> BadgeColors(StatusPosted, StatusPostedBg)
}

fun ClipStatus.icon(): ImageVector = when (this) {
    ClipStatus.DRAFT -> Icons.Rounded.Notes
    ClipStatus.EDIT -> Icons.Rounded.Edit
    ClipStatus.READY -> Icons.Rounded.CheckCircle
    ClipStatus.POSTED -> Icons.Rounded.Public
}

fun ClipCategory.colors(): BadgeColors = when (this) {
    ClipCategory.LUCU -> BadgeColors(CatLucu, CatLucuBg)
    ClipCategory.HOROR -> BadgeColors(CatHoror, CatHororBg)
    ClipCategory.RAGE -> BadgeColors(CatRage, CatRageBg)
    ClipCategory.MEME -> BadgeColors(CatMeme, CatMemeBg)
}

fun ClipCategory.icon(): ImageVector = when (this) {
    ClipCategory.LUCU -> Icons.Rounded.SentimentVerySatisfied
    ClipCategory.HOROR -> Icons.Rounded.VisibilityOff
    ClipCategory.RAGE -> Icons.Rounded.LocalFireDepartment
    ClipCategory.MEME -> Icons.Rounded.EmojiEmotions
}

fun ClipPlatform.icon(): ImageVector = when (this) {
    ClipPlatform.TIKTOK -> Icons.Rounded.Whatshot
    ClipPlatform.REELS -> Icons.Rounded.AutoAwesome
    ClipPlatform.SHORTS -> Icons.Rounded.PlayCircle
}
