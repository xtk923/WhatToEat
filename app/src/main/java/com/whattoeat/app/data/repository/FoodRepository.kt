package com.whattoeat.app.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.whattoeat.app.data.model.FoodOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "what_to_eat_prefs")

/**
 * 食物选项的仓库，使用 DataStore 持久化存储
 */
class FoodRepository(private val context: Context) {

    private val gson = Gson()
    private val optionsKey = stringPreferencesKey("food_options")
    private val historyKey = stringPreferencesKey("food_history")

    /** 获取所有选项 */
    fun getAllOptions(): Flow<List<FoodOption>> {
        return context.dataStore.data.map { prefs ->
            val json = prefs[optionsKey] ?: return@map getDefaultOptions()
            val type = object : TypeToken<List<FoodOption>>() {}.type
            gson.fromJson<List<FoodOption>>(json, type)
        }
    }

    /** 保存所有选项 */
    suspend fun saveOptions(options: List<FoodOption>) {
        context.dataStore.edit { prefs ->
            prefs[optionsKey] = gson.toJson(options)
        }
    }

    /** 添加一个选项 */
    suspend fun addOption(option: FoodOption) {
        val options = getAllOptions().first().toMutableList()
        options.add(option)
        saveOptions(options)
    }

    /** 更新一个选项 */
    suspend fun updateOption(option: FoodOption) {
        val options = getAllOptions().first().toMutableList()
        val index = options.indexOfFirst { it.id == option.id }
        if (index != -1) {
            options[index] = option
            saveOptions(options)
        }
    }

    /** 删除一个选项 */
    suspend fun deleteOption(optionId: String) {
        val options = getAllOptions().first().toMutableList()
        options.removeAll { it.id == optionId }
        saveOptions(options)
    }

    /** 获取用餐历史（最近选择的选项 ID 列表） */
    fun getHistory(): Flow<List<String>> {
        return context.dataStore.data.map { prefs ->
            val json = prefs[historyKey] ?: return@map emptyList()
            val type = object : TypeToken<List<String>>() {}.type
            gson.fromJson(json, type)
        }
    }

    /** 记录一次用餐选择 */
    suspend fun recordChoice(optionId: String) {
        val history = getHistory().first().toMutableList()
        history.add(0, optionId) // 最新记录放最前面
        if (history.size > 50) { // 最多保留 50 条
            history.removeAt(history.lastIndex)
        }
        context.dataStore.edit { prefs ->
            prefs[historyKey] = gson.toJson(history)
        }
    }

    /** 获取默认的样本数据 */
    private fun getDefaultOptions(): List<FoodOption> {
        return listOf(
            FoodOption(
                name = "老王麻辣烫",
                description = "又辣又过瘾，实惠好吃",
                tags = listOf("中餐", "麻辣", "实惠"),
                address = "中山路 128 号"
            ),
            FoodOption(
                name = "寿司大"
            ),
            FoodOption(
                name = "兰州拉面",
                description = "汤鲜面劲道",
                tags = listOf("中餐", "面食", "清真"),
                address = "建设大道 55 号"
            ),
            FoodOption(
                name = "必胜客",
                tags = listOf("西餐", "披萨", "外卖"),
                address = "市中心广场 B1"
            ),
            FoodOption(
                name = "日式咖喱屋",
                description = "浓郁咖喱，可以选辣度",
                tags = listOf("日料", "咖喱"),
                address = "大学城美食街 3 号"
            ),
            FoodOption(
                name = "楼下沙县小吃",
                description = "快速解决一顿",
                tags = listOf("中餐", "快餐", "实惠"),
                address = "小区门口右转"
            ),
            FoodOption(
                name = "海底捞",
                tags = listOf("中餐", "火锅", "聚餐"),
                address = "万达广场 4 楼"
            ),
            FoodOption(
                name = "汉堡王",
                tags = listOf("西餐", "快餐", "汉堡")
            ),
            FoodOption(
                name = "韩国烤肉",
                description = "自己动手烤，肉质新鲜",
                tags = listOf("韩料", "烤肉"),
                address = "韩国街 22 号"
            ),
            FoodOption(
                name = "今天自己做饭！",
                description = "省钱又健康",
                tags = listOf("宅家", "省钱")
            )
        )
    }
}
