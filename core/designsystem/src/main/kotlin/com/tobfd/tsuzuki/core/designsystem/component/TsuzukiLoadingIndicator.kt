package com.tobfd.tsuzuki.core.designsystem.component

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.tobfd.tsuzuki.core.designsystem.preview.ThemePreviews
import com.tobfd.tsuzuki.core.designsystem.preview.TsuzukiPreview

/**
 * The M3 Expressive loading indicator (shapes morphing in `primary`) for a screen or section that
 * is loading. Buttons keep their small circular spinner ([ProgressButton]). TalkBack reads it as an
 * indeterminate progress bar.
 *
 * `LoadingIndicator` is still experimental in material3 1.5.0, so it is opted in here and nowhere
 * else.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TsuzukiLoadingIndicator(modifier: Modifier = Modifier) {
    LoadingIndicator(modifier = modifier)
}

@ThemePreviews
@Composable
private fun TsuzukiLoadingIndicatorPreview() {
    TsuzukiPreview {
        TsuzukiLoadingIndicator()
    }
}
