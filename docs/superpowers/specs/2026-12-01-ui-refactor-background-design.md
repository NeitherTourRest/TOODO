# UI 重构 + 自定义背景 设计说明

日期：2026-12-01
状态：执行中（按用户指令直接推进，不等设计确认）

## 目标

1. 去掉仓库/APK 内置的整套背景图（`assets/screens`、`assets/bangbang`，含 GIF），背景不再依赖打包图。
2. 背景改成用户可自定义：默认水彩渐变 / 纯色 / 本地图片；可调遮罩和模糊。
3. 全面优化 UI：修正 edge-to-edge 双重 inset、表单类型 Chip 溢出、优先级排序、搜索/编辑/分类入口等排版与流程问题。
4. 补动画：页面切换、列表增删、已完成区展开、卡片按压、统计圆环、表单类型切换。

## 方案

### 背景

- 全局单张背景，由 `AppBackground` 绘制在 `ToodoNavHost` 最底层。
- 三种模式：
  - `watercolor`：用主题色 Canvas 绘制水彩渐变，无图片资源（默认）。
  - `plain`：纯 `colorScheme.background`。
  - `custom`：用户从相册选图，复制到 `filesDir/backgrounds/`，解码时按屏幕尺寸采样，避免 OOM。
- 调节项：遮罩 0–70%、模糊 0–24dp（Android 12+ 生效，低版本自动忽略）。
- 设置路径：设置 → 背景，带实时预览、选图、恢复默认。
- `darkMode` 偏好同时接入 `ToodoTheme`，主题设置真正生效。

### UI 重构

- 外层 `Scaffold` 统一处理系统栏 inset；内层页面 `contentWindowInsets = 0`、TopAppBar `windowInsets = 0`，消除双重状态栏/导航栏留白。
- 今日页：修复优先级排序；新增页内搜索；已完成区默认折叠并动画展开；列表项 `animateItem()`；任务卡按压缩放；BottomSheet 增加“编辑任务/查看详情”分流。
- 导航：新增 `BackgroundRoute`；打通 `AddTaskRoute(taskId)` 编辑入口、`TaskListRoute` 分类入口。
- 排版：标题使用 ZCOOL 展示字体，正文改用系统无衬线；调整字号/行高/字距；提高浅色主色对比度。
- 计划/统计/设置：统一卡片与分组节奏，月份切换与圆环加动画。
- 新建任务：4 个类型选项改 2×2 网格，避免窄屏溢出；类型切换加 `AnimatedContent`。

## 非目标

- 不引入网络图片、动态壁纸或每屏不同背景。
- 不修改 Widget 的 Glance 视觉。
- 不重做数据库结构。

## 验收

- `gradlew :app:assembleDebug` 通过。
- `app/src/main/assets` 不存在或为空，APK 不再打包背景图。
- 设置中可选择图片、调节遮罩/模糊、恢复默认，重启后保留。
- 今日搜索、编辑入口、分类列表入口可用。
