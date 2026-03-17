package com.familychurch.app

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.familychurch.app.data.DraftManager
import com.familychurch.app.data.DraftPost
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DraftsScreen(
    onBackClick: () -> Unit,
    onDraftClick: (String) -> Unit,
    onMenuClick: () -> Unit
) {
    val context = LocalContext.current
    val draftManager = remember { DraftManager(context) }
    var drafts by remember { mutableStateOf<List<DraftPost>>(emptyList()) }
    var showDeleteDialog by remember { mutableStateOf<DraftPost?>(null) }
    
    // Load drafts
    LaunchedEffect(Unit) {
        drafts = draftManager.getAllDrafts()
        android.util.Log.d("DraftsScreen", "Loaded ${drafts.size} drafts")
    }
    
    // Remove the TopAppBar since MainActivity handles it
    if (drafts.isEmpty()) {
        // Empty state
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Icon(
                    Icons.Default.Drafts,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
                Text(
                    "No drafts yet",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Your draft posts will appear here",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
        }
    } else {
        // Drafts list
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(drafts) { draft ->
                DraftItem(
                    draft = draft,
                    onClick = { 
                        android.util.Log.d("DraftsScreen", "Draft clicked: ${draft.id}")
                        onDraftClick(draft.id) 
                    },
                    onDeleteClick = { showDeleteDialog = draft }
                )
            }
        }
    }
    
    // Delete confirmation dialog
    showDeleteDialog?.let { draft ->
        AlertDialog(
            onDismissRequest = { showDeleteDialog = null },
            title = { Text("Delete Draft") },
            text = { Text("Are you sure you want to delete this draft? This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        draftManager.deleteDraft(draft.id)
                        drafts = draftManager.getAllDrafts()
                        showDeleteDialog = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun DraftItem(
    draft: DraftPost,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth(),
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    // Post type badge
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = getPostTypeColor(draft.type).copy(alpha = 0.1f),
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                getPostTypeIcon(draft.type),
                                contentDescription = null,
                                modifier = Modifier.size(12.dp),
                                tint = getPostTypeColor(draft.type)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                getPostTypeLabel(draft.type),
                                style = MaterialTheme.typography.labelSmall,
                                color = getPostTypeColor(draft.type),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    
                    // Content preview
                    val contentText = android.text.Html.fromHtml(
                        draft.content,
                        android.text.Html.FROM_HTML_MODE_COMPACT
                    ).toString().trim()
                    
                    Text(
                        text = if (contentText.isNotBlank()) contentText else "Empty draft",
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        color = if (contentText.isNotBlank()) 
                            MaterialTheme.colorScheme.onSurface 
                        else 
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                    
                    Spacer(Modifier.height(8.dp))
                    
                    // Last updated
                    val dateFormat = SimpleDateFormat("MMM dd, yyyy 'at' HH:mm", Locale.getDefault())
                    Text(
                        text = "Last updated: ${dateFormat.format(Date(draft.updatedAt))}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
                
                // Delete button
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete draft",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}