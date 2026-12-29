package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "conversation_messages")
data class ConversationMessageEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val role: String, // "user" or "raksha"
    val text: String,
    val spokenText: String = "",
    val actionType: String = "none",
    val actionSummary: String = "",
    val actionSuccess: Boolean = true,
    val mood: String = "friendly",
    val timestampMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "quick_notes")
data class QuickNoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val body: String,
    val isPinned: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
)
