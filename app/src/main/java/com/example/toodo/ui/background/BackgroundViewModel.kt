package com.example.toodo.ui.background

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.toodo.data.local.background.BackgroundImageStore
import com.example.toodo.data.local.datastore.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

enum class BackgroundMode(val prefValue: String, val label: String) {
    WATERCOLOR("watercolor", "默认水彩"),
    PLAIN("plain", "纯色"),
    CUSTOM("custom", "自定义图片");

    companion object {
        fun from(value: String): BackgroundMode =
            entries.firstOrNull { it.prefValue == value } ?: WATERCOLOR
    }
}

data class BackgroundUiState(
    val mode: BackgroundMode = BackgroundMode.WATERCOLOR,
    val imageName: String? = null,
    val imageFile: File? = null,
    val dim: Float = 0.35f,
    val blur: Int = 0,
    val darkMode: String = "system"
) {
    val hasCustomImage: Boolean get() = imageName != null && imageFile?.exists() == true
}

private data class BackgroundPrefs(
    val mode: BackgroundMode,
    val imageName: String?,
    val dim: Float,
    val blur: Int
)

@HiltViewModel
class BackgroundViewModel @Inject constructor(
    private val userPreferences: UserPreferences,
    private val imageStore: BackgroundImageStore
) : ViewModel() {

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages = _messages.asSharedFlow()

    private val prefsFlow = combine(
        userPreferences.backgroundMode,
        userPreferences.backgroundImage,
        userPreferences.backgroundDim,
        userPreferences.backgroundBlur
    ) { mode, image, dim, blur ->
        BackgroundPrefs(
            mode = BackgroundMode.from(mode),
            imageName = image,
            dim = dim,
            blur = blur
        )
    }

    val uiState: StateFlow<BackgroundUiState> = combine(
        prefsFlow,
        userPreferences.darkMode
    ) { prefs, darkMode ->
        BackgroundUiState(
            mode = prefs.mode,
            imageName = prefs.imageName,
            imageFile = prefs.imageName?.let { imageStore.fileFor(it) },
            dim = prefs.dim,
            blur = prefs.blur,
            darkMode = darkMode
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BackgroundUiState()
    )

    fun setMode(mode: BackgroundMode) {
        if (mode == BackgroundMode.CUSTOM && !uiState.value.hasCustomImage) {
            _messages.tryEmit("先选择一张图片")
            return
        }
        viewModelScope.launch { userPreferences.setBackgroundMode(mode.prefValue) }
    }

    fun selectImage(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val name = imageStore.save(uri)
            if (name != null) {
                userPreferences.setBackgroundImage(name)
                userPreferences.setBackgroundMode(BackgroundMode.CUSTOM.prefValue)
                _messages.tryEmit("背景已更新")
            } else {
                _messages.tryEmit("图片读取失败，请换一张试试")
            }
            _isBusy.value = false
        }
    }

    fun resetBackground() {
        viewModelScope.launch {
            _isBusy.value = true
            imageStore.clear()
            userPreferences.setBackgroundImage(null)
            userPreferences.setBackgroundMode(BackgroundMode.WATERCOLOR.prefValue)
            _isBusy.value = false
            _messages.tryEmit("已恢复默认背景")
        }
    }

    fun setDim(value: Float) {
        viewModelScope.launch { userPreferences.setBackgroundDim(value) }
    }

    fun setBlur(value: Int) {
        viewModelScope.launch { userPreferences.setBackgroundBlur(value) }
    }

    fun setDarkMode(mode: String) {
        viewModelScope.launch { userPreferences.setDarkMode(mode) }
    }
}
