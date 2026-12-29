package com.thekalpeshpawar.recap.core.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** The Material bottom sheet drag handle with a touch area 48 dp wide around its 32 dp pill. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SheetDragHandle() {
    BottomSheetDefaults.DragHandle(modifier = Modifier.padding(horizontal = 8.dp))
}
