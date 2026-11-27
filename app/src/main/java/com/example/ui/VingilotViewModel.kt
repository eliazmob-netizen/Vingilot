package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.export.ObjExporter
import com.example.model.AtmospherePreset
import com.example.model.CameraPreset
import com.example.model.EarendilCameraPreset
import com.example.model.MeshStats
import com.example.model.MiniVingilotCameraPreset
import com.example.model.RenderMode
import com.example.model.SettingsRepository
import com.example.model.ViewerSubject
import com.example.model.VingilotSettings
import com.example.threed.mesh.MaterialType
import com.example.threed.texture.MaterialTextures
import com.example.threed.texture.ProceduralTextureGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

sealed interface ExportUiState {
    data object Idle : ExportUiState
    data object Exporting : ExportUiState
    data class Success(val message: String) : ExportUiState
    data class Error(val message: String) : ExportUiState
}

class VingilotViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = SettingsRepository(application)

    val settings: StateFlow<VingilotSettings> = repo.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = repo.readSettings(),
    )

    private val _activeSubject = MutableStateFlow(ViewerSubject.SHIP_VINGILOT)
    val activeSubject: StateFlow<ViewerSubject> = _activeSubject.asStateFlow()

    private val _activeCamera = MutableStateFlow(CameraPreset.FULL_SHIP)
    val activeCamera: StateFlow<CameraPreset> = _activeCamera.asStateFlow()

    private val _activeMiniCamera = MutableStateFlow(MiniVingilotCameraPreset.FULL_BOAT)
    val activeMiniCamera: StateFlow<MiniVingilotCameraPreset> = _activeMiniCamera.asStateFlow()

    private val _activeEarendilCamera = MutableStateFlow(EarendilCameraPreset.FULL_HERO)
    val activeEarendilCamera: StateFlow<EarendilCameraPreset> = _activeEarendilCamera.asStateFlow()

    private val _renderMode = MutableStateFlow(RenderMode.REALISTIC_PBR)
    val renderMode: StateFlow<RenderMode> = _renderMode.asStateFlow()

    private val _meshStats = MutableStateFlow(MeshStats())
    val meshStats: StateFlow<MeshStats> = _meshStats.asStateFlow()

    private val _hudVisible = MutableStateFlow(true)
    val hudVisible: StateFlow<Boolean> = _hudVisible.asStateFlow()

    private val _tabletPortraitPreview = MutableStateFlow(false)
    val tabletPortraitPreview: StateFlow<Boolean> = _tabletPortraitPreview.asStateFlow()

    private val _texturePreviews = MutableStateFlow<Map<MaterialType, MaterialTextures>>(emptyMap())
    val texturePreviews: StateFlow<Map<MaterialType, MaterialTextures>> = _texturePreviews.asStateFlow()

    private val _exportState = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

    init {
        loadTexturePreviews()
    }

    private fun loadTexturePreviews() {
        viewModelScope.launch(Dispatchers.IO) {
            kotlinx.coroutines.delay(1400)
            val loaded = ProceduralTextureGenerator.loadOrGenerateAll(getApplication())
            val previewKeys = setOf(
                MaterialType.NIMBRETHIL_WOOD,
                MaterialType.ELVEN_SAIL,
                MaterialType.ELVEN_SAIL_PLAIN,
                MaterialType.DECK_PLANKS,
            )
            val kept = HashMap<MaterialType, MaterialTextures>(previewKeys.size)
            for ((mat, tex) in loaded) {
                if (mat in previewKeys) {
                    kept[mat] = tex
                } else {
                    tex.albedo.recycle()
                    tex.normal.recycle()
                    tex.roughAo.recycle()
                }
            }
            _texturePreviews.value = kept
        }
    }

    fun updateStats(stats: MeshStats) {
        _meshStats.value = stats
    }

    fun selectSubject(subject: ViewerSubject) {
        _activeSubject.value = subject
        when (subject) {
            ViewerSubject.HERO_EARENDIL -> _activeEarendilCamera.value = EarendilCameraPreset.FULL_HERO
            ViewerSubject.SHIP_MINI_VINGILOT -> _activeMiniCamera.value = MiniVingilotCameraPreset.FULL_BOAT
            ViewerSubject.SHIP_VINGILOT -> _activeCamera.value = CameraPreset.FULL_SHIP
        }
    }

    fun selectCamera(preset: CameraPreset) {
        _activeCamera.value = preset
    }

    fun selectMiniCamera(preset: MiniVingilotCameraPreset) {
        _activeMiniCamera.value = preset
    }

    fun selectEarendilCamera(preset: EarendilCameraPreset) {
        _activeEarendilCamera.value = preset
    }

    fun toggleRenderMode() {
        _renderMode.value = if (_renderMode.value == RenderMode.REALISTIC_PBR) {
            RenderMode.WIREFRAME
        } else {
            RenderMode.REALISTIC_PBR
        }
    }

    fun toggleHud() {
        _hudVisible.value = !_hudVisible.value
    }

    fun toggleTabletPortraitPreview() {
        _tabletPortraitPreview.value = !_tabletPortraitPreview.value
    }

    fun setTabletPortraitPreview(enabled: Boolean) {
        _tabletPortraitPreview.value = enabled
    }

    fun setAtmosphere(preset: AtmospherePreset) {
        repo.update { it.copy(atmosphere = preset) }
    }

    fun setWindStrength(value: Float) {
        repo.update { it.copy(windStrength = value) }
    }

    fun setWaveIntensity(value: Float) {
        repo.update { it.copy(waveIntensity = value) }
    }

    fun setSilmarilGlow(value: Float) {
        repo.update { it.copy(silmarilGlow = value) }
    }

    fun setStarDensity(value: Float) {
        repo.update { it.copy(starDensity = value) }
    }

    fun setWallpaperDistance(value: Float) {
        repo.update { it.copy(wallpaperDistance = value) }
    }

    fun toggleAutoOrbit() {
        repo.update { it.copy(autoOrbit = !it.autoOrbit) }
    }

    fun setShowOcean(show: Boolean) {
        repo.update { it.copy(showOcean = show) }
    }

    fun setHomeParallax(enabled: Boolean) {
        repo.update { it.copy(homeParallax = enabled) }
    }

    fun resetDefaults() {
        repo.update { VingilotSettings() }
    }

    fun exportToUri(uri: Uri) {
        val currentSubject = _activeSubject.value
        viewModelScope.launch {
            _exportState.value = ExportUiState.Exporting
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val resolver = getApplication<Application>().contentResolver
                    resolver.openOutputStream(uri)?.use { out ->
                        ObjExporter.writeZipBundle(getApplication(), out, currentSubject)
                    } ?: error("Cannot open destination file")
                }
            }
            val modelLabel = when (currentSubject) {
                ViewerSubject.HERO_EARENDIL -> "earendil.obj"
                ViewerSubject.SHIP_MINI_VINGILOT -> "mini_vingilot.obj"
                ViewerSubject.SHIP_VINGILOT -> "vingilot.obj"
            }
            _exportState.value = result.fold(
                onSuccess = { ExportUiState.Success("Exported $modelLabel, .mtl & PBR textures") },
                onFailure = { ExportUiState.Error(it.message ?: "Export failed") },
            )
        }
    }

    fun prepareShareFile(onReady: (File) -> Unit) {
        val currentSubject = _activeSubject.value
        viewModelScope.launch {
            _exportState.value = ExportUiState.Exporting
            val result = withContext(Dispatchers.IO) {
                runCatching { ObjExporter.exportToShareCacheFile(getApplication(), currentSubject) }
            }
            result.fold(
                onSuccess = { file ->
                    _exportState.value = ExportUiState.Idle
                    onReady(file)
                },
                onFailure = {
                    _exportState.value = ExportUiState.Error(it.message ?: "Share preparation failed")
                },
            )
        }
    }

    fun clearExportMessage() {
        _exportState.value = ExportUiState.Idle
    }

    override fun onCleared() {
        repo.release()
        _texturePreviews.value.values.forEach {
            it.albedo.recycle()
            it.normal.recycle()
            it.roughAo.recycle()
        }
        super.onCleared()
    }
}
