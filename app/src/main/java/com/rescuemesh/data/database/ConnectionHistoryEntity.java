package com.rescuemesh.data.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "connection_history")
public class ConnectionHistoryEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public String peerId;
    public String peerName;
    public String transportType;
    public String eventType; // DISCOVERED, CONNECTED, DISCONNECTED
    public long timestamp;

    public ConnectionHistoryEntity(
            String peerId,
            String peerName,
            String transportType,
            String eventType,
            long timestamp
    ) {
        this.peerId = peerId;
        this.peerName = peerName;
        this.transportType = transportType;
        this.eventType = eventType;
        this.timestamp = timestamp;
    }
}
