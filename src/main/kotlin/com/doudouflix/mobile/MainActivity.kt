package com.doudouflix.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import com.doudouflix.mobile.ui.DoudouFlixApp
import com.doudouflix.mobile.ui.theme.DoudouFlixTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent {
            DoudouFlixTheme {
                DoudouFlixApp()
            }
        }
    }
}
