package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RakshaDao {
    @Query("SELECT * FROM conversation_messages ORDER BY timestampMillis DESC LIMIT 200")
    fun observeMessages(): Flow<List<ConversationMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ConversationMessageEntity): Long

    @Query("DELETE FROM conversation_messages WHERE id = :id")
    suspend fun deleteMessage(id: Long)

    @Query("DELETE FROM conversation_messages")
    suspend fun clearAllMessages()

    @Query("SELECT * FROM quick_notes ORDER BY isPinned DESC, createdAtMillis DESC")
    fun observeNotes(): Flow<List<QuickNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: QuickNoteEntity): Long

    @Query("UPDATE quick_notes SET isPinned = :pinned WHERE id = :id")
    suspend fun setNotePinned(id: Long, pinned: Boolean)

    @Query("DELETE FROM quick_notes WHERE id = :id")
    suspend fun deleteNote(id: Long)
}
