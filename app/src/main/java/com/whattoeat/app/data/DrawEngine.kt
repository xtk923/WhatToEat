package com.whattoeat.app.data

import com.whattoeat.app.data.model.FoodOption
import kotlin.random.Random

/**
 * 加权随机抽卡引擎
 *
 * 算法规则：
 * 1. 刚抽到的卡 → 下一轮排除，不会立刻再次抽到
 * 2. 不喜欢的卡（左滑）→ 其所有标签权重降低，卡本身额外降低
 * 3. 排除的卡在再下一轮回到卡池，但受罚分影响概率降低（不为零）
 * 4. 罚分每次抽卡缓慢衰减，最终回到正常权重 1.0
 */
class DrawEngine {

    /** 标签罚分乘数：1.0 = 无罚分，< 1.0 = 权重降低 */
    private val tagPenalties = mutableMapOf<String, Float>()

    /** 卡片个体罚分乘数 */
    private val cardPenalties = mutableMapOf<String, Float>()

    /** 当前被排除的卡片 ID（刚抽过的卡，下一轮不会出现） */
    private var excludedCardId: String? = null

    companion object {
        /** 每次 dislike 时，该卡所有标签权重乘以该系数 */
        private const val TAG_PENALTY_FACTOR = 0.5f

        /** 每次 dislike 时，该卡本身权重乘以该系数 */
        private const val CARD_PENALTY_FACTOR = 0.4f

        /** 每次抽卡时，罚分向 1.0 恢复的比例 */
        private const val DECAY_RATE = 0.15f

        /** 罚分恢复到超过此阈值时，直接移除记录 */
        private const val RECOVERY_THRESHOLD = 0.98f

        /** 罚分下限，避免权重降为 0 */
        private const val MIN_PENALTY = 0.05f
    }

    /**
     * 记录 dislike 操作：降低该卡及其所有标签的权重
     */
    fun dislike(card: FoodOption) {
        // 降低所有关联标签的权重
        for (tag in card.tags) {
            val current = tagPenalties[tag] ?: 1.0f
            tagPenalties[tag] = (current * TAG_PENALTY_FACTOR).coerceAtLeast(MIN_PENALTY)
        }
        // 降低卡片本身的权重（叠加罚分）
        val currentCard = cardPenalties[card.id] ?: 1.0f
        cardPenalties[card.id] = (currentCard * CARD_PENALTY_FACTOR).coerceAtLeast(MIN_PENALTY)
    }

    /**
     * 执行一次加权随机抽卡
     * @param allOptions 全部选项列表
     * @return 抽中的选项
     */
    fun draw(allOptions: List<FoodOption>): FoodOption? {
        if (allOptions.isEmpty()) return null

        // 罚分衰减：每次抽卡向 1.0 靠近
        decayPenalties()

        // 排除刚抽过的卡（仅排除一轮）
        val candidates = if (allOptions.size > 1) {
            allOptions.filter { it.id != excludedCardId }
        } else {
            allOptions
        }

        // 计算每个候选卡的最终权重
        val weights = candidates.map { card ->
            val cardPenalty = cardPenalties[card.id] ?: 1.0f
            val tagPenalty = if (card.tags.isEmpty()) {
                1.0f
            } else {
                card.tags.fold(1.0f) { acc, tag ->
                    acc * (tagPenalties[tag] ?: 1.0f)
                }
            }
            cardPenalty * tagPenalty
        }

        // 加权随机选择
        val selected = weightedRandom(candidates, weights)

        // 下一轮排除这张卡
        excludedCardId = selected?.id

        return selected
    }

    /**
     * 罚分衰减：每次抽卡时，所有罚分向 1.0 恢复 DECAY_RATE 的比例
     */
    private fun decayPenalties() {
        decayMap(tagPenalties)
        decayMap(cardPenalties)
    }

    private fun decayMap(map: MutableMap<String, Float>) {
        val keysToRemove = mutableListOf<String>()
        for ((key, value) in map) {
            val newValue = value + (1.0f - value) * DECAY_RATE
            if (newValue >= RECOVERY_THRESHOLD) {
                keysToRemove.add(key)
            } else {
                map[key] = newValue
            }
        }
        keysToRemove.forEach { map.remove(it) }
    }

    /**
     * 加权随机选择：根据权重列表从候选卡中随机抽取
     */
    private fun weightedRandom(
        cards: List<FoodOption>,
        weights: List<Float>
    ): FoodOption? {
        if (cards.isEmpty()) return null
        val totalWeight = weights.sum()
        if (totalWeight <= 0f) return cards.random()

        var random = Random.nextFloat() * totalWeight
        for (i in cards.indices) {
            random -= weights[i]
            if (random <= 0f) return cards[i]
        }
        return cards.last()
    }
}
