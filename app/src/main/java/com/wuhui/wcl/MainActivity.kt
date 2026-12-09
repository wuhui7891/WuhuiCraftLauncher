package com.wuhui.wcl

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.wuhui.wcl.ui.WclRoot
import com.wuhui.wcl.ui.theme.WclTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WclTheme {
                WclRoot()
            }
        }
    }
}
