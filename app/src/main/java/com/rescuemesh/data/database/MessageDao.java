package com.rescuemesh.data.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;
import java.util.List;

@Dao
public interface MessageDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertMessage(MessageEntity message);

    @Update
    void updateMessage(MessageEntity message);

    @Query("SELECT * FROM messages WHERE messageId = :messageId LIMIT 1")
    MessageEntity getMessageById(String messageId);

    @Query("SELECT * FROM messages ORDER BY timestamp DESC")
    List<MessageEntity> getAllMessages();

    @Query("SELECT * FROM messages WHERE messageType = 'EMERGENCY_SOS' ORDER BY timestamp DESC")
    List<MessageEntity> getEmergencyMessages();

    @Query("SELECT * FROM messages WHERE (senderId = :peerId AND destinationId = :myId) OR (senderId = :myId AND destinationId = :peerId) ORDER BY timestamp ASC")
    List<MessageEntity> getChatConversation(String myId, String peerId);

    @Query("SELECT * FROM messages WHERE deliveryStatus = 'PENDING_STORE_FORWARD' ORDER BY timestamp ASC")
    List<MessageEntity> getPendingMessages();

    @Query("UPDATE messages SET deliveryStatus = :newStatus WHERE messageId = :messageId")
    void updateDeliveryStatus(String messageId, String newStatus);

    @Query("SELECT COUNT(*) FROM messages")
    int getTotalMessageCount();

    @Query("SELECT COUNT(*) FROM messages WHERE deliveryStatus = 'DELIVERED'")
    int getDeliveredCount();

    @Query("SELECT COUNT(*) FROM messages WHERE deliveryStatus = 'FAILED'")
    int getFailedCount();

    @Query("SELECT COUNT(*) FROM messages WHERE isIncoming = 0")
    int getSentByMeCount();

    @Query("DELETE FROM messages")
    void clearAllMessages();
}
