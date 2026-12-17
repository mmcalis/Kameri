package com.kameri.app.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;
@Dao
public interface AniDao {
    //Baran Alihan Değer
    @Insert
    long ekle(Ani ani);
    @Update
    void guncelle(Ani ani);
    @Delete
    void sil(Ani ani);
    @Query("SELECT * FROM anilar ORDER BY olusturmaTarihi DESC")
    List<Ani> tumunuGetir();

    @Query("SELECT * FROM anilar ORDER BY olusturmaTarihi DESC, id DESC")
    LiveData<List<Ani>> galeriyiIzle();

    @Query("SELECT * FROM anilar WHERE id = :id")
    Ani idIleGetir(long id);

    // T27: Sadece konumu olan anılar (haritadaki pinler için)
    @Query("SELECT * FROM anilar WHERE enlem IS NOT NULL AND boylam IS NOT NULL")
    LiveData<List<Ani>> konumlulariIzle();
}
