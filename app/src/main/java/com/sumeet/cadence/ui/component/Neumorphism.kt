package com.sumeet.cadence.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sumeet.cadence.ui.theme.cadenceSurface

/**
 * Legacy shim — existing screens import cadenceSurface from this package.
 * Delegates to the new theme-aware implementation in NeumorphicModifiers.kt.
 * Screens will be migrated to AppCard gradually.
 */
@Composable
fun Modifier.cadenceSurface(
    cornerRadius: Dp = 16.dp,
    elevation: Dp = 8.dp,
    backgroundColor: Color? = null
): Modifier = this.cadenceSurface(cornerRadius = cornerRadius, elevation = elevation)
