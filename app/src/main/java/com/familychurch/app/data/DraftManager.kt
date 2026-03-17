package com.familychurch.app.data

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import java.util.UUID

class DraftManager(private val context: Context) {
    private val prefs = context.getSharedPreferences("drafts_prefs", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }
    
    fun saveDraft(draft: DraftPost): String {
        val draftId = if (draft.id.isEmpty()) UUID.randomUUID().toString() else draft.id
        val updatedDraft = draft.copy(
            id = draftId,
            updatedAt = System.currentTimeMillis()
        )
        
        val draftJson = json.encodeToString(updatedDraft)
        prefs.edit().putString("draft_$draftId", draftJson).apply()
        
        // Update drafts list
        val draftsList = getDraftsList().toMutableSet()
        draftsList.add(draftId)
        prefs.edit().putStringSet("drafts_list", draftsList).apply()
        
        android.util.Log.d("DraftManager", "Draft saved: $draftId")
        return draftId
    }
    
    fun getDraft(draftId: String): DraftPost? {
        val draftJson = prefs.getString("draft_$draftId", null) ?: return null
        return try {
            json.decodeFromString<DraftPost>(draftJson)
        } catch (e: Exception) {
            android.util.Log.e("DraftManager", "Error loading draft: ${e.message}")
            null
        }
    }
    
    fun getAllDrafts(): List<DraftPost> {
        val draftsList = getDraftsList()
        return draftsList.mapNotNull { draftId ->
            getDraft(draftId)
        }.sortedByDescending { it.updatedAt }
    }
    
    fun deleteDraft(draftId: String) {
        prefs.edit().remove("draft_$draftId").apply()
        
        // Update drafts list
        val draftsList = getDraftsList().toMutableSet()
        draftsList.remove(draftId)
        prefs.edit().putStringSet("drafts_list", draftsList).apply()
        
        android.util.Log.d("DraftManager", "Draft deleted: $draftId")
    }
    
    fun clearAllDrafts() {
        val draftsList = getDraftsList()
        draftsList.forEach { draftId ->
            prefs.edit().remove("draft_$draftId").apply()
        }
        prefs.edit().remove("drafts_list").apply()
        android.util.Log.d("DraftManager", "All drafts cleared")
    }
    
    private fun getDraftsList(): Set<String> {
        return prefs.getStringSet("drafts_list", emptySet()) ?: emptySet()
    }
    
    fun getDraftsCount(): Int {
        return getDraftsList().size
    }
}