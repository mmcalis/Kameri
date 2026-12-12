package com.kameri.app.data;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
@Database(entities = {Ani.class, Album.class, AlbumAni.class, TemizlikOnerisi.class}, version = 1, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    public abstract AniDao aniDao();
    public abstract AlbumDao albumDao();
    public abstract TemizlikOnerisiDao temizlikOnerisiDao();
    private static volatile AppDatabase INSTANCE;

    public static AppDatabase getInstance(Context context){
        if(INSTANCE == null){
            synchronized (AppDatabase.class){
                if(INSTANCE == null){
                    INSTANCE = Room.databaseBuilder( context.getApplicationContext() , AppDatabase.class , "kameri.db" ).build();
                }
            }

        }
        return INSTANCE;
    }

}
