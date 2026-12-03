package com.kameri.app.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface TemizlikOnerisiDao {

    // Yeni bir analiz sonucunu (bulanik / ekran_goruntusu) tabloya ekler
    @Insert
    long ekle(TemizlikOnerisi oneri);

    // Sadece kullanicinin henuz karar vermedigi ("oneri" durumundaki) kayitlari getirir
    @Query("SELECT * FROM temizlik_onerileri WHERE durum = 'oneri' ORDER BY taramaTarihi DESC")
    List<TemizlikOnerisi> bekleyenOnerileriGetir();

    // Kullanici "Tut" veya "Sil" dediginde kaydin durumunu gunceller ("tut" veya "silindi")
    @Query("UPDATE temizlik_onerileri SET durum = :yeniDurum WHERE id = :id")
    void durumGuncelle(long id, String yeniDurum);

    // Ayni fotograf daha once tarandiysa tekrar eklememek icin kontrol eder
    @Query("SELECT COUNT(*) FROM temizlik_onerileri WHERE medyaUri = :uri")
    int uriVarMi(String uri);
}