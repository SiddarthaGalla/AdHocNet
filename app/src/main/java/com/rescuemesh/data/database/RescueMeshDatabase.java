package com.rescuemesh.data.database;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(
    entities = {
        MessageEntity.class,
        PeerDeviceEntity.class,
        ForwardingHistoryEntity.class,
        ConnectionHistoryEntity.class,
        NetworkMetricEntity.class
    },
    version = 1,
    exportSchema = false
)
public abstract class RescueMeshDatabase extends RoomDatabase {
    public abstract MessageDao messageDao();
    public abstract PeerDeviceDao peerDeviceDao();
    public abstract ForwardingHistoryDao forwardingHistoryDao();
    public abstract ConnectionHistoryDao connectionHistoryDao();
    public abstract NetworkMetricDao networkMetricDao();

    private static volatile RescueMeshDatabase INSTANCE;

    public static RescueMeshDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (RescueMeshDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                        context.getApplicationContext(),
                        RescueMeshDatabase.class,
                        "rescuemesh.db"
                    )
                    .fallbackToDestructiveMigration()
                    .build();
                }
            }
        }
        return INSTANCE;
    }
}
