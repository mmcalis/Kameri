package com.kameri.app.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "temizlik_onerileri")
public class TemizlikOnerisi {
    //Baran Alihan Değer
    @PrimaryKey(autoGenerate = true)
    public long id;

    public String medyaUri;
    public String tur;
    public double skor;
    public String durum;
    public long taramaTarihi;
}
