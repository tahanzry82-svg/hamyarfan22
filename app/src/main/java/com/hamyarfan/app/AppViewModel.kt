package com.hamyarfan.app

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hamyarfan.app.data.AppDatabase
import com.hamyarfan.app.data.Catalog
import com.hamyarfan.app.data.CatalogItem
import com.hamyarfan.app.data.Invoice
import com.hamyarfan.app.data.InvoiceItem
import com.hamyarfan.app.data.SelectedItem
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

data class DraftItem(
    val name: String,
    val quantity: Double,
    val unit: String,
    val unitPrice: Long
)

/** پیش‌نویس فاکتوری که در صفحه ویرایش فاکتور باز است */
class InvoiceDraft {
    var id by mutableStateOf(0L)
    var number by mutableStateOf("")
    var date by mutableStateOf("")
    var customerName by mutableStateOf("")
    var address by mutableStateOf("")
    var phone by mutableStateOf("")
    var issuerName by mutableStateOf("")
    var issuerPhone by mutableStateOf("")
    var discountText by mutableStateOf("")
    var withPrice by mutableStateOf(true)
    var createdAt: Long = 0L
    val items = mutableStateListOf<DraftItem>()

    val subtotal: Long
        get() = items.sumOf { (it.quantity * it.unitPrice).roundToLong() }
    val discount: Long
        get() = (parseNumber(discountText) ?: 0.0).toLong()
    val total: Long
        get() = (subtotal - discount).coerceAtLeast(0L)

    fun toInvoice() = Invoice(
        id = id,
        number = number.trim(),
        date = date.trim(),
        customerName = customerName.trim(),
        address = address.trim(),
        phone = phone.trim(),
        issuerName = issuerName.trim(),
        issuerPhone = issuerPhone.trim(),
        discount = discount,
        withPrice = withPrice,
        createdAt = if (createdAt == 0L) System.currentTimeMillis() else createdAt
    )

    fun toItems() = items.map {
        InvoiceItem(invoiceId = id, name = it.name, quantity = it.quantity, unit = it.unit, unitPrice = it.unitPrice)
    }
}

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.get(app).dao()
    private val prefs = app.getSharedPreferences("hamyarfan", 0)

    val selected = dao.selected()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val invoices = dao.invoices()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val draft = InvoiceDraft()

    init {
        viewModelScope.launch {
            if (dao.catalogCount() == 0) dao.insertCatalogs(Catalog.seed())
        }
    }

    fun catalog(category: Int) = dao.catalog(category)

    // ---- فهرست آماده ----
    fun addCustomCatalog(category: Int, name: String, unit: String) = viewModelScope.launch {
        dao.insertCatalog(CatalogItem(category = category, name = name, unit = unit, isCustom = true))
    }

    fun deleteCatalog(item: CatalogItem) = viewModelScope.launch { dao.deleteCatalog(item) }

    // ---- اقلام انتخاب‌شده ----
    fun addSelected(category: Int, name: String, qty: Double, unit: String) = viewModelScope.launch {
        dao.insertSelected(SelectedItem(category = category, name = name, quantity = qty, unit = unit))
    }

    fun updateSelected(item: SelectedItem) = viewModelScope.launch { dao.updateSelected(item) }
    fun deleteSelected(item: SelectedItem) = viewModelScope.launch { dao.deleteSelected(item) }
    fun clearSelected() = viewModelScope.launch { dao.clearSelected() }

    // ---- فاکتور ----
    private suspend fun resetDraft(items: List<DraftItem>) {
        val d = draft
        d.id = 0L
        d.number = (1000 + dao.maxInvoiceId() + 1).toString()
        d.date = jalaliToday()
        d.customerName = ""
        d.address = ""
        d.phone = ""
        d.issuerName = prefs.getString("issuer_name", "") ?: ""
        d.issuerPhone = prefs.getString("issuer_phone", "") ?: ""
        d.discountText = ""
        d.withPrice = true
        d.createdAt = 0L
        d.items.clear()
        d.items.addAll(items)
    }

    /** روش اول: انتقال اقلام انتخاب‌شده / روش دوم: فاکتور خالی */
    fun startNewDraft(fromSelected: Boolean, onReady: () -> Unit) = viewModelScope.launch {
        val items = if (fromSelected) {
            dao.selectedOnce().map { DraftItem(it.name, it.quantity, it.unit, 0L) }
        } else emptyList()
        resetDraft(items)
        onReady()
    }

    fun openInvoice(id: Long, onReady: () -> Unit) = viewModelScope.launch {
        val inv = dao.invoice(id) ?: return@launch
        val items = dao.invoiceItems(id)
        val d = draft
        d.id = inv.id
        d.number = inv.number
        d.date = inv.date
        d.customerName = inv.customerName
        d.address = inv.address
        d.phone = inv.phone
        d.issuerName = inv.issuerName
        d.issuerPhone = inv.issuerPhone
        d.discountText = if (inv.discount > 0) inv.discount.toString() else ""
        d.withPrice = inv.withPrice
        d.createdAt = inv.createdAt
        d.items.clear()
        d.items.addAll(items.map { DraftItem(it.name, it.quantity, it.unit, it.unitPrice) })
        onReady()
    }

    fun saveDraft(onSaved: (Long) -> Unit) = viewModelScope.launch {
        val d = draft
        prefs.edit()
            .putString("issuer_name", d.issuerName)
            .putString("issuer_phone", d.issuerPhone)
            .apply()
        val inv = d.toInvoice()
        val id = dao.saveInvoice(inv, d.toItems())
        d.id = id
        if (d.createdAt == 0L) d.createdAt = inv.createdAt
        onSaved(id)
    }

    fun deleteInvoice(id: Long) = viewModelScope.launch { dao.deleteInvoice(id) }
}
