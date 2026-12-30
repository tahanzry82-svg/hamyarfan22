package com.hamyarfan.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** کالاهای فهرست آماده (و کالاهایی که کاربر خودش اضافه می‌کند) */
@Entity(tableName = "catalog")
data class CatalogItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: Int,
    val name: String,
    val unit: String,
    val isCustom: Boolean = false
)

/** اقلام انتخاب‌شده در بخش محاسبه مصرفی */
@Entity(tableName = "selected")
data class SelectedItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: Int,
    val name: String,
    val quantity: Double,
    val unit: String
)

@Entity(tableName = "invoices")
data class Invoice(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val number: String,
    val date: String,
    val customerName: String,
    val address: String,
    val phone: String,
    val issuerName: String,
    val issuerPhone: String,
    val discount: Long,
    val withPrice: Boolean,
    val createdAt: Long
)

@Entity(
    tableName = "invoice_items",
    foreignKeys = [ForeignKey(
        entity = Invoice::class,
        parentColumns = ["id"],
        childColumns = ["invoiceId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("invoiceId")]
)
data class InvoiceItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceId: Long,
    val name: String,
    val quantity: Double,
    val unit: String,
    val unitPrice: Long
)
