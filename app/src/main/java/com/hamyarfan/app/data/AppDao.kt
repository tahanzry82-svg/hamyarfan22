package com.hamyarfan.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
abstract class AppDao {

    // ---- کاتالوگ ----
    @Query("SELECT * FROM catalog WHERE category = :category ORDER BY isCustom DESC, name")
    abstract fun catalog(category: Int): Flow<List<CatalogItem>>

    @Query("SELECT COUNT(*) FROM catalog")
    abstract suspend fun catalogCount(): Int

    @Insert
    abstract suspend fun insertCatalog(item: CatalogItem): Long

    @Insert
    abstract suspend fun insertCatalogs(items: List<CatalogItem>)

    @Delete
    abstract suspend fun deleteCatalog(item: CatalogItem)

    // ---- اقلام انتخاب‌شده ----
    @Query("SELECT * FROM selected ORDER BY category, id")
    abstract fun selected(): Flow<List<SelectedItem>>

    @Query("SELECT * FROM selected ORDER BY category, id")
    abstract suspend fun selectedOnce(): List<SelectedItem>

    @Insert
    abstract suspend fun insertSelected(item: SelectedItem): Long

    @Update
    abstract suspend fun updateSelected(item: SelectedItem)

    @Delete
    abstract suspend fun deleteSelected(item: SelectedItem)

    @Query("DELETE FROM selected")
    abstract suspend fun clearSelected()

    // ---- فاکتورها ----
    @Query("SELECT * FROM invoices ORDER BY createdAt DESC")
    abstract fun invoices(): Flow<List<Invoice>>

    @Query("SELECT * FROM invoices WHERE id = :id")
    abstract suspend fun invoice(id: Long): Invoice?

    @Query("SELECT * FROM invoice_items WHERE invoiceId = :id ORDER BY id")
    abstract suspend fun invoiceItems(id: Long): List<InvoiceItem>

    @Query("SELECT COALESCE(MAX(id), 0) FROM invoices")
    abstract suspend fun maxInvoiceId(): Long

    @Insert
    abstract suspend fun insertInvoice(invoice: Invoice): Long

    @Update
    abstract suspend fun updateInvoice(invoice: Invoice)

    @Insert
    abstract suspend fun insertInvoiceItems(items: List<InvoiceItem>)

    @Query("DELETE FROM invoice_items WHERE invoiceId = :id")
    abstract suspend fun deleteInvoiceItems(id: Long)

    @Query("DELETE FROM invoices WHERE id = :id")
    abstract suspend fun deleteInvoice(id: Long)

    @Transaction
    open suspend fun saveInvoice(invoice: Invoice, items: List<InvoiceItem>): Long {
        val id = if (invoice.id == 0L) {
            insertInvoice(invoice)
        } else {
            updateInvoice(invoice)
            deleteInvoiceItems(invoice.id)
            invoice.id
        }
        insertInvoiceItems(items.map { it.copy(id = 0, invoiceId = id) })
        return id
    }
}
