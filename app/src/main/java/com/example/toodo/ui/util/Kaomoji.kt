package com.example.toodo.ui.util

/**
 * 🌸 Kaomoji mascots for the anime-themed TOODO app.
 * Each category has a distinct personality.
 */
object Kaomoji {

    // ── Hero mascot (appears on main screens) ──
    const val HERO_HAPPY     = "(◕‿◕✿)"
    const val HERO_WINK      = "(｡•̀ᴗ-)✧"
    const val HERO_PEACE     = "(=^･ω･^=)ﾉ"
    const val HERO_DETERMINED = "(•̀o•́)ง"
    const val HERO_CELEBRATE = "ヽ(〃＾▽＾〃)ﾉ"
    const val HERO_SLEEPY    = "(￣▽￣*)ゞ"
    const val HERO_SHOCKED   = "(⊙_⊙;)"
    const val HERO_PROUD     = "(￣^￣)ゞ"
    const val HERO_HEART     = "(｡♥‿♥｡)"

    // ── Task mascots ──
    const val TASK_DONE      = "(๑˃̵ᴗ˂̵)و ✨"
    const val TASK_NONE      = "(；一_一)"
    const val TASK_FOCUS     = "٩( ᐛ )و ⭐"
    const val TASK_URGENT    = "(；ﾞﾟ'ωﾟ'):"
    const val TASK_OVERDUE   = "( ´△｀)"
    const val TASK_COPIED    = "(￣ω￣;)"

    // ── Stats mascots ──
    const val STATS_GOOD     = "(*￣▽￣)b"
    const val STATS_GREAT    = "＼(^o^)／"
    const val STATS_OK       = "(´･ω･`)"
    const val STATS_TRY      = "(ง •̀_•́)ง"

    // ── Loading / Welcome ──
    const val LOADING        = "(•ө•)♡"
    const val WELCOME_MORNING = "おはよう！(^▽^)/"
    const val WELCOME_AFTERNOON = "こんにちは！(・∀・)ノ"
    const val WELCOME_EVENING = "こんばんは！(´ｰ｀)"
    const val GOODBYE        = "またね〜 (◍•ᴗ•◍)❤"

    // ── Empty states ──
    const val EMPTY_TASKS    = "(´・ω・`) 今天没有待办哦~"
    const val EMPTY_SEARCH   = "(◞‸◟) 找不到呢..."
    const val EMPTY_COMPLETE = "(〃＾▽＾〃) 全部完成啦！"

    // ── Decorative borders ──
    const val BORDER_TOP     = "＊*•̩̩͙✩•̩̩͙*˚ ＊*•̩̩͙✩•̩̩͙*˚"
    const val BORDER_BOTTOM  = "•*¨*•.¸¸☆*･ﾟ•*¨*•.¸¸☆"

    // ── Section headers (decorated) ──
    fun focusSection(count: Int) = "٩(ˊᗜˋ*)و ⭐ 聚焦任务 · $count"
    fun todaySection(completed: Int, total: Int) = "(◕ᴗ◕✿) 🌸 今日任务 · $completed/$total"
    fun completedSection(count: Int) = "(*˘︶˘*).｡.:*✨ 已完成 · $count"
    fun planSection() = "(・ω・)ノ 📅 计划"
    fun statsSection() = "(｀・ω・´) 📊 统计"
    fun settingsSection() = "(｡•́︿•̀｡) ⚙️ 设置"

    // ── Retry/freeze ──
    const val FREEZE_USE    = "(>人<;) 使用冻结卡！"
    const val FREEZE_EMPTY  = "(◞‸◟) 冻结卡用完啦"
}
