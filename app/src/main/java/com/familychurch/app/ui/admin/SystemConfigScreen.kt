package com.familychurch.app.ui.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun SystemConfigScreen() {
    var allowUserPosts by remember { mutableStateOf(true) }
    var requirePostApproval by remember { mutableStateOf(false) }
    var enableNotifications by remember { mutableStateOf(true) }
    var maxPostLength by remember { mutableStateOf(500) }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                ConfigSection(title = "Post Settings") {
                    ConfigToggle(
                        title = "Allow User Posts",
                        description = "Allow regular users to create posts",
                        checked = allowUserPosts,
                        onCheckedChange = { allowUserPosts = it }
                    )
                    
                    ConfigToggle(
                        title = "Require Post Approval",
                        description = "All posts must be approved by admin",
                        checked = requirePostApproval,
                        onCheckedChange = { requirePostApproval = it }
                    )
                    
                    ConfigSlider(
                        title = "Max Post Length",
                        description = "Maximum characters allowed in posts",
                        value = maxPostLength,
                        onValueChange = { maxPostLength = it },
                        valueRange = 100f..1000f
                    )
                }
            }
            
            item {
                ConfigSection(title = "Notification Settings") {
                    ConfigToggle(
                        title = "Enable Notifications",
                        description = "Send push notifications to users",
                        checked = enableNotifications,
                        onCheckedChange = { enableNotifications = it }
                    )
                }
            }
            
            item {
                ConfigSection(title = "Feature Toggles") {
                    ConfigToggle(
                        title = "Songs Feature",
                        description = "Enable songs and chords section",
                        checked = true,
                        onCheckedChange = { }
                    )
                    
                    ConfigToggle(
                        title = "YouTube Videos",
                        description = "Enable YouTube video integration",
                        checked = true,
                        onCheckedChange = { }
                    )
                }
            }
            
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { /* Save configuration */ },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Configuration")
                }
            }
        }
    }
}

@Composable
private fun ConfigSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            content()
        }
    }
}

@Composable
private fun ConfigToggle(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun ConfigSlider(
    title: String,
    description: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold
            )
        }
        
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.toInt()) },
            valueRange = valueRange,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}