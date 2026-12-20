package com.kameri.app.data;

import androidx.room.Room;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

public class AlbumDaoCihazTest {
    private AppDatabase db;
    private AlbumDao dao;
    private Album album;
    private Ani ani;
    private AlbumAni bag;

    @Before public void hazirla() {
        db = Room.inMemoryDatabaseBuilder(
                InstrumentationRegistry.getInstrumentation().getTargetContext(),
                AppDatabase.class).build();
        dao = db.albumDao();
        album = new Album();
        album.ad = "Deneme";
        album.tur = "manuel";
        album.id = dao.olustur(album);
        ani = new Ani();
        ani.id = db.aniDao().ekle(ani);
        bag = new AlbumAni();
        bag.albumId = album.id;
        bag.aniId = ani.id;
        dao.ekle(bag);
    }

    @After public void bitir() { db.close(); }

    @Test public void yinelenenBagOlusmazVeAlbumSilinceAniKalir() {
        assertEquals(-1L, dao.ekle(bag));
        assertEquals(1, dao.uyeSayisi(album.id));
        assertEquals(1, dao.adlandir(album.id, "Kış"));
        assertEquals(1, dao.cikar(album.id, ani.id));
        assertNotNull(db.aniDao().idIleGetir(ani.id));
        dao.ekle(bag);
        assertEquals(1, dao.sil(album));
        assertEquals(0, dao.uyeSayisi(album.id));
        assertNotNull(db.aniDao().idIleGetir(ani.id));
    }

    @Test public void aniSilininceBagiKalkar() {
        db.aniDao().sil(ani);
        assertEquals(0, dao.uyeSayisi(album.id));
    }
}
