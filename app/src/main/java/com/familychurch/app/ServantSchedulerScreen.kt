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
import com.familychurch.app.data.*
import com.familychurch.app.ui.theme.getScheduleStatusColor
import com.familychurch.app.ui.theme.getScheduleStatusContainerColor
import com.familychurch.app.ui.theme.getScheduleStatusOnColor
import com.familychurch.app.ui.theme.getScheduleStatusOnContainerColor
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServantSchedulerScreen(
    authController: FirebaseAuthController = viewModel(),
    viewModel: ServantSchedulerViewModel = viewModel(),
    showCreateDialog: Boolean = false,
    onCreateDialogDismiss: () -> Unit = {},
    scheduleIdToShow: String? = null,
    navController: androidx.navigation.NavController? = null
) {
    val schedules by viewModel.schedules.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isSaving by viewModel.isSaving.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()
    
    // Filter to show only ongoing schedules (not done)
    val ongoingSchedules = schedules.filter { 
        it.status != "done"
    }
    
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showDetailsDialog by remember { mutableStateOf(false) }
    var selectedSchedule by remember { mutableStateOf<ServantSchedule?>(null) }
    var showDeclineDialog by remember { mutableStateOf(false) }
    
    val currentUserSubRole = authController.currentUser?.subRole
    val isLeader = com.familychurch.app.data.RoleManager.hasSubRole(authController.currentUser, "Leaders")
    val isServant = com.familychurch.app.data.RoleManager.hasAnySubRole(authController.currentUser, "Leaders", "Servant")
    
    // Show details dialog if scheduleIdToShow is provided
    LaunchedEffect(scheduleIdToShow, schedules) {
        if (scheduleIdToShow != null && schedules.isNotEmpty()) {
            val schedule = schedules.find { it.id == scheduleIdToShow }
            if (schedule != null) {
                selectedSchedule = schedule
                showDetailsDialog = true
            }
        }
    }
    
    // Auto-dismiss success message after 3 seconds
    LaunchedEffect(successMessage) {
        if (successMessage != null) {
            kotlinx.coroutines.delay(3000)
            viewModel.clearSuccess()
        }
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        successMessage?.let { message ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = getScheduleStatusContainerColor("confirmed")
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = getScheduleStatusColor("confirmed")
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        message,
                        color = getScheduleStatusOnContainerColor("confirmed")
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
        
        errorMessage?.let { error ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = getScheduleStatusContainerColor("declined")
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Error,
                        contentDescription = null,
                        tint = getScheduleStatusColor("declined")
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        error,
                        color = getScheduleStatusOnContainerColor("declined")
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
        
        if (isLoading && ongoingSchedules.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (ongoingSchedules.isEmpty()) {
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
                        "Create your first servant schedule",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(ongoingSchedules) { schedule ->
                    ScheduleCard(
                        schedule = schedule,
                        onDelete = {
                            selectedSchedule = schedule
                            showDeleteDialog = true
                        },
                        onViewDetails = {
                            selectedSchedule = schedule
                            showDetailsDialog = true
                        },
                        onEdit = {
                            navController?.navigate(EditServantScheduleRoute(schedule.id))
                        },
                        onMarkDone = {
                            viewModel.updateScheduleStatus(schedule.id, "done")
                        },
                        showDeleteButton = isLeader,
                        showEditButton = isLeader,
                        showDoneButton = isLeader && (schedule.status != "done")
                    )
                }
            }
        }
    }
    
    if (showCreateDialog) {
        CreateScheduleDialog(
            authController = authController,
            isSaving = isSaving,
            onDismiss = { 
                if (!isSaving) {
                    onCreateDialogDismiss()
                }
            },
            onConfirm = { date, time, eventType, assignments ->
                viewModel.createSchedule(
                    date = date,
                    time = time,
                    eventType = eventType,
                    assignments = assignments,
                    createdBy = authController.currentUser?.id ?: ""
                )
            },
            onScheduleSaved = {
                onCreateDialogDismiss()
            }
        )
    }
    
    if (showDeleteDialog && selectedSchedule != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Schedule?") },
            text = { Text("Are you sure you want to delete this schedule? This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteSchedule(selectedSchedule!!.id)
                        showDeleteDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = getScheduleStatusColor("declined")
                    )
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
    
    if (showDetailsDialog && selectedSchedule != null) {
        ScheduleDetailsDialog(
            schedule = selectedSchedule!!,
            currentUserId = authController.currentUser?.id ?: "",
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
    
    if (showDeclineDialog && selectedSchedule != null) {
        DeclineReasonDialog(
            onDismiss = { 
                showDeclineDialog = false
            },
            onConfirm = { reason ->
                viewModel.updateAssignmentStatus(
                    selectedSchedule!!.id, 
                    authController.currentUser?.id ?: "", 
                    "declined",
                    reason
                )
                showDeclineDialog = false
                showDetailsDialog = false
                selectedSchedule = null
            }
        )
    }
}

@Composable
fun ScheduleCard(
    schedule: ServantSchedule,
    onDelete: () -> Unit,
    onViewDetails: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onMarkDone: (() -> Unit)? = null,
    showDeleteButton: Boolean = true,
    showEditButton: Boolean = false,
    showDoneButton: Boolean = false
) {
    val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    val formattedDate = dateFormat.format(schedule.date.toDate())
    var showMenu by remember { mutableStateOf(false) }
    
    val cardColors = if (schedule.status == "done") {
        CardDefaults.cardColors(
            containerColor = getScheduleStatusContainerColor("done")
        )
    } else {
        CardDefaults.cardColors()
    }
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onViewDetails,
        colors = cardColors
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            schedule.eventType,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (schedule.status == "done") {
                            Surface(
                                color = getScheduleStatusColor("done"),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = getScheduleStatusOnColor("done")
                                    )
                                    Text(
                                        "Done",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = getScheduleStatusOnColor("done"),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.CalendarToday,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = getScheduleStatusColor("pending")
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            formattedDate,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Icon(
                            Icons.Default.AccessTime,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = getScheduleStatusColor("pending")
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            schedule.time,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                
                if (showEditButton || showDeleteButton || showDoneButton) {
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = "More options"
                            )
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            if (showEditButton && onEdit != null) {
                                DropdownMenuItem(
                                    text = { Text("Edit") },
                                    onClick = {
                                        showMenu = false
                                        onEdit()
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.Edit,
                                            contentDescription = null,
                                            tint = getScheduleStatusColor("pending")
                                        )
                                    }
                                )
                            }
                            if (showDoneButton && onMarkDone != null && (schedule.status == "ongoing" || schedule.status.isNullOrEmpty())) {
                                DropdownMenuItem(
                                    text = { Text("Mark as Done") },
                                    onClick = {
                                        showMenu = false
                                        onMarkDone()
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = getScheduleStatusColor("done")
                                        )
                                    }
                                )
                            }
                            if (showDeleteButton) {
                                DropdownMenuItem(
                                    text = { Text("Delete") },
                                    onClick = {
                                        showMenu = false
                                        onDelete()
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
            
            if (schedule.assignments.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Divider()
                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    "Assigned Servants:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                
                schedule.assignments.take(2).forEach { assignment ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = getScheduleStatusColor("pending")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                assignment.userName,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                buildString {
                                    append(assignment.role)
                                    assignment.instrument?.let { append(" - $it") }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        
                        // Status indicator
                        when (assignment.status) {
                            "confirmed" -> {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = getScheduleStatusColor("confirmed")
                                )
                            }
                            "declined" -> {
                                Icon(
                                    Icons.Default.Cancel,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = getScheduleStatusColor("declined")
                                )
                            }
                            else -> {
                                Icon(
                                    Icons.Default.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = getScheduleStatusColor("pending")
                                )
                            }
                        }
                    }
                }
                
                if (schedule.assignments.size > 2) {
                    Text(
                        "+${schedule.assignments.size - 2} more",
                        style = MaterialTheme.typography.labelSmall,
                        color = getScheduleStatusColor("pending"),
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 22.dp, top = 4.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateScheduleDialog(
    authController: FirebaseAuthController,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (com.google.firebase.Timestamp, String, String, List<ServantAssignment>) -> Unit,
    onScheduleSaved: () -> Unit
) {
    var selectedDate by remember { mutableStateOf<Date?>(null) }
    var selectedTime by remember { mutableStateOf("") }
    var selectedEventType by remember { mutableStateOf<EventType?>(null) }
    var assignments by remember { mutableStateOf<List<ServantAssignment>>(emptyList()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showAddAssignmentDialog by remember { mutableStateOf(false) }
    var hasSubmitted by remember { mutableStateOf(false) }
    
    val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    
    // Close dialog when saving completes
    LaunchedEffect(isSaving, hasSubmitted) {
        if (hasSubmitted && !isSaving) {
            kotlinx.coroutines.delay(500) // Small delay to show success
            onScheduleSaved()
        }
    }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Schedule") },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(selectedDate?.let { dateFormat.format(it) } ?: "Select Date")
                    }
                }
                
                item {
                    OutlinedTextField(
                        value = selectedTime,
                        onValueChange = { selectedTime = it },
                        label = { Text("Time (e.g., 7:00 PM)") },
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = { Icon(Icons.Default.AccessTime, contentDescription = null) }
                    )
                }
                
                item {
                    Text("Event Type:", style = MaterialTheme.typography.labelLarge)
                    EventType.values().forEach { eventType ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedEventType == eventType,
                                onClick = { selectedEventType = eventType }
                            )
                            Text(eventType.displayName)
                        }
                    }
                }
                
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Assignments (${assignments.size}):",
                            style = MaterialTheme.typography.labelLarge
                        )
                        IconButton(onClick = { showAddAssignmentDialog = true }) {
                            Icon(Icons.Default.Add, contentDescription = "Add")
                        }
                    }
                }
                
                items(assignments.size) { index ->
                    val assignment = assignments[index]
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    assignment.userName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    buildString {
                                        append(assignment.role)
                                        assignment.instrument?.let { append(" - $it") }
                                    },
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            IconButton(
                                onClick = {
                                    assignments = assignments.filterIndexed { i, _ -> i != index }
                                }
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (selectedDate != null && selectedTime.isNotBlank() && 
                        selectedEventType != null && assignments.isNotEmpty()) {
                        hasSubmitted = true
                        onConfirm(
                            com.google.firebase.Timestamp(selectedDate!!),
                            selectedTime,
                            selectedEventType!!.displayName,
                            assignments
                        )
                    }
                },
                enabled = !isSaving && selectedDate != null && selectedTime.isNotBlank() && 
                         selectedEventType != null && assignments.isNotEmpty()
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Saving...")
                } else {
                    Text("Create")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSaving
            ) {
                Text("Cancel")
            }
        }
    )
    
    if (showDatePicker) {
        DatePickerDialog(
            onDismiss = { showDatePicker = false },
            onDateSelected = { date ->
                selectedDate = date
                showDatePicker = false
            }
        )
    }
    
    if (showAddAssignmentDialog) {
        AddAssignmentDialog(
            authController = authController,
            onDismiss = { showAddAssignmentDialog = false },
            onConfirm = { assignment ->
                assignments = assignments + assignment
                showAddAssignmentDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerDialog(
    onDismiss: () -> Unit,
    onDateSelected: (Date) -> Unit
) {
    val datePickerState = rememberDatePickerState()
    
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    datePickerState.selectedDateMillis?.let {
                        onDateSelected(Date(it))
                    }
                }
            ) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerDialog(
    onDismiss: () -> Unit,
    onTimeSelected: (hour: Int, minute: Int) -> Unit
) {
    val timePickerState = rememberTimePickerState()
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Time") },
        text = {
            TimePicker(state = timePickerState)
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onTimeSelected(timePickerState.hour, timePickerState.minute)
                }
            ) {
                Text("OK")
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
fun AddAssignmentDialog(
    authController: FirebaseAuthController,
    existingAssignments: List<ServantAssignment> = emptyList(),
    onDismiss: () -> Unit,
    onConfirm: (ServantAssignment) -> Unit
) {
    val adminViewModel: com.familychurch.app.ui.admin.AdminViewModel = viewModel()
    val allUsers by adminViewModel.users.collectAsState()
    
    // Filter users to only show those with "Servant" or "Leaders" sub-role
    val users = remember(allUsers) {
        allUsers.filter { user ->
            com.familychurch.app.data.RoleManager.hasAnySubRole(user, "Servant", "Leaders")
        }
    }
    
    var selectedUser by remember { mutableStateOf<User?>(null) }
    var selectedRole by remember { mutableStateOf<ServantRole?>(null) }
    var selectedInstrument by remember { mutableStateOf<Instrument?>(null) }
    var showUserPicker by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Assignment", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                errorMessage?.let { error ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        )
                    ) {
                        Text(
                            error,
                            modifier = Modifier.padding(8.dp),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                
                OutlinedButton(
                    onClick = { showUserPicker = true },
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(selectedUser?.name ?: "Select User", style = MaterialTheme.typography.bodySmall)
                }
                
                Text("Role:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ServantRole.values().forEach { role ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedRole == role,
                                onClick = { selectedRole = role }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(role.displayName, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                
                Text("Instrument:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedInstrument == null,
                            onClick = { selectedInstrument = null }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("None", style = MaterialTheme.typography.bodyMedium)
                    }
                    Instrument.values().forEach { instrument ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedInstrument == instrument,
                                onClick = { selectedInstrument = instrument }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(instrument.displayName, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (selectedUser != null && selectedRole != null) {
                        // Check for duplicate assignment
                        val isDuplicate = existingAssignments.any { it.userId == selectedUser!!.id }
                        if (isDuplicate) {
                            errorMessage = "${selectedUser!!.name} is already assigned to this schedule"
                        } else {
                            onConfirm(
                                ServantAssignment(
                                    userId = selectedUser!!.id,
                                    userName = selectedUser!!.name,
                                    role = selectedRole!!.displayName,
                                    instrument = selectedInstrument?.displayName
                                )
                            )
                        }
                    }
                },
                enabled = selectedUser != null && selectedRole != null
            ) {
                Text("Add", style = MaterialTheme.typography.bodySmall)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", style = MaterialTheme.typography.bodySmall)
            }
        }
    )
    
    if (showUserPicker) {
        AlertDialog(
            onDismissRequest = { showUserPicker = false },
            title = { Text("Select User", style = MaterialTheme.typography.titleMedium) },
            text = {
                LazyColumn {
                    items(users) { user ->
                        TextButton(
                            onClick = {
                                selectedUser = user
                                showUserPicker = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(user.name, modifier = Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showUserPicker = false }) {
                    Text("Cancel", style = MaterialTheme.typography.bodySmall)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleDetailsDialog(
    schedule: ServantSchedule,
    currentUserId: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
    onDecline: (String, String) -> Unit
) {
    val dateFormat = SimpleDateFormat("EEEE, MMM dd, yyyy", Locale.getDefault())
    val formattedDate = dateFormat.format(schedule.date.toDate())
    
    val currentUserAssignment = schedule.assignments.find { it.userId == currentUserId }
    val isAssigned = currentUserAssignment != null
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { 
            Text(
                "Schedule Details",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            ) 
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = getScheduleStatusContainerColor("pending")
                    )
                ) {
                    Text(
                        schedule.eventType,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = getScheduleStatusOnContainerColor("pending"),
                        modifier = Modifier.padding(16.dp)
                    )
                }
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.CalendarToday,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = getScheduleStatusColor("pending")
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(formattedDate, style = MaterialTheme.typography.bodyMedium)
                }
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.AccessTime,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = getScheduleStatusColor("pending")
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(schedule.time, style = MaterialTheme.typography.bodyMedium)
                }
                
                Divider()
                
                Text(
                    "Assigned Servants (${schedule.assignments.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(schedule.assignments.size) { index ->
                        val assignment = schedule.assignments[index]
                        val isCurrentUser = assignment.userId == currentUserId
                        
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isCurrentUser) 
                                    getScheduleStatusContainerColor("pending")
                                else 
                                    MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Person,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = if (isCurrentUser) 
                                        getScheduleStatusColor("pending")
                                    else 
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        assignment.userName + if (isCurrentUser) " (You)" else "",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isCurrentUser) FontWeight.Bold else FontWeight.Medium
                                    )
                                    Text(
                                        buildString {
                                            append(assignment.role)
                                            assignment.instrument?.let { append(" - $it") }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                
                                when (assignment.status) {
                                    "confirmed" -> {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = "Confirmed",
                                            modifier = Modifier.size(18.dp),
                                            tint = getScheduleStatusColor("confirmed")
                                        )
                                    }
                                    "declined" -> {
                                        Icon(
                                            Icons.Default.Cancel,
                                            contentDescription = "Declined",
                                            modifier = Modifier.size(18.dp),
                                            tint = getScheduleStatusColor("declined")
                                        )
                                    }
                                    else -> {
                                        Icon(
                                            Icons.Default.Schedule,
                                            contentDescription = "Pending",
                                            modifier = Modifier.size(18.dp),
                                            tint = getScheduleStatusColor("pending")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isAssigned && currentUserAssignment?.status == "pending") {
                    OutlinedButton(
                        onClick = { 
                            onDecline(schedule.id, currentUserId)
                        },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Can't Go")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { 
                            onConfirm(schedule.id, currentUserId)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = getScheduleStatusColor("confirmed")
                        )
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Confirm")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }
                TextButton(onClick = onDismiss) {
                    Text("Close")
                }
            }
        },
        dismissButton = null
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeclineReasonDialog(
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
