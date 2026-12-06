package com.rescuemesh.data.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "network_metrics")
public class NetworkMetricEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public long timestamp;
    public int totalDiscovered;
    public int activeConnected;
    public int totalSent;
    public int totalDelivered;
    public int totalFailed;
    public int totalForwarded;
    public int totalPending;
    public float deliveryRate;
    public float averageHops;
    public int maxHops;
    public int batteryPercent;

    public NetworkMetricEntity(
            long timestamp,
            int totalDiscovered,
            int activeConnected,
            int totalSent,
            int totalDelivered,
            int totalFailed,
            int totalForwarded,
            int totalPending,
            float deliveryRate,
            float averageHops,
            int maxHops,
            int batteryPercent
    ) {
        this.timestamp = timestamp;
        this.totalDiscovered = totalDiscovered;
        this.activeConnected = activeConnected;
        this.totalSent = totalSent;
        this.totalDelivered = totalDelivered;
        this.totalFailed = totalFailed;
        this.totalForwarded = totalForwarded;
        this.totalPending = totalPending;
        this.deliveryRate = deliveryRate;
        this.averageHops = averageHops;
        this.maxHops = maxHops;
        this.batteryPercent = batteryPercent;
    }
}
