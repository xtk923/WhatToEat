package com.whattoeat.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.whattoeat.app.data.DrawEngine
import com.whattoeat.app.data.model.FoodOption
import com.whattoeat.app.data.repository.FoodRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/**
 * 主界面 ViewModel
 * 管理选项列表、当前抽卡状态、历史记录
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = FoodRepository(application)

    /** 加权随机抽卡引擎 */
    private val drawEngine = DrawEngine()

    /** 所有食物选项 */
    private val _options = MutableStateFlow<List<FoodOption>>(emptyList())
    val options: StateFlow<List<FoodOption>> = _options.asStateFlow()

    /** 当前抽到的选项 */
    private val _currentOption = MutableStateFlow<FoodOption?>(null)
    val currentOption: StateFlow<FoodOption?> = _currentOption.asStateFlow()

    /** 是否正在抽卡动画中 */
    private val _isDrawing = MutableStateFlow(false)
    val isDrawing: StateFlow<Boolean> = _isDrawing.asStateFlow()

    /** 上一次确认（"就这个"）的选项，用于显示"上次吃了" */
    private val _previousOption = MutableStateFlow<FoodOption?>(null)
    val previousOption: StateFlow<FoodOption?> = _previousOption.asStateFlow()

    /** 用餐历史 */
    private val _history = MutableStateFlow<List<String>>(emptyList())
    val history: StateFlow<List<String>> = _history.asStateFlow()

    /** 是否已完成首次自动抽卡 */
    private var hasInitialDraw = false

    init {
        // 加载数据
        viewModelScope.launch {
            repository.getAllOptions().collect { optionsList ->
                _options.value = optionsList
                // 首次加载数据后自动抽一张
                if (!hasInitialDraw && optionsList.isNotEmpty()) {
                    hasInitialDraw = true
                    draw()
                }
            }
        }
        viewModelScope.launch {
            repository.getHistory().collect { historyList ->
                _history.value = historyList
            }
        }
    }

    /**
     * 抽卡 - 加权随机选取一个选项
     *
     * 规则：
     * - 刚抽到的卡在下一轮被排除（不会连续出现两次）
     * - 被 dislike 的卡及其同标签卡片的权重会降低
     * - 罚分随抽卡次数缓慢恢复
     */
    fun draw(skipAnimation: Boolean = false) {
        val optionsList = _options.value
        if (optionsList.isEmpty()) {
            _currentOption.value = null
            return
        }

        viewModelScope.launch {
            if (!skipAnimation) {
                _isDrawing.value = true
                delay(400)
            }

            _currentOption.value = drawEngine.draw(optionsList)
            _isDrawing.value = false
        }
    }

    /**
     * 不喜欢当前选项 — 降低该卡及其标签的权重
     * 由左滑手势触发
     */
    fun dislikeCurrent() {
        val option = _currentOption.value ?: return
        drawEngine.dislike(option)
    }

    /**
     * 接受当前选项 — 记录选择但不自动抽下一张
     */
    fun acceptOption() {
        val option = _currentOption.value ?: return
        viewModelScope.launch {
            // 只有确认选择后才记录为"上次吃了"
            _previousOption.value = option
            repository.recordChoice(option.id)
        }
    }

    /**
     * 添加新选项
     */
    fun addOption(option: FoodOption) {
        viewModelScope.launch {
            repository.addOption(option)
        }
    }

    /**
     * 更新选项
     */
    fun updateOption(option: FoodOption) {
        viewModelScope.launch {
            repository.updateOption(option)
        }
    }

    /**
     * 删除选项
     */
    fun deleteOption(optionId: String) {
        viewModelScope.launch {
            repository.deleteOption(optionId)
            // 如果删除的是当前选项，重新抽
            if (_currentOption.value?.id == optionId) {
                draw()
            }
        }
    }

    /**
     * 获取选项数量
     */
    fun getOptionCount(): Int = _options.value.size
}
