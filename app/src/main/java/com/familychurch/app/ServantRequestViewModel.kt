package com.familychurch.app

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.familychurch.app.data.ServantRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class ServantRequestViewModel : ViewModel() {
    private val firestore = FirebaseFirestore.getInstance()
    
    private val _requests = MutableStateFlow<List<ServantRequest>>(emptyList())
    val requests: StateFlow<List<ServantRequest>> = _requests.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()
    
    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()
    
    init {
        loadRequests()
    }
    
    fun loadRequests() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                firestore.collection("servant_requests")
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .addSnapshotListener { snapshot, error ->
                        if (error != null) {
                            Log.e("ServantRequestVM", "Error loading requests: ${error.message}")
                            _errorMessage.value = "Error loading requests: ${error.message}"
                            _isLoading.value = false
                            return@addSnapshotListener
                        }
                        
                        val requestsList = snapshot?.documents?.mapNotNull { doc ->
                            try {
                                doc.toObject(ServantRequest::class.java)?.copy(id = doc.id)
                            } catch (e: Exception) {
                                Log.e("ServantRequestVM", "Error parsing request: ${e.message}")
                                null
                            }
                        } ?: emptyList()
                        
                        _requests.value = requestsList
                        _isLoading.value = false
                    }
            } catch (e: Exception) {
                Log.e("ServantRequestVM", "Error setting up listener: ${e.message}")
                _errorMessage.value = "Error loading requests: ${e.message}"
                _isLoading.value = false
            }
        }
    }
    
    fun createRequest(userId: String, userName: String, userEmail: String, message: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            _successMessage.value = null
            
            try {
                val request = ServantRequest(
                    userId = userId,
                    userName = userName,
                    userEmail = userEmail,
                    message = message,
                    status = "pending",
                    createdAt = com.google.firebase.Timestamp.now()
                )
                
                firestore.collection("servant_requests")
                    .add(request)
                    .await()
                
                _successMessage.value = "Request sent successfully!"
                _isLoading.value = false
            } catch (e: Exception) {
                Log.e("ServantRequestVM", "Error creating request: ${e.message}")
                _errorMessage.value = "Failed to send request: ${e.message}"
                _isLoading.value = false
            }
        }
    }
    
    fun approveRequest(requestId: String, userId: String, reviewedBy: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                // Update request status
                firestore.collection("servant_requests")
                    .document(requestId)
                    .update(
                        mapOf(
                            "status" to "approved",
                            "reviewedBy" to reviewedBy,
                            "reviewedAt" to com.google.firebase.Timestamp.now()
                        )
                    )
                    .await()
                
                // Update user's subRole to "Servant"
                firestore.collection("users")
                    .document(userId)
                    .update("subRole", "Servant")
                    .await()
                
                _successMessage.value = "Request approved successfully!"
                _isLoading.value = false
            } catch (e: Exception) {
                Log.e("ServantRequestVM", "Error approving request: ${e.message}")
                _errorMessage.value = "Failed to approve request: ${e.message}"
                _isLoading.value = false
            }
        }
    }
    
    fun rejectRequest(requestId: String, reviewedBy: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            
            try {
                firestore.collection("servant_requests")
                    .document(requestId)
                    .update(
                        mapOf(
                            "status" to "rejected",
                            "reviewedBy" to reviewedBy,
                            "reviewedAt" to com.google.firebase.Timestamp.now()
                        )
                    )
                    .await()
                
                _successMessage.value = "Request rejected"
                _isLoading.value = false
            } catch (e: Exception) {
                Log.e("ServantRequestVM", "Error rejecting request: ${e.message}")
                _errorMessage.value = "Failed to reject request: ${e.message}"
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
