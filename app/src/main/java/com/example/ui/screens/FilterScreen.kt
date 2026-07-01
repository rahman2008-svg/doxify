package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.FilterBAndW
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.InvertColors
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.ScannerViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterScreen(
    viewModel: ScannerViewModel,
    onNavigateToDocDetail: (Long) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val previewBitmap = viewModel.filteredBitmap ?: viewModel.warpedBitmap
    val activeFilter = viewModel.selectedFilter
    val isNewDoc = viewModel.isNewDocumentScan
    val activeDocId = viewModel.activeDocument.value?.document?.id

    var showNameDialog by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    val primaryColor = Color(0xFF008080) // Professional Teal
    val accentColor = Color(0xFF008080) // Teal Accent

    val filtersList = listOf(
        FilterOption("Original", Icons.Default.Photo, "Original scanned picture"),
        FilterOption("Magic Color", Icons.Default.AutoFixHigh, "Boost contrast and colors"),
        FilterOption("Grayscale", Icons.Default.InvertColors, "Convert to gray tones"),
        FilterOption("B&W", Icons.Default.FilterBAndW, "High contrast scan"),
        FilterOption("Lighten", Icons.Default.Contrast, "Clear shadows and background")
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Enhance Scan",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Back", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = primaryColor)
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 8.dp,
                color = Color.White,
                modifier = Modifier.navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onNavigateBack,
                        colors = ButtonDefaults.textButtonColors(contentColor = primaryColor)
                    ) {
                        Text("Back", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Button(
                        onClick = {
                            if (isNewDoc) {
                                showNameDialog = true
                            } else {
                                if (activeDocId != null) {
                                    isSaving = true
                                    viewModel.savePage(context, activeDocId) {
                                        isSaving = false
                                        Toast.makeText(context, "Page added successfully", Toast.LENGTH_SHORT).show()
                                        onNavigateToDocDetail(activeDocId)
                                    }
                                } else {
                                    Toast.makeText(context, "No active document", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("filter_save_trigger"),
                        enabled = !isSaving
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White)
                        } else {
                            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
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
            // 1. Image Preview Panel
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(16.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                if (previewBitmap != null) {
                    Image(
                        bitmap = previewBitmap.asImageBitmap(),
                        contentDescription = "Enhanced Page Preview",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    CircularProgressIndicator(color = accentColor)
                }
            }

            // 2. Filter Selector Slider
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(vertical = 16.dp)
            ) {
                Text(
                    text = "Select Document Enhancement Filter",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Gray,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
                )

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(filtersList) { option ->
                        val isSelected = option.name == activeFilter
                        Column(
                            modifier = Modifier
                                .width(88.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) Color(0xFFE0F2F1) else Color.Transparent)
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) primaryColor else Color.LightGray.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { viewModel.applyFilterPreview(option.name) }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = option.name,
                                tint = if (isSelected) primaryColor else Color.Gray,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = option.name,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) primaryColor else Color.DarkGray,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }

    // --- Document Name Dialog (For New Scan) ---
    if (showNameDialog) {
        val defaultName = remember {
            val sdf = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
            "Doxify_${sdf.format(Date())}"
        }
        var docName by remember { mutableStateOf(defaultName) }

        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = { Text("Save Document As") },
            text = {
                Column {
                    Text("Enter a name for your scanned document:", fontSize = 14.sp, color = Color.Gray)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = docName,
                        onValueChange = { docName = it },
                        label = { Text("Document Name") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primaryColor,
                            focusedLabelColor = primaryColor
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (docName.isNotBlank()) {
                            isSaving = true
                            showNameDialog = false
                            // Create document first
                            viewModel.createNewDocument(docName.trim(), viewModel.currentFolder.value?.id) { docId ->
                                // Save page with documentId
                                viewModel.savePage(context, docId) {
                                    isSaving = false
                                    Toast.makeText(context, "Document saved offline", Toast.LENGTH_SHORT).show()
                                    viewModel.setActiveDocument(docId)
                                    onNavigateToDocDetail(docId)
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
                    enabled = !isSaving
                ) {
                    Text("Save Document")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) {
                    Text("Cancel", color = primaryColor)
                }
            }
        )
    }
}

data class FilterOption(
    val name: String,
    val icon: ImageVector,
    val desc: String
)
