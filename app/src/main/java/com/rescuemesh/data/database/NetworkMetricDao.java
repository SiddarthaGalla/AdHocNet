package com.rescuemesh.data.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import java.util.List;

@Dao
public interface NetworkMetricDao {
    @Insert
    void insertMetric(NetworkMetricEntity metric);

    @Query("SELECT * FROM network_metrics ORDER BY timestamp DESC LIMIT 50")
    List<NetworkMetricEntity> getRecentMetrics();

    @Query("DELETE FROM network_metrics")
    void clearAll();
}
