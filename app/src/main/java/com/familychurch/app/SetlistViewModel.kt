package com.familychurch.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class Setlist(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val songIds: List<String> = emptyList(),
    val dateCreated: String = "",
    val timestamp: com.google.firebase.Timestamp = com.google.firebase.Timestamp.now()
)

class SetlistViewModel : ViewModel() {
    private val db = FirebaseFirestore.getInstance()
    
    private val _setlists = MutableStateFlow<List<Setlist>>(emptyList())
    val setlists: StateFlow<List<Setlist>> = _setlists
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading
    
    fun loadSetlists() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val snapshot = db.collection("setlists")
                    .orderBy("timestamp", Query.Direction.DESCENDING)
                    .get()
                    .await()
                
                _setlists.value = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Setlist::class.java)?.copy(id = doc.id)
                }
            } catch (e: Exception) {
                android.util.Log.e("SetlistViewModel", "Error loading setlists: ${e.message}")
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun addSetlist(setlist: Setlist, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val setlistData = hashMapOf(
                    "name" to setlist.name,
                    "description" to setlist.description,
                    "songIds" to setlist.songIds,
                    "dateCreated" to setlist.dateCreated,
                    "timestamp" to com.google.firebase.Timestamp.now()
                )
                
                db.collection("setlists")
                    .add(setlistData)
                    .await()
                
                loadSetlists()
                onSuccess()
            } catch (e: Exception) {
                android.util.Log.e("SetlistViewModel", "Error adding setlist: ${e.message}")
                onError(e.message ?: "Failed to add setlist")
            }
        }
    }
    
    fun updateSetlist(setlist: Setlist, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val setlistData = hashMapOf(
                    "name" to setlist.name,
                    "description" to setlist.description,
                    "songIds" to setlist.songIds,
                    "dateCreated" to setlist.dateCreated,
                    "timestamp" to setlist.timestamp
                )
                
                db.collection("setlists")
                    .document(setlist.id)
                    .set(setlistData)
                    .await()
                
                loadSetlists()
                onSuccess()
            } catch (e: Exception) {
                android.util.Log.e("SetlistViewModel", "Error updating setlist: ${e.message}")
                onError(e.message ?: "Failed to update setlist")
            }
        }
    }
    
    fun deleteSetlist(setlistId: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                db.collection("setlists")
                    .document(setlistId)
                    .delete()
                    .await()
                
                loadSetlists()
                onSuccess()
            } catch (e: Exception) {
                android.util.Log.e("SetlistViewModel", "Error deleting setlist: ${e.message}")
                onError(e.message ?: "Failed to delete setlist")
            }
        }
    }
}
