package com.familychurch.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminMigrationScreen(
    onBackClick: () -> Unit
) {
    var isRunning by remember { mutableStateOf(false) }
    var migrationResult by remember { mutableStateOf<MigrationResult?>(null) }
    var showConfirmDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Admin: Image Migration") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Warning Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            "Admin Only",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            "This is a one-time migration tool. Use with caution.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
            
            Spacer(Modifier.height(24.dp))
            
            // Info Card
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        "Profile Image Migration",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "This tool will:",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text("• Check all users in Firestore", style = MaterialTheme.typography.bodyMedium)
                    Text("• Find users with missing profile images", style = MaterialTheme.typography.bodyMedium)
                    Text("• Update Firestore with Cloudinary URLs", style = MaterialTheme.typography.bodyMedium)
                    Text("• Show results when complete", style = MaterialTheme.typography.bodyMedium)
                    
                    Spacer(Modifier.height(12.dp))
                    
                    Text(
                        "Note: This assumes images exist on Cloudinary. If an image doesn't exist, the app will show a fallback avatar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            
            Spacer(Modifier.height(24.dp))
            
            // Run Migration Button
            Button(
                onClick = { showConfirmDialog = true },
                enabled = !isRunning,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                if (isRunning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Running Migration...")
                } else {
                    Icon(Icons.Default.CloudUpload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Run Migration")
                }
            }
            
            // Results Card
            migrationResult?.let { result ->
                Spacer(Modifier.height(24.dp))
                
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (result.success) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.errorContainer
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            if (result.success) "✅ Migration Complete" else "❌ Migration Failed",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(12.dp))
                        
                        Text("Total Users: ${result.totalUsers}", style = MaterialTheme.typography.bodyMedium)
                        Text("Users Updated: ${result.usersUpdated}", style = MaterialTheme.typography.bodyMedium)
                        Text("Users Failed: ${result.usersFailed}", style = MaterialTheme.typography.bodyMedium)
                        
                        if (result.failedUsers.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Failed Users:",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            result.failedUsers.forEach { userName ->
                                Text("• $userName", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        
                        Spacer(Modifier.height(8.dp))
                        Text(
                            result.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
    
    // Confirmation Dialog
    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text("Confirm Migration") },
            text = {
                Text("This will update all users with missing profile images. This action cannot be undone. Continue?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirmDialog = false
                        isRunning = true
                        scope.launch {
                            try {
                                val result = AdminMigrationHelper.migrateAllUserImages()
                                migrationResult = result
                            } catch (e: Exception) {
                                migrationResult = MigrationResult(
                                    success = false,
                                    totalUsers = 0,
                                    usersUpdated = 0,
                                    usersFailed = 0,
                                    failedUsers = emptyList(),
                                    message = "Error: ${e.message}"
                                )
                            } finally {
                                isRunning = false
                            }
                        }
                    }
                ) {
                    Text("Yes, Run Migration")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
