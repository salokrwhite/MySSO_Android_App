package com.XiaoBaiAccount.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.XiaoBaiAccount.mobile.ui.app.MySSOApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MySSOApp()
        }
    }
}

