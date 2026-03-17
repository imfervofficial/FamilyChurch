package com.familychurch.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.familychurch.app.data.DevotionalPlan
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevotionalPlanDetailScreen(
    planId: String,
    onBackClick: () -> Unit
) {
    var plan by remember { mutableStateOf<DevotionalPlan?>(null) }
    var creator by remember { mutableStateOf<User?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isLiked by remember { mutableStateOf(false) }
    var likeCount by remember { mutableIntStateOf(0) }
    
    LaunchedEffect(planId) {
        try {
            val db = FirebaseFirestore.getInstance()
            val doc = db.collection("devotionalPlans").document(planId).get().await()
            
            if (doc.exists()) {
                plan = DevotionalPlan(
                    id = doc.id,
                    title = doc.getString("title") ?: "",
                    details = doc.getString("details") ?: "",
                    imageUrl = doc.getString("imageUrl"),
                    createdBy = doc.getString("createdBy") ?: "",
                    createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis(),
                    hashtags = (doc.get("hashtags") as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                    days = (doc.get("days") as? List<*>)?.mapNotNull { dayData ->
                        (dayData as? Map<*, *>)?.let {
                            com.familychurch.app.data.DevotionalDay(
                                dayNumber = (it["dayNumber"] as? Long)?.toInt() ?: 0,
                                title = it["title"] as? String ?: ""
                            )
                        }
                    } ?: emptyList()
                )
                
                // Load creator info
                val creatorId = doc.getString("createdBy") ?: ""
                if (creatorId.isNotEmpty()) {
                    val userDoc = db.collection("users").document(creatorId).get().await()
                    if (userDoc.exists()) {
                        creator = User(
                            id = creatorId,
                            email = userDoc.getString("email") ?: "",
                            name = userDoc.getString("name") ?: "Unknown",
                            profileImageUri = userDoc.getString("profileImageUri")
                        )
                    }
                }
            }
            isLoading = false
        } catch (e: Exception) {
            android.util.Log.e("DevotionalDetail", "Error loading plan: ${e.message}")
            isLoading = false
        }
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Devotional Plan") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (plan != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
            ) {
                // Plan Image
                if (plan!!.imageUrl != null) {
                    AsyncImage(
                        model = plan!!.imageUrl,
                        contentDescription = plan!!.title,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp),
                        contentScale = ContentScale.Crop
                    )
                }
                
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    // Title
                    Text(
                        plan!!.title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    
                    Spacer(Modifier.height(8.dp))
                    
                    // Details
                    Text(
                        plan!!.details,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    Spacer(Modifier.height(16.dp))
                    
                    HorizontalDivider()
                    
                    Spacer(Modifier.height(16.dp))
                    
                    // Creator Info with Days and Date
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val profileUri = creator?.profileImageUri
                            AsyncImage(
                                model = coil.request.ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current)
                                    .data(
                                        if (profileUri != null && profileUri.isNotEmpty()) {
                                            profileUri
                                        } else {
                                            "https://ui-avatars.com/api/?name=${(creator?.name ?: "Unknown").replace(" ", "+")}&background=4CAF50&color=fff&size=128"
                                        }
                                    )
                                    .crossfade(true)
                                    .build(),
                                contentDescription = null,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                            
                            Spacer(Modifier.width(12.dp))
                            
                            Column {
                                Text(
                                    creator?.name ?: "Unknown",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                
                                Text(
                                    "@${creator?.email?.substringBefore("@") ?: "unknown"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        
                        Column(
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                "${plan!!.days.size} days",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            
                            Text(
                                "Created ${formatDate(plan!!.createdAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    
                    Spacer(Modifier.height(16.dp))
                    
                    HorizontalDivider()
                    
                    Spacer(Modifier.height(24.dp))
                    
                    // Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = { /* TODO: Start plan */ },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF4CAF50)
                            )
                        ) {
                            Text("Start Plan", fontWeight = FontWeight.Bold)
                        }
                        
                        OutlinedButton(
                            onClick = { /* TODO: Save for later */ },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Save for Later", fontWeight = FontWeight.Bold)
                        }
                    }
                    
                    Spacer(Modifier.height(16.dp))
                    
                    // Like Button with Counter
                    OutlinedButton(
                        onClick = { 
                            isLiked = !isLiked
                            likeCount = if (isLiked) likeCount + 1 else likeCount - 1
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Like",
                            tint = if (isLiked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "$likeCount Likes",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    
                    Spacer(Modifier.height(24.dp))
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("Plan not found")
            }
        }
    }
}

private fun formatDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    return sdf.format(Date(timestamp))
}
