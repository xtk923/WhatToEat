@file:Suppress("DEPRECATION")

package com.whattoeat.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.whattoeat.app.data.model.FoodOption
import com.whattoeat.app.ui.screen.AddEditOptionDialog
import com.whattoeat.app.ui.screen.MainScreen
import com.whattoeat.app.ui.screen.OptionListScreen
import com.whattoeat.app.ui.theme.WhatToEatTheme
import com.whattoeat.app.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WhatToEatTheme {
                WhatToEatApp()
            }
        }
    }
}

@Composable
private fun WhatToEatApp() {
    val navController = rememberNavController()
    val viewModel: MainViewModel = viewModel()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // 添加/编辑对话框状态
    var showAddDialog by remember { mutableStateOf(false) }
    var editingOption by remember { mutableStateOf<FoodOption?>(null) }
    val options by viewModel.options.collectAsState()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                // 抽卡 - 最左
                NavigationBarItem(
                    selected = currentRoute == "draw",
                    onClick = {
                        navController.navigate("draw") {
                            popUpTo("draw") { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    icon = { Icon(Icons.Default.Star, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_draw)) }
                )
                // 添加 - 居中
                NavigationBarItem(
                    selected = false,
                    onClick = {
                        editingOption = null
                        showAddDialog = true
                    },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    label = { Text(stringResource(R.string.btn_add_option)) }
                )
                // 列表 - 最右
                NavigationBarItem(
                    selected = currentRoute == "list",
                    onClick = {
                        navController.navigate("list") {
                            popUpTo("draw") { inclusive = false }
                            launchSingleTop = true
                        }
                    },
                    icon = { Icon(Icons.Default.List, contentDescription = null) },
                    label = { Text(stringResource(R.string.nav_list)) }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "draw",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("draw") {
                MainScreen(
                    viewModel = viewModel,
                    onRequestEdit = { option ->
                        editingOption = option
                        showAddDialog = true
                    }
                )
            }
            composable("list") {
                OptionListScreen(viewModel = viewModel)
            }
        }
    }

    // 添加/编辑选项对话框
    if (showAddDialog) {
        AddEditOptionDialog(
            initialOption = editingOption,
            onDismiss = { showAddDialog = false },
            onSave = { option ->
                if (editingOption != null) {
                    viewModel.updateOption(option)
                } else {
                    viewModel.addOption(option)
                }
                showAddDialog = false
            },
            existingOptions = options
        )
    }
}
