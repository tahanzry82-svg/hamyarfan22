package com.hamyarfan.app.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import com.hamyarfan.app.R
import com.hamyarfan.app.data.Invoice
import com.hamyarfan.app.data.InvoiceItem
import com.hamyarfan.app.faDigits
import com.hamyarfan.app.fmtMoney
import com.hamyarfan.app.fmtQty
import kotlin.math.max
import kotlin.math.roundToLong

/** فاکتور را روی بیت‌مپ می‌کشد (راست‌چین) تا به‌صورت JPG ذخیره شود. */
object InvoiceRenderer {
    private const val W = 1080
    private const val M = 30f

    private class Col(val title: String, val w: Float)

    private fun paint(
        size: Float,
        color: Int,
        bold: Boolean = false,
        align: Paint.Align = Paint.Align.RIGHT
    ) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        textAlign = align
    }

    private fun fit(t: String, p: Paint, w: Float): String =
        TextUtils.ellipsize(t, TextPaint(p), w, TextUtils.TruncateAt.END).toString()

    fun render(context: Context, inv: Invoice, items: List<InvoiceItem>): Bitmap {
        val withPrice = inv.withPrice
        val headerH = 190f
        val infoH = 40f + 4 * 52f
        val tableHeadH = 70f
        val rowH = 64f
        val totalsH = if (withPrice) 40f + 3 * 66f else 20f
        val footerH = 90f
        val rows = max(items.size, 1)
        val height = (headerH + 20f + infoH + 20f + tableHeadH + rows * rowH + 30f + totalsH + footerH).toInt()

        val bmp = Bitmap.createBitmap(W, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.WHITE)

        val dark = Color.parseColor("#1B2733")
        val blue = Color.parseColor("#0D47A1")
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val right = W - M

        // ---- سربرگ ----
        fill.color = blue
        c.drawRect(0f, 0f, W.toFloat(), headerH, fill)
        c.drawText("فاکتور", right - 10f, 100f, paint(66f, Color.WHITE, true))
        c.drawText(
            if (withPrice) "فاکتور با قیمت" else "فهرست اقلام (بدون قیمت)",
            right - 10f, 152f, paint(30f, Color.parseColor("#BBDEFB"))
        )
        val logo = BitmapFactory.decodeResource(context.resources, R.drawable.logo)
        if (logo != null) {
            c.drawBitmap(logo, null, RectF(M, 30f, M + 130f, 160f), Paint(Paint.FILTER_BITMAP_FLAG))
        }
        c.drawText("همیارفن", M + 150f, 105f, paint(40f, Color.WHITE, true, Paint.Align.LEFT))

        // ---- اطلاعات فاکتور ----
        var y = headerH + 20f
        fill.color = Color.parseColor("#F1F6FB")
        c.drawRoundRect(RectF(M, y, W - M, y + infoH), 18f, 18f, fill)
        val lp = paint(30f, dark)
        val half = W / 2f - 20f
        var ty = y + 56f
        fun pair(r: String, l: String) {
            c.drawText(fit(r, lp, W - M - 20f - (W / 2f + 10f)), right - 20f, ty, lp)
            c.drawText(fit(l, lp, half - M - 20f), half, ty, lp)
            ty += 52f
        }
        pair("شماره فاکتور: " + faDigits(inv.number), "تاریخ: " + inv.date)
        pair("نام مشتری: " + inv.customerName, "تلفن مشتری: " + inv.phone)
        c.drawText(fit("آدرس: " + inv.address, lp, W - 2 * M - 40f), right - 20f, ty, lp)
        ty += 52f
        pair("صادرکننده: " + inv.issuerName, "تلفن: " + inv.issuerPhone)
        y += infoH + 20f

        // ---- جدول ----
        val cols = if (withPrice) listOf(
            Col("ردیف", 70f), Col("شرح کالا", 340f), Col("تعداد", 100f),
            Col("واحد", 100f), Col("قیمت واحد", 205f), Col("مبلغ کل", 205f)
        ) else listOf(
            Col("ردیف", 80f), Col("شرح کالا", 560f), Col("تعداد", 190f), Col("واحد", 190f)
        )

        fill.color = Color.parseColor("#1565C0")
        c.drawRect(M, y, W - M, y + tableHeadH, fill)
        val hp = paint(28f, Color.WHITE, true, Paint.Align.CENTER)
        var x = right
        for (col in cols) {
            c.drawText(col.title, x - col.w / 2f, y + 46f, hp)
            x -= col.w
        }
        y += tableHeadH

        val tp = paint(28f, dark, false, Paint.Align.CENTER)
        val np = paint(28f, dark, false, Paint.Align.RIGHT)
        val line = Paint().apply { color = Color.parseColor("#CFD8E3"); strokeWidth = 2f }
        val list = items
        for (i in 0 until rows) {
            if (i % 2 == 1) {
                fill.color = Color.parseColor("#F7F9FC")
                c.drawRect(M, y, W - M, y + rowH, fill)
            }
            if (i < list.size) {
                val it = list[i]
                val values = mutableListOf(faDigits((i + 1).toString()), it.name, fmtQty(it.quantity), it.unit)
                if (withPrice) {
                    values.add(fmtMoney(it.unitPrice))
                    values.add(fmtMoney((it.quantity * it.unitPrice).roundToLong()))
                }
                x = right
                for ((ci, col) in cols.withIndex()) {
                    if (ci == 1) {
                        c.drawText(fit(values[ci], np, col.w - 24f), x - 12f, y + 42f, np)
                    } else {
                        c.drawText(fit(values[ci], tp, col.w - 8f), x - col.w / 2f, y + 42f, tp)
                    }
                    x -= col.w
                }
            }
            c.drawLine(M, y + rowH, W - M, y + rowH, line)
            y += rowH
        }
        y += 30f

        // ---- جمع‌ها ----
        if (withPrice) {
            val sub = list.sumOf { (it.quantity * it.unitPrice).roundToLong() }
            val total = (sub - inv.discount).coerceAtLeast(0L)
            fill.color = Color.parseColor("#F1F6FB")
            c.drawRoundRect(RectF(M, y, W - M, y + totalsH - 10f), 18f, 18f, fill)
            val labelP = paint(32f, dark)
            val valP = paint(32f, dark, false, Paint.Align.LEFT)
            var yy = y + 56f
            c.drawText("جمع کل:", right - 20f, yy, labelP)
            c.drawText(fmtMoney(sub) + " تومان", M + 20f, yy, valP)
            yy += 66f
            c.drawText("تخفیف:", right - 20f, yy, labelP)
            c.drawText(fmtMoney(inv.discount) + " تومان", M + 20f, yy, valP)
            yy += 66f
            val bigL = paint(38f, blue, true)
            val bigV = paint(38f, blue, true, Paint.Align.LEFT)
            c.drawText("مبلغ قابل پرداخت:", right - 20f, yy, bigL)
            c.drawText(fmtMoney(total) + " تومان", M + 20f, yy, bigV)
            y += totalsH
        } else {
            y += totalsH
        }

        // ---- پاورقی ----
        c.drawText(
            "تهیه‌شده با همیارفن",
            W / 2f, height - 36f, paint(24f, Color.parseColor("#8A99A8"), false, Paint.Align.CENTER)
        )
        return bmp
    }
}
