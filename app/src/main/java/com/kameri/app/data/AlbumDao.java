package com.kameri.app.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface AlbumDao {
    @Query("SELECT * FROM albumler WHERE tur = 'manuel' ORDER BY id DESC")
    LiveData<List<Album>> manuelIzle();

    @Query("SELECT * FROM album_anilari")
    LiveData<List<AlbumAni>> baglariIzle();

    @Insert
    long olustur(Album album);

    @Query("UPDATE albumler SET ad = :ad WHERE id = :id AND tur = 'manuel'")
    int adlandir(long id, String ad);

    @Delete
    int sil(Album album);

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    long ekle(AlbumAni bag);

    @Query("DELETE FROM album_anilari WHERE albumId = :albumId AND aniId = :aniId")
    int cikar(long albumId, long aniId);

    @Query("SELECT COUNT(*) FROM album_anilari WHERE albumId = :albumId")
    int uyeSayisi(long albumId);
}
