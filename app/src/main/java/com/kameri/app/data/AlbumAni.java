package com.kameri.app.data;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;

@Entity(tableName = "album_anilari",
        primaryKeys = {"albumId", "aniId"},
        foreignKeys = {
                @ForeignKey(entity = Ani.class,
                        parentColumns = "id",
                        childColumns = "aniId",
                        onDelete = ForeignKey.CASCADE),
                @ForeignKey(entity = Album.class,
                        parentColumns = "id",
                        childColumns = "albumId",
                        onDelete = ForeignKey.CASCADE)
        },
        indices = {@Index("aniId")})
public class AlbumAni {
    //Baran Alihan Değer
    public long albumId; // hangi albüm (albumler.id)
    public long aniId;   // hangi anı (anilar.id)
}