package com.hamyarfan.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** رنگ هر دسته: فاضلاب، آب و گرمایش، شیرآلات و رادیاتور */
val CategoryColors = listOf(Color(0xFF6D4C41), Color(0xFF1976D2), Color(0xFFEF6C00))

@Composable
fun HamyarTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color(0xFF1565C0),
            secondary = Color(0xFFEF6C00),
            background = Color(0xFFF4F7FB),
            surface = Color.White
        ),
        content = content
    )
}
