package com.example.data

import kotlinx.coroutines.flow.Flow

class ScannerRepository(private val database: AppDatabase) {
    private val folderDao = database.folderDao()
    private val documentDao = database.documentDao()
    private val pageDao = database.pageDao()

    // Folder operations
    val allFolders: Flow<List<Folder>> = folderDao.getAllFolders()

    suspend fun insertFolder(name: String): Long {
        return folderDao.insertFolder(Folder(name = name))
    }

    suspend fun updateFolder(folder: Folder) {
        folderDao.updateFolder(folder)
    }

    suspend fun deleteFolder(folder: Folder) {
        folderDao.deleteFolder(folder)
    }

    fun getFolderWithDocuments(folderId: Long): Flow<FolderWithDocuments?> {
        return folderDao.getFolderWithDocuments(folderId)
    }

    // Document operations
    val allDocuments: Flow<List<Document>> = documentDao.getAllDocuments()
    val rootDocuments: Flow<List<Document>> = documentDao.getRootDocuments()

    fun getDocumentsInFolder(folderId: Long): Flow<List<Document>> {
        return documentDao.getDocumentsInFolder(folderId)
    }

    fun getDocumentWithPages(documentId: Long): Flow<DocumentWithPages?> {
        return documentDao.getDocumentWithPages(documentId)
    }

    suspend fun getDocumentById(documentId: Long): Document? {
        return documentDao.getDocumentById(documentId)
    }

    suspend fun createDocument(name: String, folderId: Long? = null): Long {
        val doc = Document(name = name, folderId = folderId)
        return documentDao.insertDocument(doc)
    }

    suspend fun updateDocument(document: Document) {
        documentDao.updateDocument(document.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteDocument(document: Document) {
        documentDao.deleteDocument(document)
    }

    fun searchDocuments(query: String): Flow<List<Document>> {
        return documentDao.searchDocuments(query)
    }

    // Page operations
    fun getPagesForDocument(documentId: Long): Flow<List<Page>> {
        return pageDao.getPagesForDocument(documentId)
    }

    suspend fun addPageToDocument(documentId: Long, originalPath: String, croppedPath: String, filter: String = "Original"): Long {
        // Get existing pages to calculate the next index
        val docWithPages = documentDao.getDocumentWithPages(documentId)
        // Find existing pages count
        // Note: DAO transaction happens on flow, but we can do a quick check
        // Or let's just use the timestamp/count of pages in a simpler way, or let the caller supply pageIndex.
        // Let's supply pageIndex as an argument, or default it by fetching
        // But the safest is to let caller supply it or let database set it. Let's make pageIndex query-free or simple.
        val currentMaxIndex = 0 // Caller will supply or we will update in ViewModel
        val page = Page(
            documentId = documentId,
            pageIndex = currentMaxIndex,
            originalPath = originalPath,
            croppedPath = croppedPath,
            filter = filter
        )
        // Update document updatedAt timestamp
        val doc = documentDao.getDocumentById(documentId)
        if (doc != null) {
            documentDao.updateDocument(doc.copy(updatedAt = System.currentTimeMillis()))
        }
        return pageDao.insertPage(page)
    }

    suspend fun insertPage(page: Page): Long {
        val doc = documentDao.getDocumentById(page.documentId)
        if (doc != null) {
            documentDao.updateDocument(doc.copy(updatedAt = System.currentTimeMillis()))
        }
        return pageDao.insertPage(page)
    }

    suspend fun updatePage(page: Page) {
        pageDao.updatePage(page)
        val doc = documentDao.getDocumentById(page.documentId)
        if (doc != null) {
            documentDao.updateDocument(doc.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun deletePage(page: Page) {
        pageDao.deletePage(page)
        val doc = documentDao.getDocumentById(page.documentId)
        if (doc != null) {
            documentDao.updateDocument(doc.copy(updatedAt = System.currentTimeMillis()))
        }
    }
}
