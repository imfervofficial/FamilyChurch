package com.familychurch.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class SongsViewModel : ViewModel() {
    private val db = FirebaseFirestore.getInstance()
    
    private val _songs = MutableStateFlow<List<Song>>(emptyList())
    val songs: StateFlow<List<Song>> = _songs
    
    private val _categories = MutableStateFlow<List<String>>(listOf("Praise", "Worship", "Hymn", "Contemporary"))
    val categories: StateFlow<List<String>> = _categories
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading
    
    init {
        loadSongs()
        loadCategories()
    }
    
    fun loadSongs() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val snapshot = db.collection("songs")
                    .orderBy("timestamp", Query.Direction.DESCENDING)
                    .get()
                    .await()
                
                _songs.value = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(Song::class.java)?.copy(id = doc.id)
                }
            } catch (e: Exception) {
                android.util.Log.e("SongsViewModel", "Error loading songs: ${e.message}")
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun loadCategories() {
        viewModelScope.launch {
            try {
                val snapshot = db.collection("songCategories")
                    .orderBy("name")
                    .get()
                    .await()
                
                val customCategories = snapshot.documents.mapNotNull { doc ->
                    doc.getString("name")
                }
                
                _categories.value = listOf("Praise", "Worship", "Hymn", "Contemporary") + customCategories
            } catch (e: Exception) {
                android.util.Log.e("SongsViewModel", "Error loading categories: ${e.message}")
            }
        }
    }
    
    fun addSong(song: Song, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                android.util.Log.d("SongsViewModel", "Starting to add song: ${song.title}")
                
                // Create song without id first
                val songData = hashMapOf(
                    "title" to song.title,
                    "artist" to song.artist,
                    "lyrics" to song.lyrics,
                    "key" to song.key,
                    "tempo" to song.tempo,
                    "category" to song.category,
                    "language" to song.language,
                    "dateAdded" to song.dateAdded,
                    "timestamp" to com.google.firebase.Timestamp.now()
                )
                
                val docRef = db.collection("songs")
                    .add(songData)
                    .await()
                
                android.util.Log.d("SongsViewModel", "Song added with ID: ${docRef.id}")
                loadSongs()
                onSuccess()
            } catch (e: Exception) {
                android.util.Log.e("SongsViewModel", "Error adding song: ${e.message}", e)
                onError(e.message ?: "Failed to add song")
            }
        }
    }
    
    fun updateSong(song: Song, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                android.util.Log.d("SongsViewModel", "Updating song: ${song.id}")
                
                val songData = hashMapOf(
                    "title" to song.title,
                    "artist" to song.artist,
                    "lyrics" to song.lyrics,
                    "key" to song.key,
                    "tempo" to song.tempo,
                    "category" to song.category,
                    "language" to song.language,
                    "dateAdded" to song.dateAdded,
                    "timestamp" to song.timestamp
                )
                
                db.collection("songs")
                    .document(song.id)
                    .set(songData)
                    .await()
                
                android.util.Log.d("SongsViewModel", "Song updated successfully")
                loadSongs()
                onSuccess()
            } catch (e: Exception) {
                android.util.Log.e("SongsViewModel", "Error updating song: ${e.message}", e)
                onError(e.message ?: "Failed to update song")
            }
        }
    }
    
    fun deleteSong(songId: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                android.util.Log.d("SongsViewModel", "Deleting song: $songId")
                
                db.collection("songs")
                    .document(songId)
                    .delete()
                    .await()
                
                android.util.Log.d("SongsViewModel", "Song deleted successfully")
                loadSongs()
                onSuccess()
            } catch (e: Exception) {
                android.util.Log.e("SongsViewModel", "Error deleting song: ${e.message}", e)
                onError(e.message ?: "Failed to delete song")
            }
        }
    }
    
    fun addCategory(categoryName: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                db.collection("songCategories")
                    .add(mapOf("name" to categoryName))
                    .await()
                
                loadCategories()
                onSuccess()
            } catch (e: Exception) {
                android.util.Log.e("SongsViewModel", "Error adding category: ${e.message}")
                onError(e.message ?: "Failed to add category")
            }
        }
    }
}
