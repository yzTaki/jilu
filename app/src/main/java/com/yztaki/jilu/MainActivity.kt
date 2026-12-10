package com.yztaki.jilu

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yztaki.jilu.ui.SubscriptionApp
import com.yztaki.jilu.ui.SubscriptionViewModel
import com.yztaki.jilu.ui.UpcomingScreenPreview

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: SubscriptionViewModel = viewModel()
            SubscriptionApp(viewModel = viewModel)
        }
    }
}

@Preview(showBackground = true, showSystemUi = true, name = "记录 · 即将到来")
@Composable
fun MainActivityPreview() {
    UpcomingScreenPreview()
}
