@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.example.toodo.ui.screen.today

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.toodo.domain.model.Task
import com.example.toodo.ui.component.CompletionConfetti
import com.example.toodo.ui.component.EmptyState
import com.example.toodo.ui.component.StreakBanner
import com.example.toodo.ui.component.TaskCard
import com.example.toodo.ui.util.HapticUtil
import com.example.toodo.ui.util.toFullDateString
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    onAddTask: () -> Unit = {},
    onTaskClick: (Long) -> Unit = {},
    onEditTask: (Long) -> Unit = {},
    onSettingsClick: () -> Unit = {}
) {
    val viewModel: TodayViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val showFocusLimit by viewModel.showFocusLimitReached.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showOverflowMenu by remember { mutableStateOf(false) }
    var isSearchActive by rememberSaveable { mutableStateOf(false) }
    var completedExpanded by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(showFocusLimit) {
        if (showFocusLimit) {
            snackbarHostState.showSnackbar("最多聚焦 3 个任务，请先取消一个")
            viewModel.dismissFocusLimitSnackbar()
        }
    }

    BackHandler(enabled = isSearchActive) {
        isSearchActive = false
        viewModel.clearSearch()
    }

    val completeWithUndo: (Task) -> Unit = { task ->
        viewModel.completeTask(task)
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = "已完成「${task.title}」",
                actionLabel = "撤销"
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.uncompleteTask(task)
            }
        }
    }

    val selectedTask = uiState.selectedTask
    val forceShowCompleted = uiState.isSearching
    val showCompleted = completedExpanded || forceShowCompleted

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            AnimatedContent(
                targetState = isSearchActive,
                label = "todayTopBar"
            ) { searching ->
                if (searching) {
                    TodaySearchBar(
                        query = uiState.searchQuery,
                        onQueryChange = viewModel::onSearchQueryChange,
                        onClose = {
                            isSearchActive = false
                            viewModel.clearSearch()
                        }
                    )
                } else {
                    TopAppBar(
                        title = {
                            Text(
                                text = LocalDate.now().toFullDateString(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        actions = {
                            IconButton(onClick = { isSearchActive = true }) {
                                Icon(Icons.Default.Search, contentDescription = "搜索")
                            }
                            Box {
                                IconButton(onClick = { showOverflowMenu = true }) {
                                    Icon(Icons.Default.MoreVert, contentDescription = "更多")
                                }
                                DropdownMenu(
                                    expanded = showOverflowMenu,
                                    onDismissRequest = { showOverflowMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("设置") },
                                        leadingIcon = {
                                            Icon(Icons.Default.Settings, contentDescription = null)
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            onSettingsClick()
                                        }
                                    )
                                }
                            }
                        },
                        windowInsets = WindowInsets(0, 0, 0, 0),
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                    )
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    HapticUtil.performLightHaptic(context)
                    onAddTask()
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "添加任务")
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                uiState.isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("加载中…", style = MaterialTheme.typography.bodyLarge)
                    }
                }

                !uiState.hasAnyTasks -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyState(message = "今天还没有待办任务\n点击 + 开始添加吧")
                    }
                }

                uiState.isSearching &&
                    uiState.focusedTasks.isEmpty() &&
                    uiState.todayTasks.isEmpty() &&
                    uiState.completedTasks.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyState(message = "没有找到「${uiState.searchQuery}」")
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentPadding = PaddingValues(
                            start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item(key = "streak") {
                            StreakBanner(
                                streakDays = uiState.streakDays,
                                freezesRemaining = uiState.freezesRemaining
                            )
                        }

                        if (uiState.focusedTasks.isNotEmpty()) {
                            item(key = "focus_header") {
                                SectionHeader(
                                    title = "聚焦任务",
                                    subtitle = "${uiState.focusedTasks.size} 项",
                                    leading = {
                                        Icon(
                                            Icons.Default.Star,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )
                            }
                            items(
                                items = uiState.focusedTasks.take(3),
                                key = { "focus_${it.id}" }
                            ) { task ->
                                SwipeableTaskItem(
                                    task = task,
                                    onComplete = {
                                        HapticUtil.performConfirmationHaptic(context)
                                        completeWithUndo(task)
                                    },
                                    onDefer = { viewModel.deferTask(task) },
                                    onClick = { viewModel.selectTask(task) },
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }

                        if (uiState.todayTasks.isNotEmpty()) {
                            item(key = "today_header") {
                                SectionHeader(
                                    title = "今日任务",
                                    subtitle = "${uiState.todayCompletedCount}/${uiState.todayTotalCount}"
                                )
                            }
                            items(
                                items = uiState.todayTasks,
                                key = { "today_${it.id}" }
                            ) { task ->
                                SwipeableTaskItem(
                                    task = task,
                                    onComplete = {
                                        HapticUtil.performConfirmationHaptic(context)
                                        completeWithUndo(task)
                                    },
                                    onDefer = { viewModel.deferTask(task) },
                                    onClick = { viewModel.selectTask(task) },
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }

                        if (uiState.completedTasks.isNotEmpty()) {
                            item(key = "completed_header") {
                                SectionHeader(
                                    title = "已完成",
                                    subtitle = "${uiState.completedTasks.size} 项",
                                    expanded = showCompleted,
                                    onClick = {
                                        if (!forceShowCompleted) completedExpanded = !completedExpanded
                                    }
                                )
                            }
                            item(key = "completed_body") {
                                AnimatedVisibility(
                                    visible = showCompleted,
                                    enter = expandVertically(tween(240)) + fadeIn(tween(200)),
                                    exit = shrinkVertically(tween(200)) + fadeOut(tween(140))
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        uiState.completedTasks.forEach { task ->
                                            TaskCard(
                                                task = task,
                                                onClick = { viewModel.selectTask(task) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "bottom_spacer") { Spacer(modifier = Modifier.height(8.dp)) }
                    }
                }
            }

            CompletionConfetti(
                trigger = uiState.showConfetti,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }

    if (uiState.showBottomSheet && selectedTask != null) {
        TaskBottomSheet(
            task = selectedTask,
            onDismiss = { viewModel.dismissBottomSheet() },
            onCompleteToggle = {
                HapticUtil.performConfirmationHaptic(context)
                if (selectedTask.isCompleted) viewModel.uncompleteTask(selectedTask)
                else completeWithUndo(selectedTask)
                viewModel.dismissBottomSheet()
            },
            onDefer = {
                HapticUtil.performLightHaptic(context)
                viewModel.deferTask(selectedTask)
                viewModel.dismissBottomSheet()
            },
            onEdit = {
                HapticUtil.performLightHaptic(context)
                viewModel.dismissBottomSheet()
                onEditTask(selectedTask.id)
            },
            onViewDetail = {
                viewModel.dismissBottomSheet()
                onTaskClick(selectedTask.id)
            },
            onDelete = {
                HapticUtil.performConfirmationHaptic(context)
                viewModel.deleteTask(selectedTask)
            },
            onToggleFocus = {
                HapticUtil.performConfirmationHaptic(context)
                viewModel.toggleFocus(selectedTask)
                viewModel.dismissBottomSheet()
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TodaySearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onClose) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "退出搜索")
        }
        TextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester),
            placeholder = { Text("搜索任务", style = MaterialTheme.typography.bodyLarge) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = "清空")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            )
        )
    }
}

@Composable
private fun SectionHeader(
    title: String,
    subtitle: String,
    leading: (@Composable () -> Unit)? = null,
    expanded: Boolean? = null,
    onClick: (() -> Unit)? = null
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded == true) 180f else 0f,
        animationSpec = tween(220),
        label = "sectionChevron"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )
            .padding(top = 10.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(16.dp)
                .background(
                    MaterialTheme.colorScheme.primary,
                    RoundedCornerShape(2.dp)
                )
        )
        Spacer(modifier = Modifier.width(8.dp))
        leading?.invoke()
        if (leading != null) Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.weight(1f))
        if (expanded != null) {
            Icon(
                Icons.Default.KeyboardArrowDown,
                contentDescription = if (expanded) "收起" else "展开",
                modifier = Modifier
                    .size(20.dp)
                    .rotate(rotation),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableTaskItem(
    task: Task,
    onComplete: () -> Unit,
    onDefer: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    onComplete()
                    false
                }

                SwipeToDismissBoxValue.EndToStart -> {
                    onDefer()
                    false
                }

                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        backgroundContent = {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        when (dismissState.targetValue) {
                            SwipeToDismissBoxValue.StartToEnd ->
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)

                            SwipeToDismissBoxValue.EndToStart ->
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)

                            SwipeToDismissBoxValue.Settled -> Color.Transparent
                        },
                        MaterialTheme.shapes.medium
                    )
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (dismissState.targetValue == SwipeToDismissBoxValue.StartToEnd)
                    Arrangement.Start else Arrangement.End
            ) {
                if (dismissState.targetValue == SwipeToDismissBoxValue.StartToEnd) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("完成", color = MaterialTheme.colorScheme.primary)
                } else if (dismissState.targetValue == SwipeToDismissBoxValue.EndToStart) {
                    Text("推迟", color = MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        Icons.Default.SkipNext,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        },
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = true
    ) {
        TaskCard(
            task = task,
            onClick = onClick,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskBottomSheet(
    task: Task,
    onDismiss: () -> Unit,
    onCompleteToggle: () -> Unit,
    onDefer: () -> Unit,
    onEdit: () -> Unit,
    onViewDetail: () -> Unit,
    onDelete: () -> Unit,
    onToggleFocus: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            BottomSheetAction(
                icon = if (task.isCompleted) Icons.Default.RadioButtonUnchecked
                else Icons.Default.CheckCircle,
                label = if (task.isCompleted) "取消完成" else "完成",
                onClick = onCompleteToggle
            )

            BottomSheetAction(
                icon = Icons.Default.SkipNext,
                label = if (task.taskType == com.example.toodo.domain.model.TaskType.ONE_TIME) "推迟到明天"
                else "跳过今天",
                onClick = onDefer
            )

            BottomSheetAction(
                icon = Icons.Default.Edit,
                label = "编辑任务",
                onClick = onEdit
            )

            BottomSheetAction(
                icon = Icons.AutoMirrored.Filled.OpenInNew,
                label = "查看详情",
                onClick = onViewDetail
            )

            BottomSheetAction(
                icon = if (task.isFocusTask) Icons.Default.Star else Icons.Default.StarBorder,
                label = if (task.isFocusTask) "取消聚焦" else "标记聚焦",
                onClick = onToggleFocus
            )

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            BottomSheetAction(
                icon = Icons.Default.Delete,
                label = "删除",
                tint = MaterialTheme.colorScheme.error,
                onClick = onDelete
            )
        }
    }
}

@Composable
private fun BottomSheetAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = tint
        )
    }
}
