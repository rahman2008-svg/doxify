package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.util.ImageProcessor
import com.example.util.ImageProcessor.CropCorner
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File

class ScannerViewModel(private val repository: ScannerRepository) : ViewModel() {

    // UI Search query
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Active Folder selection (null means root dashboard)
    private val _currentFolder = MutableStateFlow<Folder?>(null)
    val currentFolder: StateFlow<Folder?> = _currentFolder.asStateFlow()

    // Folders list
    val folders: StateFlow<List<Folder>> = repository.allFolders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Documents list, filtered by search query and folder
    @OptIn(ExperimentalCoroutinesApi::class)
    val documents: StateFlow<List<Document>> = combine(
        _currentFolder,
        _searchQuery
    ) { folder, query ->
        Pair(folder, query)
    }.flatMapLatest { (folder, query) ->
        if (query.isNotEmpty()) {
            repository.searchDocuments(query)
        } else if (folder != null) {
            repository.getDocumentsInFolder(folder.id)
        } else {
            repository.rootDocuments
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active document with pages
    private val _activeDocumentId = MutableStateFlow<Long?>(null)
    @OptIn(ExperimentalCoroutinesApi::class)
    val activeDocument: StateFlow<DocumentWithPages?> = _activeDocumentId
        .flatMapLatest { id ->
            if (id != null) {
                repository.getDocumentWithPages(id)
            } else {
                flowOf(null)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Current capturing / cropping / filtering state
    var isNewDocumentScan by mutableStateOf(true) // True if creating a doc, false if adding page to activeDocument
    var capturedOriginalPath by mutableStateOf<String?>(null)
    var cropSourceBitmap by mutableStateOf<Bitmap?>(null)
    var warpedBitmap by mutableStateOf<Bitmap?>(null)
    var filteredBitmap by mutableStateOf<Bitmap?>(null)
    var activePageCorners by mutableStateOf<List<CropCorner>>(emptyList())
    var selectedFilter by mutableStateOf("Original") // "Original", "Magic Color", "Grayscale", "B&W", "Lighten"

    // PDF generation state
    var generatedPdfFile by mutableStateOf<File?>(null)
        private set

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectFolder(folder: Folder?) {
        _currentFolder.value = folder
    }

    fun setActiveDocument(documentId: Long?) {
        _activeDocumentId.value = documentId
        generatedPdfFile = null // reset pdf
    }

    // --- Database Operations ---

    fun createFolder(name: String) {
        viewModelScope.launch {
            repository.insertFolder(name)
        }
    }

    fun renameFolder(folder: Folder, newName: String) {
        viewModelScope.launch {
            repository.updateFolder(folder.copy(name = newName))
        }
    }

    fun deleteFolder(folder: Folder) {
        viewModelScope.launch {
            repository.deleteFolder(folder)
        }
    }

    fun createNewDocument(name: String, folderId: Long? = null, onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            val finalName = name.ifBlank { "Doc_${System.currentTimeMillis()}" }
            val id = repository.createDocument(finalName, folderId)
            onCreated(id)
        }
    }

    fun renameDocument(document: Document, newName: String) {
        viewModelScope.launch {
            repository.updateDocument(document.copy(name = newName))
        }
    }

    fun moveDocument(document: Document, folderId: Long?) {
        viewModelScope.launch {
            repository.updateDocument(document.copy(folderId = folderId))
        }
    }

    fun deleteDocument(document: Document) {
        viewModelScope.launch {
            repository.deleteDocument(document)
        }
    }

    fun deletePage(page: Page) {
        viewModelScope.launch {
            repository.deletePage(page)
            // Also delete the local files to keep storage clean
            try {
                File(page.originalPath).delete()
                File(page.croppedPath).delete()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    // --- Scanning / Page Processing Flow ---

    /**
     * Call when a new photo is captured. Load bitmap, set initial crop corners.
     */
    fun onPhotoCaptured(context: Context, path: String) {
        capturedOriginalPath = path
        val bitmap = ImageProcessor.loadBitmapFromFile(path)
        if (bitmap != null) {
            // Downscale to reasonable size for editing (e.g. max 1580px) to keep it fast and prevent OOM
            val maxDim = 1580f
            val scale = if (bitmap.width > maxDim || bitmap.height > maxDim) {
                kotlin.math.min(maxDim / bitmap.width, maxDim / bitmap.height)
            } else {
                1.0f
            }
            val editBitmap = if (scale < 1.0f) {
                Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * scale).toInt(),
                    (bitmap.height * scale).toInt(),
                    true
                )
            } else {
                bitmap
            }

            cropSourceBitmap = editBitmap
            selectedFilter = "Original"

            // Set initial crop corners (quadrilateral inset slightly from boundaries)
            val w = editBitmap.width.toFloat()
            val h = editBitmap.height.toFloat()
            activePageCorners = listOf(
                CropCorner(w * 0.1f, h * 0.1f), // Top-Left
                CropCorner(w * 0.9f, h * 0.1f), // Top-Right
                CropCorner(w * 0.9f, h * 0.9f), // Bottom-Right
                CropCorner(w * 0.1f, h * 0.9f)  // Bottom-Left
            )
        }
    }

    /**
     * Rotate current crop source bitmap by 90 degrees clockwise.
     */
    fun rotateCropSource() {
        val bitmap = cropSourceBitmap ?: return
        val matrix = android.graphics.Matrix().apply { postRotate(90f) }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        cropSourceBitmap = rotated

        // Reset crop corners to match new dimensions
        val w = rotated.width.toFloat()
        val h = rotated.height.toFloat()
        activePageCorners = listOf(
            CropCorner(w * 0.1f, h * 0.1f),
            CropCorner(w * 0.9f, h * 0.1f),
            CropCorner(w * 0.9f, h * 0.9f),
            CropCorner(w * 0.1f, h * 0.9f)
        )
    }

    /**
     * Perform perspective warp based on user corners.
     */
    fun applyCrop() {
        val source = cropSourceBitmap ?: return
        val corners = activePageCorners
        if (corners.size == 4) {
            val warped = ImageProcessor.warpPerspective(
                source,
                corners[0],
                corners[1],
                corners[2],
                corners[3]
            )
            warpedBitmap = warped
            filteredBitmap = warped // default
        }
    }

    /**
     * Preview selected enhancement filter.
     */
    fun applyFilterPreview(filterName: String) {
        val warped = warpedBitmap ?: return
        selectedFilter = filterName
        viewModelScope.launch {
            filteredBitmap = ImageProcessor.applyFilter(warped, filterName)
        }
    }

    /**
     * Commit the scanned page to the document.
     */
    fun savePage(context: Context, documentId: Long, onSaved: () -> Unit) {
        val rawPath = capturedOriginalPath ?: return
        val filtered = filteredBitmap ?: warpedBitmap ?: return

        viewModelScope.launch {
            // Save the filtered bitmap as the final page image
            val processedPath = ImageProcessor.saveBitmapToInternalStorage(context, filtered, "cropped_page")
            if (processedPath != null) {
                // Find current max page index in active document
                val count = activeDocument.value?.pages?.size ?: 0
                val page = Page(
                    documentId = documentId,
                    pageIndex = count,
                    originalPath = rawPath,
                    croppedPath = processedPath,
                    filter = selectedFilter
                )
                repository.insertPage(page)
                onSaved()
            }
        }
    }

    /**
     * Generates a PDF of the active document and sets state.
     */
    fun compileActiveDocumentToPdf(context: Context, docWithPages: DocumentWithPages, onDone: (File?) -> Unit) {
        viewModelScope.launch {
            val pages = docWithPages.pages.sortedBy { it.pageIndex }
            val paths = pages.map { it.croppedPath }
            val pdfFile = ImageProcessor.generatePdf(context, paths, docWithPages.document.name)
            generatedPdfFile = pdfFile
            onDone(pdfFile)
        }
    }

    override fun onCleared() {
        super.onCleared()
        // Clean up bitmap memory
        cropSourceBitmap?.recycle()
        warpedBitmap?.recycle()
        filteredBitmap?.recycle()
    }
}

class ScannerViewModelFactory(private val repository: ScannerRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ScannerViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return ScannerViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
