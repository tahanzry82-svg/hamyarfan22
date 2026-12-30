package com.hamyarfan.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.hamyarfan.app.AppViewModel
import com.hamyarfan.app.DraftItem
import com.hamyarfan.app.enDigits
import com.hamyarfan.app.export.ImageExport
import com.hamyarfan.app.export.InvoiceRenderer
import com.hamyarfan.app.faDigits
import com.hamyarfan.app.fmtMoney
import com.hamyarfan.app.fmtQty
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun InvoiceListScreen(nav: NavController, vm: AppViewModel) {
    val invoices by vm.invoices.collectAsStateWithLifecycle()
    val selected by vm.selected.collectAsStateWithLifecycle()
    var deleteId by remember { mutableStateOf<Long?>(null) }

    Scaffold(
        topBar = { AppBar("فاکتور ساز", { nav.popBackStack() }, MaterialTheme.colorScheme.secondary) }
    ) { pad ->
        Column(Modifier.padding(pad).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = { vm.startNewDraft(false) { nav.navigate("editor") } },
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Text("  ساخت فاکتور از ابتدا", fontSize = 16.sp)
            }
            OutlinedButton(
                onClick = { vm.startNewDraft(true) { nav.navigate("editor") } },
                enabled = selected.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text("انتقال از اقلام مصرفی (${faDigits(selected.size.toString())} قلم)", fontSize = 16.sp) }

            Text("فاکتورهای ذخیره‌شده", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
            if (invoices.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("هنوز فاکتوری ذخیره نشده است.", color = Color.Gray)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(invoices, key = { it.id }) { inv ->
                        Card(
                            onClick = { vm.openInvoice(inv.id) { nav.navigate("editor") } },
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Row(Modifier.padding(start = 14.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
                                    Text(
                                        "فاکتور ${faDigits(inv.number)}" +
                                            if (inv.customerName.isNotBlank()) " - ${inv.customerName}" else "",
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        inv.date + if (inv.withPrice) "  |  با قیمت" else "  |  بدون قیمت",
                                        color = Color.Gray, fontSize = 12.sp
                                    )
                                }
                                IconButton(onClick = { deleteId = inv.id }) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    deleteId?.let { id ->
        ConfirmDialog(
            "این فاکتور حذف شود؟",
            onConfirm = { vm.deleteInvoice(id); deleteId = null },
            onDismiss = { deleteId = null }
        )
    }
}

@Composable
fun InvoiceEditorScreen(nav: NavController, vm: AppViewModel) {
    val d = vm.draft
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val snack = remember { SnackbarHostState() }
    var showAdd by remember { mutableStateOf(false) }
    var editIndex by remember { mutableStateOf<Int?>(null) }

    // mode: 0 = فقط ذخیره، 1 = ذخیره در گالری (JPG)، 2 = اشتراک‌گذاری
    fun doExport(mode: Int) {
        if (d.items.isEmpty()) {
            scope.launch { snack.showSnackbar("حداقل یک کالا به فاکتور اضافه کنید") }
            return
        }
        vm.saveDraft { _ ->
            if (mode == 0) {
                scope.launch { snack.showSnackbar("فاکتور ذخیره شد") }
            } else {
                scope.launch {
                    val bmp = withContext(Dispatchers.Default) {
                        InvoiceRenderer.render(ctx, d.toInvoice(), d.toItems())
                    }
                    val name = "factor_" + enDigits(d.number).replace(Regex("[^A-Za-z0-9]"), "_")
                    if (mode == 2) {
                        ImageExport.share(ctx, bmp, name)
                    } else {
                        val ok = withContext(Dispatchers.IO) { ImageExport.saveToGallery(ctx, bmp, name) }
                        snack.showSnackbar(
                            if (ok) "تصویر فاکتور در گالری (پوشه HamyarFan) ذخیره شد" else "ذخیره تصویر انجام نشد"
                        )
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = { AppBar(if (d.id == 0L) "فاکتور جدید" else "ویرایش فاکتور", { nav.popBackStack() }) },
        snackbarHost = { SnackbarHost(snack) },
        bottomBar = {
            Surface(shadowElevation = 8.dp) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { doExport(1) },
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) { Text("ذخیره فاکتور به‌صورت تصویر JPG", fontSize = 16.sp) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { doExport(0) }, modifier = Modifier.weight(1f)) {
                            Text("فقط ذخیره")
                        }
                        OutlinedButton(onClick = { doExport(2) }, modifier = Modifier.weight(1f)) {
                            Text("ارسال تصویر")
                        }
                    }
                }
            }
        }
    ) { pad ->
        LazyColumn(
            Modifier.padding(pad).padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = d.withPrice, onClick = { d.withPrice = true }, label = { Text("فاکتور با قیمت") })
                    FilterChip(selected = !d.withPrice, onClick = { d.withPrice = false }, label = { Text("فاکتور بدون قیمت") })
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Field("شماره فاکتور", d.number, { d.number = it }, Modifier.weight(1f), KeyboardType.Number)
                    Field("تاریخ صدور", d.date, { d.date = it }, Modifier.weight(1f))
                }
            }
            item { Field("نام مشتری", d.customerName, { d.customerName = it }) }
            item { Field("شماره تماس مشتری", d.phone, { d.phone = it }, keyboard = KeyboardType.Phone) }
            item { Field("آدرس ساختمان یا پروژه", d.address, { d.address = it }, singleLine = false) }
            item { Field("نام و مشخصات صادرکننده", d.issuerName, { d.issuerName = it }) }
            item { Field("تلفن صادرکننده", d.issuerPhone, { d.issuerPhone = it }, keyboard = KeyboardType.Phone) }

            item {
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("اقلام (${faDigits(d.items.size.toString())})", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Button(onClick = { showAdd = true }) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Text(" افزودن کالا")
                    }
                }
            }

            itemsIndexed(d.items) { index, di ->
                Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Row(Modifier.padding(start = 14.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                            Text(di.name, fontWeight = FontWeight.Medium)
                            val qtyText = "${fmtQty(di.quantity)} ${di.unit}"
                            Text(
                                if (d.withPrice) {
                                    qtyText + " × " + fmtMoney(di.unitPrice) + " = " +
                                        fmtMoney(Math.round(di.quantity * di.unitPrice)) + " تومان"
                                } else qtyText,
                                color = Color.Gray, fontSize = 13.sp
                            )
                        }
                        IconButton(onClick = { editIndex = index }) {
                            Icon(Icons.Default.Edit, contentDescription = "ویرایش")
                        }
                        IconButton(onClick = { d.items.removeAt(index) }) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف")
                        }
                    }
                }
            }

            if (d.withPrice) {
                item {
                    Field("تخفیف (تومان)", d.discountText, { d.discountText = it }, keyboard = KeyboardType.Number)
                }
                item {
                    Card(
                        Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F0FF))
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            TotalRow("جمع کل", fmtMoney(d.subtotal) + " تومان")
                            TotalRow("تخفیف", fmtMoney(d.discount) + " تومان")
                            HorizontalDivider()
                            TotalRow("مبلغ قابل پرداخت", fmtMoney(d.total) + " تومان", bold = true)
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        ItemDialog(
            title = "افزودن کالا", showPrice = d.withPrice,
            onDismiss = { showAdd = false },
            onConfirm = { n, qty, u, price ->
                d.items.add(DraftItem(n, qty, u, price))
                showAdd = false
            }
        )
    }
    editIndex?.let { i ->
        if (i in d.items.indices) {
            val cur = d.items[i]
            ItemDialog(
                title = "ویرایش قلم", initName = cur.name, initQty = fmtQty(cur.quantity),
                initUnit = cur.unit, initPrice = if (cur.unitPrice > 0) cur.unitPrice.toString() else "",
                showPrice = d.withPrice,
                onDismiss = { editIndex = null },
                onConfirm = { n, qty, u, price ->
                    d.items[i] = DraftItem(n, qty, u, price)
                    editIndex = null
                }
            )
        } else {
            editIndex = null
        }
    }
}

@Composable
private fun TotalRow(label: String, value: String, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
        Text(value, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
    }
}
