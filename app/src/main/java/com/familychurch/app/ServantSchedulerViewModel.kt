package com.familychurch.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.familychurch.app.data.ServantSchedule
import com.familychurch.app.data.ServantAssignment
import com.familychurch.app.data.EventType
import com.familychurch.app.data.NotificationsRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import android.util.Log
import java.text.SimpleDateFormat
import java.util.*

class ServantSchedulerViewModel : ViewModel() {
    private val firestore = FirebaseFirestore.getInstance()
    private val notificationsRepository = NotificationsRepository()
    
    private val _schedules = MutableStateFlow<List<ServantSchedule>>(emptyList())
    val schedules: StateFlow<List<ServantSchedule>> = _schedules.asStateFlow()
    
    private val _eventTypes = MutableStateFlow<List<String>>(emptyList())
    val eventTypes: StateFlow<List<String>> = _eventTypes.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()
    
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()
    
    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()
    
    init {
        loadSchedules()
        loadEventTypes()
    }
    
    fun loadEventTypes() {
        viewModelScope.launch {
            try {
                firestore.collection("event_types")
                    .orderBy("name")
                    .addSnapshotListener { snapshot, error ->
                        if (error != null) {
                            Log.e("ServantSchedulerVM", "Error loading event types: ${error.message}")
                            // Fallback to default event types
                            _eventTypes.value = EventType.values().map { it.displayName }
                            return@addSnapshotListener
                        }
                        
                        val customTypes = snapshot?.documents?.mapNotNull { doc ->
                            doc.getString("name")
                        } ?: emptyList()
                        
                        // Combine default and custom event types
                        val defaultTypes = EventType.values().map { it.displayName }
                        _eventTypes.value = defaultTypes + customTypes
                    }
            } catch (e: Exception) {
                Log.e("ServantSchedulerVM", "Error setting up event types listener: ${e.message}")
                _eventTypes.value = EventType.values().map { it.displayName }
            }
        }
    }
    
    fun addEventType(name: String) {
        viewModelScope.launch {
            try {
                val eventType = hashMapOf(
                    "name" to name,
                    "createdAt" to com.google.firebase.Timestamp.now()
                )
                
                firestore.collection("event_types")
                    .add(eventType)
                    .await()
                
                _successMessage.value = "Event type added successfully"
            } catch (e: Exception) {
                Log.e("ServantSchedulerVM", "Error adding event type: ${e.message}")
                _errorMessage.value = "Failed to add event type: ${e.message}"
            }
        }
    }
    
    fun loadSchedules() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                firestore.collection("servant_schedules")
                    .orderBy("date", Query.Direction.DESCENDING)
                    .addSnapshotListener { snapshot, error ->
                        if (error != null) {
                            Log.e("ServantSchedulerVM", "Error loading schedules: ${error.message}")
                            _errorMessage.value = "Error loading schedules: ${error.message}"
                            _isLoading.value = false
                            return@addSnapshotListener
                        }
                        
                        val schedulesList = snapshot?.documents?.mapNotNull { doc ->
                            try {
                                doc.toObject(ServantSchedule::class.java)?.copy(id = doc.id)
                            } catch (e: Exception) {
                                Log.e("ServantSchedulerVM", "Error parsing schedule: ${e.message}")
                                null
                            }
                        } ?: emptyList()
                        
                        _schedules.value = schedulesList
                        _isLoading.value = false
                    }
            } catch (e: Exception) {
                Log.e("ServantSchedulerVM", "Error setting up listener: ${e.message}")
                _errorMessage.value = "Error loading schedules: ${e.message}"
                _isLoading.value = false
            }
        }
    }
    
    fun createSchedule(
        date: com.google.firebase.Timestamp,
        time: String,
        eventType: String,
        assignments: List<ServantAssignment>,
        createdBy: String
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            _errorMessage.value = null
            _successMessage.value = null
            
            try {
                val schedule = ServantSchedule(
                    date = date,
                    time = time,
                    eventType = eventType,
                    assignments = assignments,
                    createdBy = createdBy,
                    createdAt = com.google.firebase.Timestamp.now()
                )
                
                // Save schedule to Firestore
                val docRef = firestore.collection("servant_schedules")
                    .add(schedule)
                    .await()
                
                Log.d("ServantSchedulerVM", "Schedule created successfully: ${docRef.id}")
                
                // Format date for notification
                val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                val formattedDate = dateFormat.format(date.toDate())
                
                // Send notifications to all assigned users
                assignments.forEach { assignment ->
                    try {
                        val roleText = if (assignment.instrument != null) {
                            "${assignment.role} - ${assignment.instrument}"
                        } else {
                            assignment.role
                        }
                        
                        notificationsRepository.createNotification(
                            userId = assignment.userId,
                            type = "schedule",
                            title = "New Schedule Assignment",
                            message = "You've been assigned as $roleText for $eventType on $formattedDate at $time",
                            postId = docRef.id,  // Use schedule ID as postId for navigation
                            actorId = createdBy,
                            userName = null,
                            userImage = null
                        )
                        
                        Log.d("ServantSchedulerVM", "Notification sent to ${assignment.userName}")
                    } catch (e: Exception) {
                        Log.e("ServantSchedulerVM", "Error sending notification to ${assignment.userName}: ${e.message}")
                    }
                }
                
                _successMessage.value = "Schedule saved successfully! Notifications sent to ${assignments.size} servant(s)."
                _isSaving.value = false
                
            } catch (e: Exception) {
                Log.e("ServantSchedulerVM", "Error creating schedule: ${e.message}")
                _errorMessage.value = "Failed to create schedule: ${e.message}"
                _isSaving.value = false
            }
        }
    }
    
    fun deleteSchedule(scheduleId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                firestore.collection("servant_schedules")
                    .document(scheduleId)
                    .delete()
                    .await()
                
                _successMessage.value = "Schedule deleted successfully"
                _isLoading.value = false
            } catch (e: Exception) {
                Log.e("ServantSchedulerVM", "Error deleting schedule: ${e.message}")
                _errorMessage.value = "Failed to delete schedule: ${e.message}"
                _isLoading.value = false
            }
        }
    }
    
    fun updateAssignmentStatus(scheduleId: String, userId: String, status: String, declineReason: String? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                // Get the schedule
                val docRef = firestore.collection("servant_schedules").document(scheduleId)
                val snapshot = docRef.get().await()
                val schedule = snapshot.toObject(ServantSchedule::class.java)
                
                if (schedule != null) {
                    // Update the assignment status
                    val updatedAssignments = schedule.assignments.map { assignment ->
                        if (assignment.userId == userId) {
                            assignment.copy(
                                status = status,
                                declineReason = if (status == "declined") declineReason else null
                            )
                        } else {
                            assignment
                        }
                    }
                    
                    // Save back to Firestore
                    docRef.update("assignments", updatedAssignments).await()
                    
                    // If declined with reason, notify leaders
                    if (status == "declined" && !declineReason.isNullOrBlank()) {
                        val assignment = schedule.assignments.find { it.userId == userId }
                        if (assignment != null) {
                            val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                            val formattedDate = dateFormat.format(schedule.date.toDate())
                            
                            // Send notification to schedule creator (leader)
                            notificationsRepository.createNotification(
                                userId = schedule.createdBy,
                                type = "schedule",
                                title = "Servant Can't Attend",
                                message = "${assignment.userName} can't attend ${schedule.eventType} on $formattedDate. Reason: $declineReason",
                                postId = scheduleId,
                                actorId = userId,
                                userName = assignment.userName,
                                userImage = null
                            )
                        }
                    }
                    
                    val statusText = when (status) {
                        "confirmed" -> "confirmed"
                        "declined" -> "declined"
                        else -> "updated"
                    }
                    _successMessage.value = "Status $statusText successfully"
                }
                
                _isLoading.value = false
            } catch (e: Exception) {
                Log.e("ServantSchedulerVM", "Error updating status: ${e.message}")
                _errorMessage.value = "Failed to update status: ${e.message}"
                _isLoading.value = false
            }
        }
    }
    
    fun updateSchedule(
        scheduleId: String,
        date: com.google.firebase.Timestamp,
        time: String,
        eventType: String,
        assignments: List<ServantAssignment>
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            _errorMessage.value = null
            _successMessage.value = null
            
            try {
                val updates = hashMapOf<String, Any>(
                    "date" to date,
                    "time" to time,
                    "eventType" to eventType,
                    "assignments" to assignments
                )
                
                firestore.collection("servant_schedules")
                    .document(scheduleId)
                    .update(updates)
                    .await()
                
                Log.d("ServantSchedulerVM", "Schedule updated successfully: $scheduleId")
                _successMessage.value = "Schedule updated successfully!"
                _isSaving.value = false
                
            } catch (e: Exception) {
                Log.e("ServantSchedulerVM", "Error updating schedule: ${e.message}")
                _errorMessage.value = "Failed to update schedule: ${e.message}"
                _isSaving.value = false
            }
        }
    }
    
    fun updateScheduleStatus(scheduleId: String, status: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                firestore.collection("servant_schedules")
                    .document(scheduleId)
                    .update("status", status)
                    .await()
                
                _successMessage.value = "Schedule marked as $status"
                _isLoading.value = false
            } catch (e: Exception) {
                Log.e("ServantSchedulerVM", "Error updating schedule status: ${e.message}")
                _errorMessage.value = "Failed to update schedule: ${e.message}"
                _isLoading.value = false
            }
        }
    }
    
    fun clearError() {
        _errorMessage.value = null
    }
    
    fun clearSuccess() {
        _successMessage.value = null
    }
}
