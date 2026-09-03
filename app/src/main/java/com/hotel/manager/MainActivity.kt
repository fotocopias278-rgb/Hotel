package com.hotel.manager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.hotel.manager.ui.navigation.HotelManagerApp
import com.hotel.manager.ui.theme.HotelTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            HotelTheme {
                HotelManagerApp()
            }
        }
    }
}
