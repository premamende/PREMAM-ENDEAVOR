package com.example.ui.screens

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppDatabaseSnapshot
import com.example.data.ClientDocument
import com.example.ui.Formatters
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun DocumentRegisterScreen(
    snapshot: AppDatabaseSnapshot,
    onSaveDocument: (ClientDocument) -> Unit,
    onCycleStatus: (String) -> Unit,
    onDeleteDocument: (String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf("All") }
    var showForm by remember { mutableStateOf(false) }
    var pendingDeleteDoc by remember { mutableStateOf<ClientDocument?>(null) }

    val categories = listOf("All", "KYC", "GST Filing", "Tax Return", "Agreement", "Audit Working Paper", "Financial Statement", "Other")

    val filtered = remember(snapshot.documents, snapshot.clients, search, categoryFilter) {
        snapshot.documents.filter { doc ->
            val clientName = snapshot.clients.find { it.id == doc.clientId }?.businessName.orEmpty()
            val matchesCat = categoryFilter == "All" || doc.category == categoryFilter
            val q = search.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                doc.title.lowercase().contains(q) ||
                doc.fileName.lowercase().contains(q) ||
                doc.referenceNo.lowercase().contains(q) ||
                clientName.lowercase().contains(q)
            matchesCat && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Client Document Register",
                subtitle = "${snapshot.documents.size} documents indexed locally with file metadata",
                actionLabel = "Upload Doc",
                actionTag = "upload_document_button",
                onActionClick = { showForm = true }
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiMetricCard(
                    title = "Verified Docs",
                    value = "${snapshot.documents.count { it.status == "Verified" }}",
                    subtitle = "Compliance ready",
                    icon = Icons.Default.Verified,
                    accentColor = EmeraldSuccess,
                    modifier = Modifier.weight(1f)
                )
                KpiMetricCard(
                    title = "Pending Review",
                    value = "${snapshot.documents.count { it.status == "Pending Review" }}",
                    subtitle = "Tap status pill to verify",
                    icon = Icons.Default.PendingActions,
                    accentColor = AmberWarning,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            SearchAndFilterBar(
                searchQuery = search,
                onSearchChange = { search = it },
                searchPlaceholder = "Search document title, file name, ref #, or client...",
                filterOptions = categories,
                selectedFilter = categoryFilter,
                onFilterSelected = { categoryFilter = it },
                searchTag = "doc_search_input"
            )
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No registered documents",
                    message = "Upload a file or log document metadata into the local register.",
                    actionLabel = "Register Document",
                    onAction = { showForm = true }
                )
            }
        } else {
            items(filtered, key = { it.id }) { doc ->
                val clientName = snapshot.clients.find { it.id == doc.clientId }?.businessName ?: "Unassigned Client"
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.Description, contentDescription = null, tint = TealAccent)
                                Column {
                                    Text(
                                        text = doc.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$clientName • ${doc.category}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(
                                onClick = { onCycleStatus(doc.id) },
                                shape = RoundedCornerShape(50),
                                color = androidx.compose.ui.graphics.Color.Transparent
                            ) {
                                StatusPill(doc.status)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "File: ${doc.fileName} (${Formatters.formatFileSize(doc.fileSizeBytes)})",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = NavyPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = doc.uploadedDate,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Period: ${doc.period} • Ref: ${doc.referenceNo.ifBlank { "-" }} • ${doc.mimeType}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { pendingDeleteDoc = doc }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete document", tint = RoseDanger)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        DocumentUploadDialog(
            snapshot = snapshot,
            onDismiss = { showForm = false },
            onSave = {
                onSaveDocument(it)
                showForm = false
            }
        )
    }

    pendingDeleteDoc?.let { doc ->
        ConfirmDeleteDialog(
            title = "Delete Document Entry?",
            message = "Remove '${doc.title}' (${doc.fileName}) from the document register?",
            confirmLabel = "Delete Document",
            onDismiss = { pendingDeleteDoc = null },
            onConfirm = {
                onDeleteDocument(doc.id)
                pendingDeleteDoc = null
            }
        )
    }
}

@Composable
private fun DocumentUploadDialog(
    snapshot: AppDatabaseSnapshot,
    onDismiss: () -> Unit,
    onSave: (ClientDocument) -> Unit
) {
    val context = LocalContext.current
    val clientOptions = snapshot.clients.map { "${it.code} - ${it.businessName}" }
    var selectedClientIdx by remember { mutableStateOf(0) }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("GST Filing") }
    var period by remember { mutableStateOf("") }
    var fileName by remember { mutableStateOf("") }
    var mimeType by remember { mutableStateOf("") }
    var fileSizeBytes by remember { mutableStateOf(0L) }
    var localUri by remember { mutableStateOf<String?>(null) }
    var referenceNo by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Pending Review") }
    var notes by remember { mutableStateOf("") }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            localUri = uri.toString()
            val meta = queryFileMetadata(context, uri)
            fileName = meta.first
            fileSizeBytes = meta.second
            mimeType = meta.third
            if (title.isBlank()) {
                title = fileName.substringBeforeLast(".")
            }
        }
    }

    FormDialogShell(
        title = "Register / Upload Document",
        confirmLabel = "Save Metadata",
        confirmEnabled = snapshot.clients.isNotEmpty() && title.isNotBlank() && fileName.isNotBlank(),
        onDismiss = onDismiss,
        onConfirm = {
            val client = snapshot.clients.getOrNull(selectedClientIdx) ?: return@FormDialogShell
            onSave(
                ClientDocument(
                    id = Formatters.newId("doc"),
                    clientId = client.id,
                    title = title.trim(),
                    category = category,
                    period = period.trim(),
                    fileName = fileName.trim(),
                    mimeType = mimeType.trim(),
                    fileSizeBytes = fileSizeBytes.coerceAtLeast(1024L),
                    localUri = localUri,
                    referenceNo = referenceNo.trim(),
                    uploadedDate = Formatters.todayIso(),
                    status = status,
                    notes = notes.trim()
                )
            )
        }
    ) {
        if (clientOptions.isNotEmpty()) {
            DropdownSelectorField(
                label = "Client",
                selectedValue = clientOptions[selectedClientIdx],
                options = clientOptions,
                onOptionSelected = { chosen ->
                    selectedClientIdx = clientOptions.indexOf(chosen).coerceAtLeast(0)
                }
            )
        } else {
            Text("Please add a client in Client Master first.", color = RoseDanger)
        }

        OutlinedButton(
            onClick = { filePicker.launch(arrayOf("*/*")) },
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("choose_device_file_button"),
            shape = RoundedCornerShape(10.dp)
        ) {
            Icon(Icons.Default.AttachFile, contentDescription = null, tint = TealAccent)
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (localUri == null) "Select File from Device (SAF)" else "Selected: $fileName")
        }

        Text(
            "Prototype stores document metadata & local URI reference only (no cloud storage).",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        LabeledTextField(title, { title = it }, "Document Title *", testTag = "doc_title_input")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DropdownSelectorField(
                label = "Category",
                selectedValue = category,
                options = listOf("KYC", "GST Filing", "Tax Return", "Agreement", "Audit Working Paper", "Financial Statement", "Other"),
                onOptionSelected = { category = it },
                modifier = Modifier.weight(1f)
            )
            DropdownSelectorField(
                label = "Status",
                selectedValue = status,
                options = listOf("Pending Review", "Verified", "Archived"),
                onOptionSelected = { status = it },
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LabeledTextField(fileName, { fileName = it }, "File Name *", modifier = Modifier.weight(1f), testTag = "doc_filename_input")
            LabeledTextField(period, { period = it }, "Period / FY", modifier = Modifier.weight(0.7f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LabeledTextField(mimeType, { mimeType = it }, "MIME Type", modifier = Modifier.weight(1f))
            LabeledTextField(referenceNo, { referenceNo = it }, "Ack / Ref No.", modifier = Modifier.weight(1f))
        }
        LabeledTextField(notes, { notes = it }, "Remarks", singleLine = false, maxLines = 2)
    }
}

private fun queryFileMetadata(context: Context, uri: Uri): Triple<String, Long, String> {
    var name = "document.pdf"
    var size = 0L
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
        if (cursor.moveToFirst()) {
            if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
            if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
        }
    }
    val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
    return Triple(name, size, mime)
}
