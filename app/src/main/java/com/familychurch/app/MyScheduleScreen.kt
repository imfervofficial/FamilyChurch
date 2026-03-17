package com.familychurch.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.familychurch.app.data.ServantSchedule
import com.familychurch.app.ui.theme.getScheduleStatusColor
import com.familychurch.app.ui.theme.getScheduleStatusContainerColor
import com.familychurch.app.ui.theme.getScheduleStatusOnColor
import com.familychurch.app.ui.theme.getScheduleStatusOnContainerColor

@Composable
fun MyScheduleScreen(
    authController: FirebaseAuthController = viewModel(),
    viewModel: ServantSchedulerViewModel = viewModel(),
    servantRequestViewModel: ServantRequestViewModel = viewModel()
) {
    val schedules by viewModel.schedules.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val currentUserId = authController.currentUser?.id
    val currentUserSubRole = authController.currentUser?.subRole
    
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var showDetailsDialog by remember { mutableStateOf(false) }
    var selectedSchedule by remember { mutableStateOf<ServantSchedule?>(null) }
    var showRequestDialog by remember { mutableStateOf(false) }
    var showDeclineDialog by remember { mutableStateOf(false) }
    var declineReason by remember { mutableStateOf("") }
    
    val context = androidx.compose.ui.platform.LocalContext.current
    val successMessage by servantRequestViewModel.successMessage.collectAsState()
    
    LaunchedEffect(Unit) {
        authController.refreshUserData()
    }
    
    LaunchedEffect(successMessage) {
        if (successMessage != null) {
            android.widget.Toast.makeText(context, successMessage, android.widget.Toast.LENGTH_SHORT).show()
            servantRequestViewModel.clearSuccess()
        }
    }
    
    val currentTime = System.currentTimeMillis()
    val ongoingSchedules = schedules.filter { 
        it.status != "done"
    }
    val doneSchedules = schedules.filter { 
        it.status == "done"
    }
    
    val mySchedules = ongoingSchedules.filter { schedule ->
        schedule.assignments.any { assignment ->
            assignment.userId == currentUserId && assignment.status == "confirmed"
        }
    }
    
    // For done schedules: Show to all servants and leaders
    val myDoneSchedules = if (currentUserSubRole == "Leaders" || currentUserSubRole == "Servant") {
        doneSchedules
    } else {
        emptyList()
    }
    
    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // Tabs
        TabRow(
            selectedTabIndex = selectedTabIndex,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Tab(
                selected = selectedTabIndex == 0,
                onClick = { selectedTabIndex = 0 },
                text = { Text("All Schedule") }
            )
            Tab(
                selected = selectedTabIndex == 1,
                onClick = { selectedTabIndex = 1 },
                text = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Assigned to me")
                        if (mySchedules.isNotEmpty()) {
                            Surface(
                                color = getScheduleStatusColor("pending"),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.padding(2.dp)
                            ) {
                                Text(
                                    mySchedules.size.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = getScheduleStatusOnColor("pending"),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            )
            Tab(
                selected = selectedTabIndex == 2,
                onClick = { selectedTabIndex = 2 },
                text = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Done Schedule")
                        if (myDoneSchedules.isNotEmpty()) {
                            Surface(
                                color = getScheduleStatusColor("done"),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.padding(2.dp)
                            ) {
                                Text(
                                    myDoneSchedules.size.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = getScheduleStatusOnColor("done"),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            )
        }
        
        // Content based on selected tab
        when (selectedTabIndex) {
            0 -> AllScheduleTab(
                schedules = ongoingSchedules,
                isLoading = isLoading,
                currentUserId = currentUserId,
                currentUserSubRole = currentUserSubRole,
                onScheduleClick = { schedule ->
                    selectedSchedule = schedule
                    showDetailsDialog = true
                },
                onRequestToJoin = { showRequestDialog = true },
                viewModel = viewModel
            )
            1 -> AssignedToMeTab(
                mySchedules = mySchedules,
                isLoading = isLoading,
                currentUserId = currentUserId,
                currentUserSubRole = currentUserSubRole,
                onScheduleClick = { schedule ->
                    selectedSchedule = schedule
                    showDetailsDialog = true
                },
                onRequestToJoin = { showRequestDialog = true }
            )
            2 -> DoneScheduleTab(
                myDoneSchedules = myDoneSchedules,
                isLoading = isLoading,
                onScheduleClick = { schedule ->
                    selectedSchedule = schedule
                    showDetailsDialog = true
                },
                currentUserSubRole = currentUserSubRole
            )
        }
    }
    
    if (showDetailsDialog && selectedSchedule != null) {
        ScheduleDetailsDialog(
            schedule = selectedSchedule!!,
            currentUserId = currentUserId ?: "",
            onDismiss = { 
                showDetailsDialog = false
                selectedSchedule = null
            },
            onConfirm = { scheduleId, userId ->
                viewModel.updateAssignmentStatus(scheduleId, userId, "confirmed")
                showDetailsDialog = false
                selectedSchedule = null
            },
            onDecline = { scheduleId, userId ->
                showDeclineDialog = true
            }
        )
    }
    
    if (showRequestDialog) {
        ServantRequestDialog(
            onDismiss = { showRequestDialog = false },
            onConfirm = { message ->
                val userId = authController.currentUser?.id ?: ""
                val userName = authController.currentUser?.name ?: ""
                val userEmail = authController.currentUser?.email ?: ""
                
                servantRequestViewModel.createRequest(userId, userName, userEmail, message)
                showRequestDialog = false
            }
        )
    }
    
    if (showDeclineDialog && selectedSchedule != null) {
        MyScheduleDeclineReasonDialog(
            onDismiss = { 
                showDeclineDialog = false
                declineReason = ""
            },
            onConfirm = { reason ->
                viewModel.updateAssignmentStatus(
                    selectedSchedule!!.id, 
                    currentUserId ?: "", 
                    "declined",
                    reason
                )
                showDeclineDialog = false
                showDetailsDialog = false
                selectedSchedule = null
                declineReason = ""
            }
        )
    }
}

@Composable
fun AllScheduleTab(
    schedules: List<ServantSchedule>,
    isLoading: Boolean,
    currentUserId: String?,
    currentUserSubRole: String?,
    onScheduleClick: (ServantSchedule) -> Unit,
    onRequestToJoin: () -> Unit,
    viewModel: ServantSchedulerViewModel
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    var scheduleToDelete by remember { mutableStateOf<ServantSchedule?>(null) }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        when {
            !com.familychurch.app.data.RoleManager.hasAnySubRole(com.familychurch.app.AuthControllerSingleton.getInstance().currentUser, "Leaders", "Servant") -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Icon(
                            Icons.Default.Group,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "You are not a servant yet",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Want to be part of our team?",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Button(
                            onClick = onRequestToJoin,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Send, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Request to Join")
                        }
                    }
                }
            }
            
            isLoading && schedules.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            
            schedules.isEmpty() -> {
                Card(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            "No Schedules Yet",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "No schedules have been created",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            
            else -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(schedules) { schedule ->
                        ScheduleCard(
                            schedule = schedule,
                            onDelete = {
                                scheduleToDelete = schedule
                                showDeleteDialog = true
                            },
                            onViewDetails = { onScheduleClick(schedule) },
                            showDeleteButton = currentUserSubRole == "Leaders"
                        )
                    }
                }
            }
        }
    }
    
    if (showDeleteDialog && scheduleToDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Schedule?") },
            text = { Text("Are you sure you want to delete this schedule? This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteSchedule(scheduleToDelete!!.id)
                        showDeleteDialog = false
                        scheduleToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = getScheduleStatusColor("declined")
                    )
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { 
                    showDeleteDialog = false
                    scheduleToDelete = null
                }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun AssignedToMeTab(
    mySchedules: List<ServantSchedule>,
    isLoading: Boolean,
    currentUserId: String?,
    currentUserSubRole: String?,
    onScheduleClick: (ServantSchedule) -> Unit,
    onRequestToJoin: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        when {
            !com.familychurch.app.data.RoleManager.hasAnySubRole(com.familychurch.app.AuthControllerSingleton.getInstance().currentUser, "Leaders", "Servant") -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Icon(
                            Icons.Default.Group,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "You are not a servant yet",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Want to be part of our team?",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Button(
                            onClick = onRequestToJoin,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Send, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Request to Join")
                        }
                    }
                }
            }
            
            isLoading && mySchedules.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            
            mySchedules.isEmpty() -> {
                Card(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            "No Schedules Yet",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "You haven't been assigned to any schedules",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            
            else -> {
                // Show count header
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = getScheduleStatusContainerColor("pending")
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Default.Assignment,
                            contentDescription = null,
                            tint = getScheduleStatusColor("pending"),
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            "${mySchedules.size} Assigned Schedule${if (mySchedules.size != 1) "s" else ""}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = getScheduleStatusOnContainerColor("pending")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(mySchedules) { schedule ->
                        ScheduleCard(
                            schedule = schedule,
                            onDelete = {},
                            onViewDetails = { onScheduleClick(schedule) },
                            showDeleteButton = false
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServantRequestDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var message by remember { mutableStateOf("") }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Request to Join Servant Team") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tell us why you want to join the servant team:")
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    placeholder = { Text("I want to serve...") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(message) },
                enabled = message.isNotBlank()
            ) {
                Text("Send Request")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyScheduleDeclineReasonDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Can't Attend?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Please let the leaders know why you can't attend:")
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    placeholder = { Text("I'm not available because...") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reason) },
                enabled = reason.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text("Submit")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}


@Composable
fun DoneScheduleTab(
    myDoneSchedules: List<ServantSchedule>,
    isLoading: Boolean,
    onScheduleClick: (ServantSchedule) -> Unit,
    currentUserSubRole: String?
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        when {
            !com.familychurch.app.data.RoleManager.hasAnySubRole(com.familychurch.app.AuthControllerSingleton.getInstance().currentUser, "Leaders", "Servant") -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Icon(
                            Icons.Default.Group,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "You are not a servant yet",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Join the servant team to see completed schedules",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
            
            isLoading && myDoneSchedules.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            
            myDoneSchedules.isEmpty() -> {
                Card(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            "No Completed Schedules",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Completed schedules will appear here",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            
            else -> {
                // Show count header
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = getScheduleStatusContainerColor("done")
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = getScheduleStatusColor("done"),
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            "${myDoneSchedules.size} Completed Schedule${if (myDoneSchedules.size != 1) "s" else ""}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = getScheduleStatusOnContainerColor("done")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(myDoneSchedules) { schedule ->
                        ScheduleCard(
                            schedule = schedule,
                            onDelete = {},
                            onViewDetails = { onScheduleClick(schedule) },
                            showDeleteButton = false
                        )
                    }
                }
            }
        }
    }
}
