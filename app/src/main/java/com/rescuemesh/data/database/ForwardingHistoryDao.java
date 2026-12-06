package com.rescuemesh.data.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import java.util.List;

@Dao
public interface ForwardingHistoryDao {
    @Insert
    void insertRecord(ForwardingHistoryEntity record);

    @Query("SELECT * FROM forwarding_history ORDER BY timestamp DESC")
    List<ForwardingHistoryEntity> getAllRecords();

    @Query("SELECT * FROM forwarding_history WHERE messageId = :messageId ORDER BY timestamp ASC")
    List<ForwardingHistoryEntity> getRecordsForMessage(String messageId);

    @Query("SELECT COUNT(*) FROM forwarding_history")
    int getTotalForwardingCount();

    @Query("DELETE FROM forwarding_history")
    void clearAll();
}
