package com.whattoeat.app.ui.screen

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.location.LocationManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.whattoeat.app.R
import com.whattoeat.app.data.model.FoodOption
import com.whattoeat.app.ui.components.FoodCard
import com.whattoeat.app.ui.components.openMap
import com.whattoeat.app.ui.theme.*
import com.whattoeat.app.viewmodel.MainViewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: MainViewModel,
    onRequestEdit: (FoodOption) -> Unit = {}
) {
    val currentOption by viewModel.currentOption.collectAsState()
    val isDrawing by viewModel.isDrawing.collectAsState()
    val options by viewModel.options.collectAsState()
    val previousOption by viewModel.previousOption.collectAsState()

    var showOptionSheet by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var selectedSheetOption by remember { mutableStateOf<FoodOption?>(null) }

    val infiniteTransition = rememberInfiniteTransition(label = "card")
    val cardRotation by infiniteTransition.animateFloat(
        initialValue = -2f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rotation"
    )

    val drawScale by animateFloatAsState(
        targetValue = if (isDrawing) 0.92f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "drawScale"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.title_what_to_eat),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (options.isEmpty()) {
                FoodCard(
                    option = null,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AnimatedVisibility(
                        visible = previousOption != null,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        previousOption?.let { prev ->
                            Text(
                                text = "上次吃了：" + prev.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                    }

                    var rawOffsetX by remember { mutableStateOf(0f) }
                    var isLongPressing by remember { mutableStateOf(false) }
                    var isFlinging by remember { mutableStateOf(false) }
                    val animatedOffsetX = remember { Animatable(0f) }
                    val density = LocalDensity.current
                    val config = LocalConfiguration.current
                    val screenWidthPx = with(density) { config.screenWidthDp.dp.toPx() }
                    val scope = rememberCoroutineScope()
                    val displayOffsetX = if (isFlinging) animatedOffsetX.value else rawOffsetX

                    val cardBorderColor = when {
                        displayOffsetX < -50f -> Red40
                        isLongPressing -> Color(0xFF4CAF50)
                        else -> Color.Transparent
                    }


                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(displayOffsetX.roundToInt(), 0) }
                                .pointerInput(currentOption, isDrawing) {
                                    if (!isDrawing && currentOption != null) {
                                        detectDragGestures(
                                            onDragStart = { },
                                            onDragEnd = {
                                                scope.launch {
                                                    if (rawOffsetX < -200f) {
                                                        isFlinging = true
                                                        animatedOffsetX.snapTo(rawOffsetX)
                                                        // 飞出左屏
                                                        animatedOffsetX.animateTo(
                                                            targetValue = -screenWidthPx,
                                                            animationSpec = tween(300, easing = FastOutSlowInEasing)
                                                        )
                                                        // 记录不喜欢，降低该卡及其标签的权重
                                                        viewModel.dislikeCurrent()
                                                        // 在屏幕外切换卡片内容
                                                        viewModel.draw(skipAnimation = true)
                                                        // 跳到右侧屏幕外，然后滑入居中（轮播效果）
                                                        animatedOffsetX.snapTo(screenWidthPx)
                                                        animatedOffsetX.animateTo(
                                                            targetValue = 0f,
                                                            animationSpec = tween(250, easing = FastOutSlowInEasing)
                                                        )
                                                        rawOffsetX = 0f
                                                        isFlinging = false
                                                    } else {
                                                        isFlinging = true
                                                        animatedOffsetX.snapTo(rawOffsetX)
                                                        animatedOffsetX.animateTo(
                                                            0f,
                                                            animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy)
                                                        )
                                                        rawOffsetX = 0f
                                                        isFlinging = false
                                                    }
                                                }
                                            },
                                            onDragCancel = {
                                                scope.launch {
                                                    isFlinging = true
                                                    animatedOffsetX.snapTo(rawOffsetX)
                                                    animatedOffsetX.animateTo(
                                                        0f,
                                                        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy)
                                                    )
                                                    rawOffsetX = 0f
                                                    isFlinging = false
                                                }
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                rawOffsetX += dragAmount.x
                                            }
                                        )
                                    }
                                }
                                .pointerInput(currentOption, isDrawing) {
                                    if (!isDrawing && currentOption != null) {
                                        detectTapGestures(
                                            onLongPress = {
                                                isLongPressing = true
                                                viewModel.acceptOption()
                                            },
                                            onTap = {
                                                selectedSheetOption = currentOption
                                                showOptionSheet = true
                                            }
                                        )
                                    }
                                }
                        ) {
                            AnimatedContent(
                                targetState = currentOption,
                                transitionSpec = {
                                    fadeIn(animationSpec = tween(300)) + scaleIn(
                                        initialScale = 0.8f,
                                        animationSpec = tween(300)
                                    ) togetherWith
                                        fadeOut(animationSpec = tween(200)) + scaleOut(
                                        targetScale = 1.1f,
                                        animationSpec = tween(200)
                                    )
                                },
                                label = "cardAnimation"
                            ) { option ->
                                FoodCard(
                                    option = option,
                                    modifier = Modifier
                                        .padding(bottom = 8.dp)
                                        .rotate(
                                            if (option != null && !isDrawing) cardRotation else 0f
                                        )
                                        .scale(drawScale),
                                    onClick = null,
                                    borderColor = cardBorderColor
                                )
                            }
                        }
                    }

                    Text(
                        text = "← 不喜欢 ｜ 长按就这个！",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                }
            }
        }
    }

    if (showOptionSheet && selectedSheetOption != null) {
        val sheetOption = selectedSheetOption!!
        val context = LocalContext.current
        ModalBottomSheet(
            onDismissRequest = { showOptionSheet = false }
        ) {
            OptionManageSheet(
                option = sheetOption,
                onEdit = {
                    showOptionSheet = false
                    onRequestEdit(sheetOption)
                },
                onDelete = {
                    showOptionSheet = false
                    showDeleteConfirm = true
                },
                onOpenMap = {
                    showOptionSheet = false
                    openMap(context, sheetOption.address ?: "", sheetOption.latitude, sheetOption.longitude)
                }
            )
        }
    }

    if (showDeleteConfirm && selectedSheetOption != null) {
        val sheetOption = selectedSheetOption!!
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.delete_option)) },
            text = { Text(stringResource(R.string.delete_confirm, sheetOption.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteOption(sheetOption.id)
                        showDeleteConfirm = false
                        selectedSheetOption = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Red40)
                ) {
                    Text(stringResource(R.string.delete_option))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }
}




@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun AddEditOptionDialog(
    initialOption: FoodOption?,
    onDismiss: () -> Unit,
    onSave: (FoodOption) -> Unit,
    existingOptions: List<FoodOption> = emptyList()
) {
    var name by remember { mutableStateOf(initialOption?.name ?: "") }
    var description by remember { mutableStateOf(initialOption?.description ?: "") }
    var tags by remember { mutableStateOf(initialOption?.tags ?: emptyList()) }
    var tagInput by remember { mutableStateOf("") }
    var address by remember { mutableStateOf(initialOption?.address ?: "") }
    var imageUri by remember { mutableStateOf(initialOption?.imageUri) }
    var nameError by remember { mutableStateOf(false) }

    val context = LocalContext.current

    // 收集所有已有餐馆名称（排除当前正在编辑的）
    val existingNames = remember(existingOptions, initialOption) {
        existingOptions
            .filter { it.id != initialOption?.id }
            .map { it.name }
            .distinct()
    }

    // 收集所有已有标签
    val allExistingTags = remember(existingOptions) {
        existingOptions.flatMap { it.tags }.distinct()
    }

    // 餐馆名称模糊匹配：输入长度 >= 1 时，找出字符有重叠的已有名称
    val nameSuggestions = remember(name, existingNames) {
        val trimmed = name.trim()
        if (trimmed.length >= 1) {
            existingNames.filter { existingName ->
                val inputLower = trimmed.lowercase()
                val existingLower = existingName.lowercase()
                // 子串包含匹配（优先级最高）
                if (existingLower.contains(inputLower) || inputLower.contains(existingLower)) {
                    return@filter true
                }
                // 字符级重叠匹配：共享的字符数 >= min(输入长度, 2)
                val inputChars = inputLower.toSet()
                val overlapCount = existingLower.count { it in inputChars }
                overlapCount >= minOf(trimmed.length, 2)
            }.take(5)
        } else emptyList()
    }

    // 标签模糊匹配：输入长度 >= 1 时，找出字符有重叠的已有标签
    val tagSuggestions = remember(tagInput, allExistingTags) {
        val trimmed = tagInput.trim()
        if (trimmed.length >= 1) {
            allExistingTags.filter { existingTag ->
                val tagLower = trimmed.lowercase()
                val existingLower = existingTag.lowercase()
                // 子串包含匹配（优先级最高）
                if (existingLower.contains(tagLower) || tagLower.contains(existingLower)) {
                    return@filter true
                }
                // 字符级重叠匹配：共享至少 1 个字符
                val tagChars = tagLower.toSet()
                existingLower.any { it in tagChars }
            }.take(5)
        } else emptyList()
    }

    var hasLocationPermission by remember {
        mutableStateOf(
            androidx.core.content.ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_FINE_LOCATION
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        )
    }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasLocationPermission = granted
        if (granted) openMapAtCurrentLocation(context)
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) copyImageToCache(context, uri)?.let { imageUri = it }
    }

    var cameraImageUri by remember { mutableStateOf<Uri?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            cameraImageUri?.let { uri ->
                copyImageToCache(context, uri)?.let { imageUri = it }
            }
        }
    }

    var showImageSourceDialog by remember { mutableStateOf(false) }
    if (showImageSourceDialog) {
        AlertDialog(
            onDismissRequest = { showImageSourceDialog = false },
            title = { Text(stringResource(R.string.choose_image_source)) },
            text = {
                Column {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.camera)) },
                        leadingContent = { Icon(Icons.Default.CameraAlt, contentDescription = null) },
                        modifier = Modifier.clickable {
                            showImageSourceDialog = false
                            val file = java.io.File(context.cacheDir, "food_images/camera_${System.currentTimeMillis()}.jpg")
                            file.parentFile?.mkdirs()
                            val uri = androidx.core.content.FileProvider.getUriForFile(
                                context, "${context.packageName}.fileprovider", file
                            )
                            cameraImageUri = uri
                            cameraLauncher.launch(uri)
                        }
                    )
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.gallery)) },
                        leadingContent = { Icon(Icons.Default.Image, contentDescription = null) },
                        modifier = Modifier.clickable {
                            showImageSourceDialog = false
                            galleryLauncher.launch("image/*")
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showImageSourceDialog = false }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.92f),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = if (initialOption != null) stringResource(R.string.edit_option) else stringResource(R.string.add_new_option),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(24.dp))

                // 名称
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; nameError = false },
                    label = { Text(stringResource(R.string.label_name)) },
                    placeholder = { Text(stringResource(R.string.hint_name)) },
                    modifier = Modifier.fillMaxWidth(),
                    isError = nameError,
                    supportingText = if (nameError) {{ Text(stringResource(R.string.name_required)) }} else null,
                    singleLine = true
                )

                // 餐馆名称相似建议
                if (nameSuggestions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.similar_restaurant_exists),
                        style = MaterialTheme.typography.labelSmall,
                        color = Orange40
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        nameSuggestions.forEach { suggestion ->
                            SuggestionChip(
                                onClick = { name = suggestion },
                                label = { Text(suggestion, maxLines = 1) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 描述
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(stringResource(R.string.label_description)) },
                    placeholder = { Text(stringResource(R.string.hint_description)) },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 地址
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(stringResource(R.string.label_address)) },
                    placeholder = { Text(stringResource(R.string.hint_address)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = {
                            if (hasLocationPermission) {
                                openMapAtCurrentLocation(context)
                            } else {
                                locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                            }
                        }) {
                            Icon(Icons.Default.LocationOn, contentDescription = stringResource(R.string.btn_open_map), tint = Red40)
                        }
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 标签
                Text(
                    text = stringResource(R.string.label_tags),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = tagInput,
                        onValueChange = { tagInput = it },
                        placeholder = { Text(stringResource(R.string.hint_tags)) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val trimmed = tagInput.trim()
                            if (trimmed.isNotBlank() && trimmed !in tags) {
                                tags = tags + trimmed
                            }
                            tagInput = ""
                        },
                        enabled = tagInput.isNotBlank()
                    ) {
                        Text("添加")
                    }
                }

                if (tags.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        tags.forEach { tag ->
                            InputChip(
                                selected = false,
                                onClick = { tags = tags - tag },
                                label = { Text("#$tag") },
                                trailingIcon = {
                                    Icon(Icons.Default.Close, contentDescription = "移除", modifier = Modifier.size(16.dp))
                                }
                            )
                        }
                    }
                }

                // 标签相似建议
                if (tagSuggestions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.similar_tag_exists),
                        style = MaterialTheme.typography.labelSmall,
                        color = Orange40
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        tagSuggestions.forEach { suggestion ->
                            SuggestionChip(
                                onClick = {
                                    if (suggestion !in tags) {
                                        tags = tags + suggestion
                                    }
                                    tagInput = ""
                                },
                                label = { Text("#$suggestion", maxLines = 1) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // 图片
                Text(
                    text = if (imageUri != null) stringResource(R.string.change_image) else stringResource(R.string.btn_pick_image),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Spacer(modifier = Modifier.height(8.dp))

                if (imageUri != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(imageUri)
                            .crossfade(true)
                            .build(),
                        contentDescription = stringResource(R.string.food_image_desc),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showImageSourceDialog = true }) {
                        Text(if (imageUri != null) stringResource(R.string.change_image) else stringResource(R.string.btn_pick_image))
                    }
                    if (imageUri != null) {
                        OutlinedButton(
                            onClick = { imageUri = null },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Red40)
                        ) {
                            Text(stringResource(R.string.clear_image))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // 操作按钮
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.btn_cancel))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (name.isBlank()) {
                                nameError = true
                                return@Button
                            }
                            onSave(
                                FoodOption(
                                    id = initialOption?.id ?: java.util.UUID.randomUUID().toString(),
                                    name = name.trim(),
                                    description = description.trim(),
                                    imageUri = imageUri,
                                    tags = tags,
                                    address = address.ifBlank { null },
                                    latitude = initialOption?.latitude,
                                    longitude = initialOption?.longitude,
                                    createdAt = initialOption?.createdAt ?: System.currentTimeMillis()
                                )
                            )
                        }
                    ) {
                        Text(stringResource(R.string.btn_save))
                    }
                }
            }
        }
    }
}

@Composable
internal fun OptionManageSheet(
    option: FoodOption,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenMap: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
    ) {
        Text(
            text = option.name,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        ListItem(
            headlineContent = { Text("编辑") },
            leadingContent = { Icon(Icons.Default.Edit, contentDescription = null) },
            modifier = Modifier.clickable(onClick = onEdit)
        )

        if (!option.address.isNullOrBlank()) {
            ListItem(
                headlineContent = { Text(stringResource(R.string.open_map)) },
                leadingContent = { Icon(Icons.Default.LocationOn, contentDescription = null, tint = Red40) },
                modifier = Modifier.clickable(onClick = onOpenMap)
            )
        }

        ListItem(
            headlineContent = { Text(stringResource(R.string.delete_option), color = Red40) },
            leadingContent = { Icon(Icons.Default.Delete, contentDescription = null, tint = Red40) },
            modifier = Modifier.clickable(onClick = onDelete)
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}

internal fun openMapAtCurrentLocation(context: Context) {
    try {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val location = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            ?: locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        if (location != null) {
            val uri = Uri.parse("geo:${location.latitude},${location.longitude}")
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        } else {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0")))
        }
    } catch (e: SecurityException) {
        Toast.makeText(context, "请先授予定位权限", Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        Toast.makeText(context, "请安装地图 App 后重试", Toast.LENGTH_SHORT).show()
    }
}

internal fun copyImageToCache(context: Context, sourceUri: Uri): String? {
    return try {
        val fileName = "food_${System.currentTimeMillis()}.jpg"
        val destFile = java.io.File(context.cacheDir, "food_images/$fileName")
        destFile.parentFile?.mkdirs()
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            java.io.FileOutputStream(destFile).use { output ->
                input.copyTo(output)
            }
        }
        Uri.fromFile(destFile).toString()
    } catch (e: Exception) {
        null
    }
}
