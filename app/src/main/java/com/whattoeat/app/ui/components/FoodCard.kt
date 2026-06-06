package com.whattoeat.app.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.whattoeat.app.data.model.FoodOption
import com.whattoeat.app.ui.theme.*

/**
 * 抽卡卡片组件 - 显示食物选项
 */
@Composable
fun FoodCard(
    option: FoodOption?,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    borderColor: Color = Color.Transparent
) {
    if (option == null) {
        EmptyCard(modifier)
        return
    }

    val context = LocalContext.current

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .border(3.dp, borderColor, RoundedCornerShape(20.dp))
            .shadow(12.dp, RoundedCornerShape(20.dp))
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            ),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            // 图片区域
            if (option.imageUri != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(option.imageUri)
                        .crossfade(true)
                        .build(),
                    contentDescription = option.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                )
            } else {
                // 无图片时显示占位
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Orange40, Orange80)
                            ),
                            RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }

            // 文本区域
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // 名称
                Text(
                    text = option.name,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                // 描述
                if (option.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = option.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // 标签
                if (option.tags.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        option.tags.take(5).forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = TagBackground
                            ) {
                                Text(
                                    text = "#$tag",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TagText,
                                    modifier = Modifier.padding(
                                        horizontal = 12.dp,
                                        vertical = 4.dp
                                    )
                                )
                            }
                        }
                    }
                }

                // 地图按钮
                if (!option.address.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        onClick = {
                            openMap(context, option.address, option.latitude, option.longitude)
                        },
                        shape = RoundedCornerShape(20.dp),
                        color = Red40.copy(alpha = 0.12f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = "查看地图",
                                tint = Red40,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "查看地图",
                                style = MaterialTheme.typography.labelLarge,
                                color = Red40
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 空状态卡片
 */
@Composable
private fun EmptyCard(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .shadow(12.dp, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(350.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "🍽️",
                    fontSize = 48.sp
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "还没有添加选项",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "点击右下角 + 添加吧！",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * 使用手机默认地图 App 打开地址。
 * 自动解析 高德 / 百度 / Google Maps / geo: 链接中的坐标，确保精确定位。
 */
internal fun openMap(context: android.content.Context, address: String, lat: Double?, lng: Double?) {
    try {
        val uri = buildMapUri(address, lat, lng)
        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    } catch (e: Exception) {
        Toast.makeText(context, "请安装地图 App 后重试", Toast.LENGTH_SHORT).show()
    }
}

/** 从常见地图链接中提取坐标，构造 geo: URI */
private fun buildMapUri(address: String, lat: Double?, lng: Double?): Uri {
    // 已有精确坐标 → 直接用
    if (lat != null && lng != null) {
        return Uri.parse("geo:$lat,$lng?q=${Uri.encode(address)}")
    }

    // 尝试从链接中解析坐标
    val parsed = parseCoordFromUrl(address)
    if (parsed != null) {
        return Uri.parse("geo:${parsed.first},${parsed.second}?q=${Uri.encode(address)}")
    }

    // geo: 协议直接使用
    if (address.startsWith("geo:")) {
        return Uri.parse(address)
    }

    // 其他链接（如高德/百度短链、店铺 POI 链接等）→ 尝试让系统选择 App 打开
    if (address.contains("://") || address.startsWith("amapuri:") || address.startsWith("bdapp:")) {
        return Uri.parse(address)
    }

    // 纯文字地址 → 用 geo: 查询
    return Uri.parse("geo:0,0?q=${Uri.encode(address)}")
}

/** 解析高德 / 百度 / Google Maps 链接中的经纬度，返回 (lat, lng) */
private fun parseCoordFromUrl(url: String): Pair<Double, Double>? {
    // 高德: https://uri.amap.com/marker?position=lng,lat
    parseCoordFromUrl(url, Regex("position=([\\d.]+),([\\d.]+)")) { (lng, lat) ->
        lng.toDoubleOrNull()?.let { lngVal -> lat.toDoubleOrNull()?.let { latVal ->
            if (isValidCoord(latVal, lngVal)) latVal to lngVal else null
        }}
    }?.let { return it }
    // 百度 API: https://api.map.baidu.com/marker?location=lat,lng
    parseCoordFromUrl(url, Regex("location=([\\d.]+),([\\d.]+)")) { (lat, lng) ->
        lat.toDoubleOrNull()?.let { latVal -> lng.toDoubleOrNull()?.let { lngVal ->
            if (isValidCoord(latVal, lngVal)) latVal to lngVal else null
        }}
    }?.let { return it }
    // Google Maps: https://maps.google.com/?q=lat,lng
    parseCoordFromUrl(url, Regex("[?&@/](-?[\\d.]+),(-?[\\d.]+)")) { (lat, lng) ->
        lat.toDoubleOrNull()?.let { latVal -> lng.toDoubleOrNull()?.let { lngVal ->
            if (isValidCoord(latVal, lngVal)) latVal to lngVal else null
        }}
    }?.let { return it }
    // 高德 amapuri:// 协议
    parseCoordFromUrl(url, Regex("dlat=([\\d.]+).*dlon=([\\d.]+)")) { (lat, lng) ->
        lat.toDoubleOrNull()?.let { latVal -> lng.toDoubleOrNull()?.let { lngVal ->
            if (isValidCoord(latVal, lngVal)) latVal to lngVal else null
        }}
    }?.let { return it }
    return null
}

private fun parseCoordFromUrl(url: String, regex: Regex, mapper: (Pair<String, String>) -> Pair<Double, Double>?): Pair<Double, Double>? {
    val m = regex.find(url) ?: return null
    return mapper(m.groupValues[1] to m.groupValues[2])
}

private fun isValidCoord(lat: Double, lng: Double) = lat in -90.0..90.0 && lng in -180.0..180.0

// ── Preview ──

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun FoodCardWithImagePreview() {
    WhatToEatTheme {
        FoodCard(
            option = FoodOption(
                name = "老王麻辣烫",
                description = "又辣又过瘾，分量十足",
                tags = listOf("中餐", "麻辣", "面食"),
                address = "中山路128号"
            )
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun FoodCardWithoutImagePreview() {
    WhatToEatTheme {
        FoodCard(
            option = FoodOption(
                name = "寿司大",
                tags = listOf("日料", "刺身")
            )
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun EmptyCardPreview() {
    WhatToEatTheme {
        FoodCard(option = null)
    }
}

@Preview(showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun DarkThemePreview() {
    WhatToEatTheme(darkTheme = true) {
        FoodCard(
            option = FoodOption(
                name = "深夜食堂拉面",
                description = "热腾腾的豚骨拉面",
                tags = listOf("日料", "拉面", "宵夜")
            )
        )
    }
}
