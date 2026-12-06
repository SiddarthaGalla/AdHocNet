package com.rescuemesh.data.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import java.util.List;

@Dao
public interface ConnectionHistoryDao {
    @Insert
    void insertEvent(ConnectionHistoryEntity event);

    @Query("SELECT * FROM connection_history ORDER BY timestamp DESC")
    List<ConnectionHistoryEntity> getAllEvents();

    @Query("SELECT * FROM connection_history WHERE peerId = :peerId ORDER BY timestamp DESC")
    List<ConnectionHistoryEntity> getEventsForPeer(String peerId);

    @Query("DELETE FROM connection_history")
    void clearAll();
}
