package com.lrhsoft.shifterclone.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lrhsoft.shifterclone.model.Shift
import com.lrhsoft.shifterclone.ui.theme.LocalTxandakaColors
import com.lrhsoft.shifterclone.ui.theme.shiftTint
import com.lrhsoft.shifterclone.ui.theme.shiftOnTint

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ShiftChip(
    shift: Shift,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(999.dp)
    val extra = LocalTxandakaColors.current
    val dark = extra.darkTheme
    Box(
        modifier = modifier
            .clip(shape)
            .background(shiftTint(shift.toComposeColor(), dark))
            .border(
                width = if (isSelected) 2.5.dp else 1.dp,
                color = if (isSelected) extra.monthOutline else MaterialTheme.colorScheme.outlineVariant,
                shape = shape
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = "${shift.abbreviation} · ${shift.name}",
            color = shiftOnTint(shift.toComposeColor(), dark),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
