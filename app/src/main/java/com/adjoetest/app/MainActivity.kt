package com.adjoetest.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.adjoetest.app.ui.OrderTrackingRoute
import com.adjoetest.app.ui.OrderTrackingViewModel
import com.adjoetest.app.ui.theme.QuickBiteTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val gateway = (application as QuickBiteApp).container.playtimeGateway

        setContent {
            QuickBiteTheme {
                val viewModel: OrderTrackingViewModel = viewModel(
                    factory = OrderTrackingViewModel.factory(gateway),
                )
                OrderTrackingRoute(viewModel = viewModel)
            }
        }
    }
}
