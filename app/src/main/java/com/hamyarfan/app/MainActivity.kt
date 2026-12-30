package com.hamyarfan.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.hamyarfan.app.ui.CategoryScreen
import com.hamyarfan.app.ui.ConsumablesScreen
import com.hamyarfan.app.ui.HamyarTheme
import com.hamyarfan.app.ui.HomeScreen
import com.hamyarfan.app.ui.InvoiceEditorScreen
import com.hamyarfan.app.ui.InvoiceListScreen
import com.hamyarfan.app.ui.SelectedScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            HamyarTheme {
                // کل برنامه فارسی و راست‌چین است
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    AppRoot()
                }
            }
        }
    }
}

@Composable
fun AppRoot() {
    val nav = rememberNavController()
    val vm: AppViewModel = viewModel()
    NavHost(navController = nav, startDestination = "home") {
        composable("home") { HomeScreen(nav) }
        composable("consumables") { ConsumablesScreen(nav, vm) }
        composable(
            "category/{id}",
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) { entry -> CategoryScreen(nav, vm, entry.arguments?.getInt("id") ?: 0) }
        composable("selected") { SelectedScreen(nav, vm) }
        composable("invoices") { InvoiceListScreen(nav, vm) }
        composable("editor") { InvoiceEditorScreen(nav, vm) }
    }
}
