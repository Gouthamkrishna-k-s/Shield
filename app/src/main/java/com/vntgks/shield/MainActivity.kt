package com.vntgks.shield

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import com.vntgks.shield.HomeScreen
import com.vntgks.shield.ui.theme.ShieldTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            ShieldTheme {
                // HomeScreen is accessible directly if it is in the
                // com.vntgks.shield package
                AppNavigation()
            }
        }
    }
}


