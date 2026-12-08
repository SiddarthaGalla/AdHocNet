package com.rescuemesh.data.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;
import java.util.List;

@Dao
public interface PeerDeviceDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertOrUpdatePeer(PeerDeviceEntity peer);

    @Query("SELECT * FROM peer_devices ORDER BY lastSeenTimestamp DESC")
    List<PeerDeviceEntity> getAllPeers();

    @Query("SELECT * FROM peer_devices WHERE connectionState = 'CONNECTED'")
    List<PeerDeviceEntity> getConnectedPeers();

    @Query("SELECT * FROM peer_devices WHERE deviceId = :deviceId LIMIT 1")
    PeerDeviceEntity getPeerById(String deviceId);

    @Query("UPDATE peer_devices SET connectionState = :state WHERE deviceId = :deviceId")
    void updateConnectionState(String deviceId, String state);

    @Query("UPDATE peer_devices SET batteryPercent = :battery WHERE deviceId = :deviceId")
    void updateBattery(String deviceId, int battery);

    @Query("UPDATE peer_devices SET latitude = :latitude, longitude = :longitude, altitude = :altitude, lastSeenTimestamp = :timestamp WHERE deviceId = :deviceId")
    void updateLocation(String deviceId, Double latitude, Double longitude, Double altitude, long timestamp);

    @Query("SELECT COUNT(*) FROM peer_devices")
    int getTotalDiscoveredCount();

    @Query("SELECT COUNT(*) FROM peer_devices WHERE connectionState = 'CONNECTED'")
    int getConnectedCount();

    @Query("DELETE FROM peer_devices")
    void clearAllPeers();
}
