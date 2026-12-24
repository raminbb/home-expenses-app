package com.example.data.backup

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.model.AppSettingEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.ExpenseEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.RecurringExpenseEntity
import com.example.data.repository.BackupSnapshot
import com.example.util.JalaliCalendar
import com.example.util.JalaliDate
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object BackupManager {

    private const val BACKUP_VERSION = 1

    fun serializeToJson(snapshot: BackupSnapshot): String {
        val root = JSONObject()
        root.put("app", "khane_expense")
        root.put("version", snapshot.version)
        root.put("exportedAtMillis", snapshot.exportedAtMillis)

        val catArray = JSONArray()
        snapshot.categories.forEach { cat ->
            catArray.put(
                JSONObject().apply {
                    put("id", cat.id)
                    put("name", cat.name)
                    put("colorHex", cat.colorHex)
                    put("iconKey", cat.iconKey)
                    put("sortOrder", cat.sortOrder)
                    put("isDefault", cat.isDefault)
                }
            )
        }
        root.put("categories", catArray)

        val recArray = JSONArray()
        snapshot.recurringExpenses.forEach { rec ->
            recArray.put(
                JSONObject().apply {
                    put("id", rec.id)
                    put("title", rec.title)
                    put("amountToman", rec.amountToman)
                    put("categoryId", rec.categoryId)
                    put("dueDay", rec.dueDay)
                    put("paymentMethod", rec.paymentMethod)
                    put("isActive", rec.isActive)
                }
            )
        }
        root.put("recurringExpenses", recArray)

        val expArray = JSONArray()
        snapshot.expenses.forEach { exp ->
            expArray.put(
                JSONObject().apply {
                    put("id", exp.id)
                    put("amountToman", exp.amountToman)
                    put("categoryId", exp.categoryId)
                    put("jalaliYear", exp.jalaliYear)
                    put("jalaliMonth", exp.jalaliMonth)
                    put("jalaliDay", exp.jalaliDay)
                    put("dateKey", exp.dateKey)
                    put("note", exp.note)
                    put("paymentMethod", exp.paymentMethod)
                    if (exp.recurringId != null) put("recurringId", exp.recurringId) else put("recurringId", JSONObject.NULL)
                    put("isPaid", exp.isPaid)
                    put("createdAtMillis", exp.createdAtMillis)
                }
            )
        }
        root.put("expenses", expArray)

        val settingsArray = JSONArray()
        snapshot.settings.forEach { setting ->
            settingsArray.put(
                JSONObject().apply {
                    put("key", setting.key)
                    put("value", setting.value)
                }
            )
        }
        root.put("settings", settingsArray)

        return root.toString(2)
    }

    fun parseAndValidateJson(rawJson: String): Result<BackupSnapshot> {
        return runCatching {
            val trimmed = rawJson.trim().removePrefix("\uFEFF")
            require(trimmed.isNotEmpty()) { "فایل پشتیبان خالی است" }

            val root = JSONObject(trimmed)
            val version = root.optInt("version", BACKUP_VERSION)
            val exportedAt = root.optLong("exportedAtMillis", System.currentTimeMillis())

            val catArray = root.getJSONArray("categories")
            require(catArray.length() > 0) { "فایل پشتیبان فاقد دسته‌بندی است" }

            val categories = mutableListOf<CategoryEntity>()
            val categoryIds = mutableSetOf<Long>()
            for (i in 0 until catArray.length()) {
                val obj = catArray.getJSONObject(i)
                val id = obj.getLong("id")
                val name = obj.getString("name").trim()
                require(id > 0L && name.isNotEmpty()) { "ساختار دسته‌بندی نامعتبر است" }
                require(categoryIds.add(id)) { "شناسه دسته‌بندی تکراری است" }
                categories.add(
                    CategoryEntity(
                        id = id,
                        name = name,
                        colorHex = obj.optLong("colorHex", 0xFF0D9488L),
                        iconKey = obj.optString("iconKey", "unexpected").ifBlank { "unexpected" },
                        sortOrder = obj.optInt("sortOrder", i),
                        isDefault = obj.optBoolean("isDefault", false)
                    )
                )
            }

            val recArray = root.optJSONArray("recurringExpenses") ?: JSONArray()
            val recurringList = mutableListOf<RecurringExpenseEntity>()
            for (i in 0 until recArray.length()) {
                val obj = recArray.getJSONObject(i)
                val catId = obj.getLong("categoryId")
                require(catId in categoryIds) { "دسته‌بندی هزینه ثابت یافت نشد" }
                val amount = obj.getLong("amountToman")
                require(amount >= 0L) { "مبلغ هزینه ثابت نامعتبر است" }
                val dueDay = obj.optInt("dueDay", 1).coerceIn(1, 31)
                val pm = if (obj.optString("paymentMethod") == PaymentMethod.CASH) PaymentMethod.CASH else PaymentMethod.CARD
                recurringList.add(
                    RecurringExpenseEntity(
                        id = obj.getLong("id"),
                        title = obj.getString("title").trim(),
                        amountToman = amount,
                        categoryId = catId,
                        dueDay = dueDay,
                        paymentMethod = pm,
                        isActive = obj.optBoolean("isActive", true)
                    )
                )
            }

            val expArray = root.optJSONArray("expenses") ?: JSONArray()
            val expenses = mutableListOf<ExpenseEntity>()
            for (i in 0 until expArray.length()) {
                val obj = expArray.getJSONObject(i)
                val catId = obj.getLong("categoryId")
                require(catId in categoryIds) { "دسته‌بندی تراکنش یافت نشد" }
                val amount = obj.getLong("amountToman")
                require(amount >= 0L) { "مبلغ تراکنش نامعتبر است" }
                val jy = obj.getInt("jalaliYear")
                val jm = obj.getInt("jalaliMonth")
                val maxDay = JalaliCalendar.jalaliMonthLength(jy, jm.coerceIn(1, 12))
                val jd = obj.getInt("jalaliDay").coerceIn(1, maxDay)
                val pm = if (obj.optString("paymentMethod") == PaymentMethod.CASH) PaymentMethod.CASH else PaymentMethod.CARD
                val recId = if (obj.has("recurringId") && !obj.isNull("recurringId")) obj.getLong("recurringId") else null
                expenses.add(
                    ExpenseEntity(
                        id = obj.getLong("id"),
                        amountToman = amount,
                        categoryId = catId,
                        jalaliYear = jy,
                        jalaliMonth = jm,
                        jalaliDay = jd,
                        dateKey = jy * 10000 + jm * 100 + jd,
                        note = obj.optString("note", ""),
                        paymentMethod = pm,
                        recurringId = recId,
                        isPaid = obj.optBoolean("isPaid", true),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                )
            }

            val settingsArray = root.optJSONArray("settings") ?: JSONArray()
            val settings = mutableListOf<AppSettingEntity>()
            for (i in 0 until settingsArray.length()) {
                val obj = settingsArray.getJSONObject(i)
                val key = obj.optString("key").trim()
                if (key.isNotEmpty()) {
                    settings.add(AppSettingEntity(key, obj.optString("value", "")))
                }
            }

            BackupSnapshot(
                version = version,
                exportedAtMillis = exportedAt,
                categories = categories,
                expenses = expenses,
                recurringExpenses = recurringList,
                settings = settings
            )
        }
    }

    fun serializeToCsv(snapshot: BackupSnapshot): String {
        val catNames = snapshot.categories.associate { it.id to it.name }
        val sb = StringBuilder()
        // UTF-8 BOM so Persian text opens cleanly in Microsoft Excel and Sheets
        sb.append('\uFEFF')
        sb.appendLine("تاریخ شمسی,سال,ماه,روز,دسته‌بندی,مبلغ (تومان),روش پرداخت,وضعیت پرداخت,هزینه ثابت,توضیح")
        snapshot.expenses.sortedByDescending { it.dateKey }.forEach { exp ->
            val dateStr = "%04d/%02d/%02d".format(exp.jalaliYear, exp.jalaliMonth, exp.jalaliDay)
            val catName = escapeCsv(catNames[exp.categoryId] ?: "نامشخص")
            val pmLabel = PaymentMethod.labelPersian(exp.paymentMethod)
            val paidLabel = if (exp.isPaid) "پرداخت شده" else "پرداخت نشده"
            val recLabel = if (exp.recurringId != null) "بله" else "خیر"
            val note = escapeCsv(exp.note)
            sb.appendLine("$dateStr,${exp.jalaliYear},${exp.jalaliMonth},${exp.jalaliDay},$catName,${exp.amountToman},$pmLabel,$paidLabel,$recLabel,$note")
        }
        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        val escaped = value.replace("\"", "\"\"")
        return if (needsQuotes) "\"$escaped\"" else escaped
    }

    fun shareFile(context: Context, fileName: String, content: String, mimeType: String) {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        // Clean old temporary files so cache never grows
        exportDir.listFiles()?.forEach { if (System.currentTimeMillis() - it.lastModified() > 86_400_000L) it.delete() }
        val file = File(exportDir, fileName)
        file.writeText(content, Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "پشتیبان مخارج خانه - ${JalaliDate.today().formatIsoNumeric()}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(shareIntent, "اشتراک‌گذاری فایل پشتیبان")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun defaultBackupFileName(extension: String): String {
        val today = JalaliDate.today()
        val stamp = "%04d-%02d-%02d".format(today.year, today.month, today.day)
        return "khane-expense-$stamp.$extension"
    }
}
