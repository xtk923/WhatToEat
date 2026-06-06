package com.whattoeat.app.data.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/**
 * 食物选项数据模型
 */
@Parcelize
data class FoodOption(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val imageUri: String? = null,
    val tags: List<String> = emptyList(),
    val address: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val createdAt: Long = System.currentTimeMillis()
) : Parcelable
