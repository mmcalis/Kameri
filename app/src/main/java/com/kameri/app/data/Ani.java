package com.kameri.app.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
@Entity(tableName = "anilar")
public class Ani {
    // Baran Alihan Değer
    @PrimaryKey(autoGenerate = true)
    public long id;

    public String fotoYolu;
    public String baskinRenkHex;
    public String renkKategorisi;
    public String notMetni;
    public String duyguEtiketi;
    public Double enlem;
    public Double boylam;
    public String konumAdi;
    public String cekildigiHava;
    public String aiFotoYolu;
    public long olusturmaTarihi;
 }
