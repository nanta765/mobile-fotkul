package com.example.features.scan.presentation

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.errors.AppException
import com.example.core.utils.ImageCompressor
import com.example.features.pantry.data.PantryRepository
import com.example.features.pantry.domain.BulkLevel
import com.example.features.pantry.domain.IngredientCategory
import com.example.features.pantry.domain.PantryUpsertItemRequest
import com.example.features.scan.data.ScanRepository
import com.example.features.scan.domain.EditableScanIngredient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class ScanStep {
    PICK_SOURCE,
    PREVIEW,
    ANALYZING,
    CONFIRM,
    DONE,
    ERROR
}

data class ScanUiState(
    val step: ScanStep = ScanStep.PICK_SOURCE,
    val selectedImageUri: Uri? = null,
    val detectedItems: List<EditableScanIngredient> = emptyList(),
    val isSaving: Boolean = false,
    val savedCount: Int = 0,
    val errorMessage: String? = null,
    val isEmptyDetection: Boolean = false
)

class ScanViewModel(
    private val scanRepository: ScanRepository,
    private val pantryRepository: PantryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScanUiState())
    val uiState: StateFlow<ScanUiState> = _uiState.asStateFlow()

    fun onPhotoPicked(uri: Uri) {
        _uiState.update {
            it.copy(
                selectedImageUri = uri,
                step = ScanStep.PREVIEW,
                errorMessage = null,
                isEmptyDetection = false
            )
        }
    }

    fun pickDemoFridgePhoto(context: Context) {
        viewModelScope.launch {
            try {
                val uri = ImageCompressor.createDemoFridgePhotoUri(context)
                onPhotoPicked(uri)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        step = ScanStep.ERROR,
                        errorMessage = e.message ?: "Gagal menyiapkan foto contoh."
                    )
                }
            }
        }
    }

    fun retakePhoto() {
        _uiState.update {
            it.copy(
                selectedImageUri = null,
                step = ScanStep.PICK_SOURCE,
                errorMessage = null,
                isEmptyDetection = false
            )
        }
    }

    fun analyzePhoto(context: Context) {
        val uri = _uiState.value.selectedImageUri ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(step = ScanStep.ANALYZING, errorMessage = null, isEmptyDetection = false) }
            try {
                val payload = ImageCompressor.compressUriToBase64(context, uri)
                val response = scanRepository.scanPantry(payload.base64, payload.mimeType)
                if (response.detected.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            step = ScanStep.ERROR,
                            isEmptyDetection = true,
                            errorMessage = "Tidak ada bahan yang terlihat jelas di foto ini. Coba foto ulang dengan cahaya cukup atau tambah manual."
                        )
                    }
                    return@launch
                }
                val editable = response.detected.map { dto ->
                    val cat = IngredientCategory.fromApi(dto.category)
                    val amtStr = dto.estimatedCount?.let {
                        if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
                    } ?: "1"
                    EditableScanIngredient(
                        localId = UUID.randomUUID().toString(),
                        name = dto.name,
                        category = cat,
                        amountText = amtStr,
                        unit = dto.unit.orEmpty().ifBlank { "buah" },
                        confidence = dto.confidence,
                        bulkLevel = BulkLevel.fromApi(dto.bulkLevel)
                    )
                }
                _uiState.update {
                    it.copy(step = ScanStep.CONFIRM, detectedItems = editable)
                }
            } catch (e: AppException) {
                _uiState.update {
                    it.copy(step = ScanStep.ERROR, errorMessage = e.message)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        step = ScanStep.ERROR,
                        errorMessage = e.message ?: "Foto gagal dikirim. Periksa koneksimu lalu coba lagi."
                    )
                }
            }
        }
    }

    fun updateIngredient(updated: EditableScanIngredient) {
        _uiState.update { state ->
            state.copy(
                detectedItems = state.detectedItems.map {
                    if (it.localId == updated.localId) updated else it
                }
            )
        }
    }

    fun removeIngredient(localId: String) {
        _uiState.update { state ->
            state.copy(detectedItems = state.detectedItems.filterNot { it.localId == localId })
        }
    }

    fun addManualMissedIngredient() {
        val newItem = EditableScanIngredient(
            localId = UUID.randomUUID().toString(),
            name = "",
            category = IngredientCategory.MAIN,
            amountText = "1",
            unit = "buah",
            confidence = "high",
            bulkLevel = BulkLevel.SEDANG
        )
        _uiState.update { state ->
            state.copy(detectedItems = state.detectedItems + newItem)
        }
    }

    fun saveConfirmedIngredients() {
        val validItems = _uiState.value.detectedItems.filter { it.name.isNotBlank() }
        if (validItems.isEmpty()) {
            _uiState.update {
                it.copy(errorMessage = "Minimal harus ada 1 bahan sebelum disimpan ke kulkas.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            try {
                val requests = validItems.map { item ->
                    PantryUpsertItemRequest(
                        name = item.name.trim(),
                        category = item.category.apiValue,
                        amount = if (item.category == IngredientCategory.MAIN) {
                            item.amountText.replace(',', '.').toDoubleOrNull() ?: 1.0
                        } else null,
                        unit = if (item.category == IngredientCategory.MAIN) {
                            item.unit.trim().ifBlank { "buah" }
                        } else null,
                        available = true,
                        bulkLevel = if (item.category == IngredientCategory.BULK) {
                            item.bulkLevel.apiValue
                        } else null
                    )
                }
                pantryRepository.addPantryItems(requests)
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        savedCount = requests.size,
                        step = ScanStep.DONE
                    )
                }
            } catch (e: AppException) {
                _uiState.update { it.copy(isSaving = false, errorMessage = e.message) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isSaving = false, errorMessage = e.message ?: "Gagal menyimpan bahan.")
                }
            }
        }
    }

    class Factory(
        private val scanRepository: ScanRepository,
        private val pantryRepository: PantryRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ScanViewModel(scanRepository, pantryRepository) as T
    }
}
