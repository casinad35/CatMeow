package com.miaoulink.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.miaoulink.ai.ui.MiaouLinkApp
import com.miaoulink.ai.ui.theme.MiaouLinkTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MiaouLinkTheme {
                MiaouLinkApp()
            }
        }
    }
}
