package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object PaymentMethod {
    const val CARD = "CARD"
    const val CASH = "CASH"

    fun labelPersian(value: String): String = if (value == CASH) "نقدی" else "کارت"
}

object ThemeMode {
    const val SYSTEM = "system"
    const val LIGHT = "light"
    const val DARK = "dark"
}

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorHex: Long,
    val iconKey: String,
    val sortOrder: Int = 0,
    val isDefault: Boolean = false
)

@Entity(
    tableName = "expenses",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index("categoryId"),
        Index("dateKey"),
        Index("recurringId")
    ]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amountToman: Long,
    val categoryId: Long,
    val jalaliYear: Int,
    val jalaliMonth: Int,
    val jalaliDay: Int,
    val dateKey: Int,
    val note: String = "",
    val paymentMethod: String = PaymentMethod.CARD,
    val recurringId: Long? = null,
    val isPaid: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "recurring_expenses",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("categoryId")]
)
data class RecurringExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amountToman: Long,
    val categoryId: Long,
    val dueDay: Int,
    val paymentMethod: String = PaymentMethod.CARD,
    val isActive: Boolean = true
)

@Entity(tableName = "app_settings")
data class AppSettingEntity(
    @PrimaryKey val key: String,
    val value: String
)

object DefaultCategories {
    val list: List<CategoryEntity> = listOf(
        CategoryEntity(name = "گوشت", colorHex = 0xFFDC2626L, iconKey = "meat", sortOrder = 0, isDefault = true),
        CategoryEntity(name = "مرغ", colorHex = 0xFFEA580CL, iconKey = "poultry", sortOrder = 1, isDefault = true),
        CategoryEntity(name = "میوه", colorHex = 0xFF16A34AL, iconKey = "fruit", sortOrder = 2, isDefault = true),
        CategoryEntity(name = "سوپرمارکت", colorHex = 0xFF0D9488L, iconKey = "supermarket", sortOrder = 3, isDefault = true),
        CategoryEntity(name = "کرایه", colorHex = 0xFF7C3AEDL, iconKey = "rent", sortOrder = 4, isDefault = true),
        CategoryEntity(name = "قبض", colorHex = 0xFFD97706L, iconKey = "bill", sortOrder = 5, isDefault = true),
        CategoryEntity(name = "اینترنت", colorHex = 0xFF0284C7L, iconKey = "internet", sortOrder = 6, isDefault = true),
        CategoryEntity(name = "لباس", colorHex = 0xFFDB2777L, iconKey = "clothing", sortOrder = 7, isDefault = true),
        CategoryEntity(name = "پزشکی", colorHex = 0xFFE11D48L, iconKey = "medical", sortOrder = 8, isDefault = true),
        CategoryEntity(name = "پیش‌بینی‌نشده‌ها", colorHex = 0xFF475569L, iconKey = "unexpected", sortOrder = 9, isDefault = true)
    )
}
