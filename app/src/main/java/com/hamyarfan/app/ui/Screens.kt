package com.hamyarfan.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.hamyarfan.app.AppViewModel
import com.hamyarfan.app.R
import com.hamyarfan.app.data.Catalog
import com.hamyarfan.app.data.CatalogItem
import com.hamyarfan.app.data.SelectedItem
import com.hamyarfan.app.faDigits
import com.hamyarfan.app.fmtQty
import com.hamyarfan.app.normFa
import kotlinx.coroutines.launch

@Composable
private fun BigCard(title: String, subtitle: String, color: Color, badge: Int = 0, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = color)
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(subtitle, color = Color.White.copy(alpha = 0.9f), fontSize = 14.sp)
            }
            if (badge > 0) {
                Box(
                    Modifier.size(34.dp).clip(CircleShape).background(Color.White),
                    contentAlignment = Alignment.Center
                ) { Text(faDigits(badge.toString()), color = color, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
fun HomeScreen(nav: NavController) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))
        Image(
            painterResource(R.drawable.logo), contentDescription = null,
            modifier = Modifier.size(150.dp).clip(RoundedCornerShape(32.dp))
        )
        Spacer(Modifier.height(12.dp))
        Text("همیارفن", fontSize = 34.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(
            "دستیار تخصصی تأسیسات، محاسبه اقلام مصرفی و صدور فاکتور",
            textAlign = TextAlign.Center, color = Color.Gray, fontSize = 14.sp
        )
        Spacer(Modifier.height(28.dp))
        BigCard(
            "محاسبه اقلام مصرفی", "فاضلاب، آب و گرمایش، شیرآلات و رادیاتور",
            MaterialTheme.colorScheme.primary
        ) { nav.navigate("consumables") }
        Spacer(Modifier.height(14.dp))
        BigCard(
            "فاکتور ساز", "ساخت فاکتور با قیمت یا بدون قیمت و خروجی JPG",
            MaterialTheme.colorScheme.secondary
        ) { nav.navigate("invoices") }
    }
}

@Composable
fun ConsumablesScreen(nav: NavController, vm: AppViewModel) {
    val selected by vm.selected.collectAsStateWithLifecycle()
    Scaffold(topBar = { AppBar("محاسبه اقلام مصرفی", { nav.popBackStack() }) }) { pad ->
        Column(
            Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            for (i in 0..2) {
                BigCard(
                    Catalog.names[i], Catalog.descriptions[i], CategoryColors[i],
                    badge = selected.count { it.category == i }
                ) { nav.navigate("category/$i") }
            }
            OutlinedButton(
                onClick = { nav.navigate("selected") },
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) { Text("فهرست اقلام انتخاب‌شده (${faDigits(selected.size.toString())})", fontSize = 16.sp) }
        }
    }
}

@Composable
fun CategoryScreen(nav: NavController, vm: AppViewModel, cat: Int) {
    val flow = remember(cat) { vm.catalog(cat) }
    val catalogItems by flow.collectAsStateWithLifecycle(initialValue = emptyList())
    var query by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf<CatalogItem?>(null) }
    var showNew by remember { mutableStateOf(false) }
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val color = CategoryColors[cat]
    val q = normFa(query)
    val filtered = if (q.isEmpty()) catalogItems else catalogItems.filter { normFa(it.name).contains(q) }

    Scaffold(
        topBar = { AppBar(Catalog.names[cat], { nav.popBackStack() }, color) },
        snackbarHost = { SnackbarHost(snack) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showNew = true },
                containerColor = color,
                contentColor = Color.White,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("کالای جدید") }
            )
        }
    ) { pad ->
        Column(Modifier.padding(pad).padding(horizontal = 12.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("جست‌وجوی نام کالا") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
            )
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 96.dp)
            ) {
                if (filtered.isEmpty()) {
                    item {
                        Text(
                            "کالایی پیدا نشد. با دکمه «کالای جدید» آن را اضافه کنید.",
                            color = Color.Gray, modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                items(filtered, key = { it.id }) { item ->
                    Card(
                        onClick = { picked = item },
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Row(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
                                Text(item.name, fontWeight = FontWeight.Medium)
                                Text("واحد: ${item.unit}", color = Color.Gray, fontSize = 12.sp)
                            }
                            if (item.isCustom) {
                                IconButton(onClick = { vm.deleteCatalog(item) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف از فهرست", tint = Color.Gray)
                                }
                            }
                            Icon(Icons.Default.Add, contentDescription = "افزودن", tint = color)
                        }
                    }
                }
            }
        }
    }

    picked?.let { p ->
        ItemDialog(
            title = p.name, initName = p.name, initUnit = p.unit,
            onDismiss = { picked = null },
            onConfirm = { n, qty, u, _ ->
                vm.addSelected(cat, n, qty, u)
                picked = null
                scope.launch { snack.showSnackbar("اضافه شد: $n") }
            }
        )
    }
    if (showNew) {
        ItemDialog(
            title = "کالای جدید", initName = q,
            onDismiss = { showNew = false },
            onConfirm = { n, qty, u, _ ->
                vm.addCustomCatalog(cat, n, u)
                vm.addSelected(cat, n, qty, u)
                showNew = false
                scope.launch { snack.showSnackbar("کالای جدید اضافه شد: $n") }
            }
        )
    }
}

@Composable
fun SelectedScreen(nav: NavController, vm: AppViewModel) {
    val selected by vm.selected.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<SelectedItem?>(null) }
    var confirmClear by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            AppBar("اقلام انتخاب‌شده", { nav.popBackStack() }) {
                if (selected.isNotEmpty()) {
                    IconButton(onClick = { confirmClear = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "پاک‌کردن همه")
                    }
                }
            }
        },
        bottomBar = {
            Surface(shadowElevation = 8.dp) {
                Button(
                    onClick = { vm.startNewDraft(true) { nav.navigate("editor") } },
                    enabled = selected.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().padding(12.dp).height(52.dp)
                ) { Text("تبدیل به فاکتور", fontSize = 17.sp) }
            }
        }
    ) { pad ->
        if (selected.isEmpty()) {
            Box(Modifier.padding(pad).fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("هنوز کالایی انتخاب نشده است.", color = Color.Gray)
            }
        } else {
            val groups = selected.groupBy { it.category }
            LazyColumn(
                Modifier.padding(pad).padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                groups.forEach { (cat, list) ->
                    item(key = "h$cat") {
                        Surface(color = CategoryColors[cat], shape = RoundedCornerShape(10.dp)) {
                            Text(
                                Catalog.names[cat], color = Color.White, fontWeight = FontWeight.Bold,
                                modifier = Modifier.fillMaxWidth().padding(10.dp)
                            )
                        }
                    }
                    items(list, key = { it.id }) { s ->
                        Card(
                            Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Row(Modifier.padding(start = 14.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                                    Text(s.name, fontWeight = FontWeight.Medium)
                                    Text("${fmtQty(s.quantity)} ${s.unit}", color = Color.Gray, fontSize = 13.sp)
                                }
                                IconButton(onClick = { editing = s }) {
                                    Icon(Icons.Default.Edit, contentDescription = "ویرایش")
                                }
                                IconButton(onClick = { vm.deleteSelected(s) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editing?.let { s ->
        ItemDialog(
            title = "ویرایش قلم", initName = s.name, initQty = fmtQty(s.quantity), initUnit = s.unit,
            onDismiss = { editing = null },
            onConfirm = { n, qty, u, _ ->
                vm.updateSelected(s.copy(name = n, quantity = qty, unit = u))
                editing = null
            }
        )
    }
    if (confirmClear) {
        ConfirmDialog(
            "همه اقلام انتخاب‌شده پاک شود؟",
            onConfirm = { vm.clearSelected(); confirmClear = false },
            onDismiss = { confirmClear = false }
        )
    }
}
