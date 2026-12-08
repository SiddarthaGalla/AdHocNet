package com.rescuemesh.data.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.annotation.NonNull;

@Entity(tableName = "messages")
public class MessageEntity {
    @PrimaryKey
    @NonNull
    public String messageId;
    public String senderId;
    public String senderName;
    public String destinationId;
    public String messageType;
    public String emergencyCategory;
    public String content;
    public long timestamp;
    public int ttl;
    public int hopCount;
    public String lastForwardedBy;
    public String routeHistoryJson;
    public String deliveryStatus;
    public boolean isIncoming;
    public Double latitude;
    public Double longitude;
    public Double altitude;

    public MessageEntity(
            @NonNull String messageId,
            String senderId,
            String senderName,
            String destinationId,
            String messageType,
            String emergencyCategory,
            String content,
            long timestamp,
            int ttl,
            int hopCount,
            String lastForwardedBy,
            String routeHistoryJson,
            String deliveryStatus,
            boolean isIncoming,
            Double latitude,
            Double longitude,
            Double altitude
    ) {
        this.messageId = messageId;
        this.senderId = senderId;
        this.senderName = senderName;
        this.destinationId = destinationId;
        this.messageType = messageType;
        this.emergencyCategory = emergencyCategory;
        this.content = content;
        this.timestamp = timestamp;
        this.ttl = ttl;
        this.hopCount = hopCount;
        this.lastForwardedBy = lastForwardedBy;
        this.routeHistoryJson = routeHistoryJson;
        this.deliveryStatus = deliveryStatus;
        this.isIncoming = isIncoming;
        this.latitude = latitude;
        this.longitude = longitude;
        this.altitude = altitude;
    }
}
