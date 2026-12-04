package com.ahmedadeltito.catalog

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.ahmedadeltito.catalog.ui.nav.AppNavigation
import com.ahmedadeltito.catalog.ui.theme.CatalogTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val component = (application as CatalogApp).component

        setContent {
            CatalogTheme {
                AppNavigation(component = component)
            }
        }
    }
}
