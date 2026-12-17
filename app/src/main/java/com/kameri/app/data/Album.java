package com.kameri.app.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "albumler")
public class Album {
    //Baran Alihan Değer
    @PrimaryKey(autoGenerate = true)
    public long id;

    public String ad;
    public String tur;
    public String kural;
    public Long kapakAniId;
}
