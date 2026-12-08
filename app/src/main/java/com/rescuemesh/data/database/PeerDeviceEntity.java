package com.rescuemesh.data.database;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.annotation.NonNull;

@Entity(tableName = "peer_devices")
public class PeerDeviceEntity {
    @PrimaryKey
    @NonNull
    public String deviceId;
    public String endpointId;
    public String displayName;
    public String nickname;
    public int batteryPercent;
    public String connectionState;
    public String transportType;
    public int hopDistance;
    public long lastSeenTimestamp;
    public Double latitude;
    public Double longitude;
    public Double altitude;

    public PeerDeviceEntity(
            @NonNull String deviceId,
            String endpointId,
            String displayName,
            String nickname,
            int batteryPercent,
            String connectionState,
            String transportType,
            int hopDistance,
            long lastSeenTimestamp,
            Double latitude,
            Double longitude,
            Double altitude
    ) {
        this.deviceId = deviceId;
        this.endpointId = endpointId;
        this.displayName = displayName;
        this.nickname = nickname;
        this.batteryPercent = batteryPercent;
        this.connectionState = connectionState;
        this.transportType = transportType;
        this.hopDistance = hopDistance;
        this.lastSeenTimestamp = lastSeenTimestamp;
        this.latitude = latitude;
        this.longitude = longitude;
        this.altitude = altitude;
    }
}
