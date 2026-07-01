package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.Document
import com.example.data.Folder
import com.example.ui.viewmodel.ScannerViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun DashboardScreen(
    viewModel: ScannerViewModel,
    onNavigateToScan: () -> Unit,
    onNavigateToDocDetail: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val documents by viewModel.documents.collectAsStateWithLifecycle()
    val currentFolder by viewModel.currentFolder.collectAsStateWithLifecycle()

    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var showRenameFolderDialog by remember { mutableStateOf<Folder?>(null) }
    var showRenameDocDialog by remember { mutableStateOf<Document?>(null) }
    var showMoveDocDialog by remember { mutableStateOf<Document?>(null) }

    val selectedCategory = remember { mutableStateOf("All Docs") }
    // Filter documents by category if selected
    val filteredDocs = remember(documents, selectedCategory.value) {
        when (selectedCategory.value) {
            "ID Cards" -> documents.filter { it.name.contains("ID", ignoreCase = true) || it.name.contains("Card", ignoreCase = true) }
            "Passport" -> documents.filter { it.name.contains("Passport", ignoreCase = true) || it.name.contains("Pass", ignoreCase = true) }
            "Books" -> documents.filter { it.name.contains("Book", ignoreCase = true) || it.name.contains("Page", ignoreCase = true) }
            "QR Code" -> documents.filter { it.name.contains("QR", ignoreCase = true) || it.name.contains("Code", ignoreCase = true) }
            else -> documents
        }
    }

    val primaryColor = Color(0xFF008080) // Professional Teal
    val accentColor = Color(0xFFE0F2F1) // Light Teal Container Accent

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .background(Color.White)
                    .statusBarsPadding()
            ) {
                // App Title
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(primaryColor)
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.DocumentScanner,
                                contentDescription = "Doxify Scan Logo",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Doxify",
                            color = Color(0xFF1E293B), // slate-800
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp
                        )
                    }
                    Text(
                        text = "OFFLINE",
                        color = primaryColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .background(accentColor, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                // Search Bar
                TextField(
                    value = searchQuery,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    placeholder = { Text("Search documents...", color = Color(0xFF64748B)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = Color(0xFF64748B)) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear", tint = Color(0xFF64748B))
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("search_bar_input"),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFFF1F5F9),
                        unfocusedContainerColor = Color(0xFFF1F5F9),
                        focusedTextColor = Color(0xFF1E293B),
                        unfocusedTextColor = Color(0xFF1E293B),
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                // Category Navigation Row
                CategoryTabsRow(
                    selectedCategory = selectedCategory.value,
                    onCategorySelected = { selectedCategory.value = it }
                )

                Spacer(modifier = Modifier.height(6.dp))
            }
        },
        floatingActionButton = {
            // Pulse Shutter FAB
            FloatingActionButton(
                onClick = {
                    viewModel.capturedOriginalPath = null
                    viewModel.cropSourceBitmap = null
                    viewModel.warpedBitmap = null
                    viewModel.filteredBitmap = null
                    viewModel.isNewDocumentScan = true
                    onNavigateToScan()
                },
                containerColor = primaryColor,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier
                    .padding(16.dp)
                    .size(64.dp)
                    .testTag("fab_camera_scan"),
                elevation = FloatingActionButtonDefaults.elevation(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CameraAlt,
                    contentDescription = "Scan Document",
                    modifier = Modifier.size(32.dp)
                )
            }
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFFF5F7F8))
        ) {
            // Breadcrumbs or Folder Selector Indicator
            if (currentFolder != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { viewModel.selectFolder(null) }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back to Root", tint = primaryColor)
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Root",
                        color = Color.Gray,
                        fontSize = 15.sp
                    )
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Arrow",
                        tint = Color.Gray,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = currentFolder!!.name,
                        color = primaryColor,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 100.dp)
            ) {
                // Quick Tools Grid Section (Only show on Root Dashboard)
                if (currentFolder == null && searchQuery.isEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            QuickToolItem(name = "PDF Tool", icon = Icons.Default.PictureAsPdf, tintColor = primaryColor) {
                                Toast.makeText(context, "Select a document below to export as PDF", Toast.LENGTH_SHORT).show()
                            }
                            QuickToolItem(name = "To Word", icon = Icons.Default.Description, tintColor = Color(0xFF6366F1)) {
                                Toast.makeText(context, "To Word conversion is offline-simulated", Toast.LENGTH_SHORT).show()
                            }
                            QuickToolItem(name = "ID Card", icon = Icons.Default.CreditCard, tintColor = Color(0xFFF97316)) {
                                Toast.makeText(context, "ID Card Scan mode is ready", Toast.LENGTH_SHORT).show()
                            }
                            QuickToolItem(name = "OCR", icon = Icons.Default.FindInPage, tintColor = Color(0xFF3B82F6)) {
                                Toast.makeText(context, "OCR: scanned text is extracted locally", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }

                // 1. Folders Section (Only show on Root Dashboard)
                if (currentFolder == null && searchQuery.isEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Folders",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1E293B)
                            )
                            TextButton(
                                onClick = { showCreateFolderDialog = true },
                                colors = ButtonDefaults.textButtonColors(contentColor = primaryColor)
                            ) {
                                Icon(Icons.Default.CreateNewFolder, contentDescription = "Add Folder")
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("New Folder")
                            }
                        }
                    }

                    if (folders.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .background(Color.White, RoundedCornerShape(16.dp))
                                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Outlined.Folder, contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(40.dp))
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("No folders created. Keep docs organized!", fontSize = 14.sp, color = Color.Gray)
                                }
                            }
                        }
                    } else {
                        item {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(folders) { folder ->
                                    FolderCard(
                                        folder = folder,
                                        onSelect = { viewModel.selectFolder(folder) },
                                        onLongSelect = { showRenameFolderDialog = folder }
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Documents Header
                item {
                    Text(
                        text = if (searchQuery.isNotEmpty()) "Search Results" else "Scanned Documents",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E293B),
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 10.dp)
                    )
                }

                // 3. Documents List / Grid
                val displayDocs = if (searchQuery.isNotEmpty()) documents else filteredDocs
                if (displayDocs.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(36.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.DocumentScanner,
                                contentDescription = null,
                                tint = Color.LightGray,
                                modifier = Modifier.size(80.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "No Scanned Documents Yet",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Gray
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Tap the camera button below to take a picture of any document, crop, filter, and save as PDF fully offline.",
                                fontSize = 14.sp,
                                color = Color.Gray,
                                modifier = Modifier.padding(horizontal = 12.dp),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    lineHeight = 20.sp,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            )
                        }
                    }
                } else {
                    items(displayDocs) { doc ->
                        DocumentListItem(
                            document = doc,
                            onClick = {
                                viewModel.setActiveDocument(doc.id)
                                onNavigateToDocDetail(doc.id)
                            },
                            onRename = { showRenameDocDialog = doc },
                            onDelete = { viewModel.deleteDocument(doc) },
                            onMove = { showMoveDocDialog = doc }
                        )
                    }
                }
            }
        }
    }

    // --- Dialogs ---

    // Create Folder Dialog
    if (showCreateFolderDialog) {
        var folderName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateFolderDialog = false },
            title = { Text("Create Folder") },
            text = {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    label = { Text("Folder Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = primaryColor,
                        focusedLabelColor = primaryColor
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (folderName.isNotBlank()) {
                            viewModel.createFolder(folderName.trim())
                            showCreateFolderDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = primaryColor)
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFolderDialog = false }) {
                    Text("Cancel", color = primaryColor)
                }
            }
        )
    }

    // Rename Folder Dialog / Delete Folder Option
    if (showRenameFolderDialog != null) {
        val folder = showRenameFolderDialog!!
        var folderName by remember { mutableStateOf(folder.name) }
        AlertDialog(
            onDismissRequest = { showRenameFolderDialog = null },
            title = { Text("Edit Folder") },
            text = {
                Column {
                    OutlinedTextField(
                        value = folderName,
                        onValueChange = { folderName = it },
                        label = { Text("Folder Name") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primaryColor,
                            focusedLabelColor = primaryColor
                        )
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            viewModel.deleteFolder(folder)
                            showRenameFolderDialog = null
                            Toast.makeText(context, "Folder deleted", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Delete Folder & Unlink Docs")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (folderName.isNotBlank() && folderName != folder.name) {
                            viewModel.renameFolder(folder, folderName.trim())
                        }
                        showRenameFolderDialog = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = primaryColor)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameFolderDialog = null }) {
                    Text("Cancel", color = primaryColor)
                }
            }
        )
    }

    // Rename Document Dialog
    if (showRenameDocDialog != null) {
        val doc = showRenameDocDialog!!
        var docName by remember { mutableStateOf(doc.name) }
        AlertDialog(
            onDismissRequest = { showRenameDocDialog = null },
            title = { Text("Rename Document") },
            text = {
                OutlinedTextField(
                    value = docName,
                    onValueChange = { docName = it },
                    label = { Text("Document Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = primaryColor,
                        focusedLabelColor = primaryColor
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (docName.isNotBlank()) {
                            viewModel.renameDocument(doc, docName.trim())
                            showRenameDocDialog = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = primaryColor)
                ) {
                    Text("Rename")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDocDialog = null }) {
                    Text("Cancel", color = primaryColor)
                }
            }
        )
    }

    // Move Document Dialog
    if (showMoveDocDialog != null) {
        val doc = showMoveDocDialog!!
        AlertDialog(
            onDismissRequest = { showMoveDocDialog = null },
            title = { Text("Move to Folder") },
            text = {
                Column {
                    Text("Select a folder below:")
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyColumn(modifier = Modifier.heightIn(max = 200.dp)) {
                        item {
                            Surface(
                                onClick = {
                                    viewModel.moveDocument(doc, null)
                                    showMoveDocDialog = null
                                    Toast.makeText(context, "Moved to Root", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                color = if (doc.folderId == null) Color.LightGray.copy(alpha = 0.3f) else Color.Transparent
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.FolderOpen, contentDescription = null, tint = primaryColor)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Unfiled / Root", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        items(folders) { f ->
                            Surface(
                                onClick = {
                                    viewModel.moveDocument(doc, f.id)
                                    showMoveDocDialog = null
                                    Toast.makeText(context, "Moved to ${f.name}", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                color = if (doc.folderId == f.id) Color.LightGray.copy(alpha = 0.3f) else Color.Transparent
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Folder, contentDescription = null, tint = accentColor)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(f.name)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMoveDocDialog = null }) {
                    Text("Close", color = primaryColor)
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderCard(
    folder: Folder,
    onSelect: () -> Unit,
    onLongSelect: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(140.dp)
            .height(95.dp)
            .combinedClickable(
                onClick = onSelect,
                onLongClick = onLongSelect
            ),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                imageVector = Icons.Default.Folder,
                contentDescription = "Folder",
                tint = Color(0xFF008080),
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = folder.name,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = Color(0xFF1E293B)
            )
        }
    }
}

@Composable
fun DocumentListItem(
    document: Document,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onMove: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    val formattedDate = remember(document.updatedAt) {
        val sdf = SimpleDateFormat("MMM dd, yyyy · hh:mm a", Locale.getDefault())
        sdf.format(Date(document.updatedAt))
    }

    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Document Icon Box
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFE0F2F1)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Description,
                    contentDescription = "Document",
                    tint = Color(0xFF008080),
                    modifier = Modifier.size(32.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Document Details
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = document.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = Color(0xFF1E293B),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = formattedDate,
                    fontSize = 12.sp,
                    color = Color(0xFF64748B)
                )
            }

            // Options menu button
            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Options",
                        tint = Color(0xFF64748B)
                    )
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Rename") },
                        onClick = {
                            showMenu = false
                            onRename()
                        },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) }
                    )
                    DropdownMenuItem(
                        text = { Text("Move to Folder") },
                        onClick = {
                            showMenu = false
                            onMove()
                        },
                        leadingIcon = { Icon(Icons.Default.DriveFileMove, contentDescription = null) }
                    )
                    Divider()
                    DropdownMenuItem(
                        text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                        onClick = {
                            showMenu = false
                            onDelete()
                        },
                        leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) }
                    )
                }
            }
        }
    }
}

@Composable
fun CategoryTabsRow(selectedCategory: String, onCategorySelected: (String) -> Unit) {
    val categories = listOf("All Docs", "ID Cards", "Passport", "Books", "QR Code")
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
    ) {
        items(categories) { category ->
            val isSelected = category == selectedCategory
            Surface(
                onClick = { onCategorySelected(category) },
                shape = RoundedCornerShape(20.dp),
                color = if (isSelected) Color(0xFFE0F2F1) else Color.Transparent,
                border = if (isSelected) null else BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                Text(
                    text = category,
                    color = if (isSelected) Color(0xFF008080) else Color(0xFF64748B),
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
fun QuickToolItem(name: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tintColor: Color, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(80.dp)
            .clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White)
                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = name,
                tint = tintColor,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = name,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF64748B)
        )
    }
}

