package com.rescuemesh.data.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "forwarding_history")
public class ForwardingHistoryEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public String messageId;
    public String senderId;
    public String destinationId;
    public String forwardedFrom;
    public String forwardedTo;
    public int hopCount;
    public long timestamp;
    public String status;

    public ForwardingHistoryEntity(
            String messageId,
            String senderId,
            String destinationId,
            String forwardedFrom,
            String forwardedTo,
            int hopCount,
            long timestamp,
            String status
    ) {
        this.messageId = messageId;
        this.senderId = senderId;
        this.destinationId = destinationId;
        this.forwardedFrom = forwardedFrom;
        this.forwardedTo = forwardedTo;
        this.hopCount = hopCount;
        this.timestamp = timestamp;
        this.status = status;
    }
}
