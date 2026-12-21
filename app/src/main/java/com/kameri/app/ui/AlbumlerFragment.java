package com.kameri.app.ui;

import android.content.Context;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.kameri.app.R;
import com.kameri.app.data.Album;
import com.kameri.app.data.AlbumAni;
import com.kameri.app.data.AlbumDao;
import com.kameri.app.data.Ani;
import com.kameri.app.data.AppDatabase;
import com.kameri.app.databinding.FragmentAlbumlerBinding;
import com.kameri.app.util.AppExecutors;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class AlbumlerFragment extends Fragment {
    private FragmentAlbumlerBinding b;
    private AppDatabase db;
    private AlbumDao dao;
    private GaleriAdapter kartlar;
    private AlertDialog pencere;
    private List<Album> albumler = Collections.emptyList();
    private List<AlbumAni> baglar = Collections.emptyList();
    private List<Ani> anilar = Collections.emptyList();
    private int tur;
    private long seciliId;
    private String grup;
    private boolean baglarHazir;

    public AlbumlerFragment() { super(R.layout.fragment_albumler); }

    @Override public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);
        if (state != null) {
            tur = state.getInt("tur");
            seciliId = state.getLong("album");
            grup = state.getString("grup");
        }
        b = FragmentAlbumlerBinding.bind(view);
        db = AppDatabase.getInstance(requireContext());
        dao = db.albumDao();
        kartlar = new GaleriAdapter();
        b.kartlar.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        b.kartlar.setAdapter(kartlar);
        b.yeni.setOnClickListener(v -> adSor(null));
        b.tur.setOnClickListener(v -> pencere = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.album_tur_sec)
                .setItems(R.array.album_turleri, (d, index) -> {
                    tur = index;
                    grup = null;
                    goster();
                }).show());
        baglarHazir = false;
        goster();
        dao.manuelIzle().observe(getViewLifecycleOwner(), liste -> {
            albumler = liste;
            goster();
        });
        dao.baglariIzle().observe(getViewLifecycleOwner(), liste -> {
            baglar = liste;
            baglarHazir = true;
            goster();
        });
        db.aniDao().galeriyiIzle().observe(getViewLifecycleOwner(), liste -> {
            anilar = liste;
            goster();
        });
    }

    @Override public void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("tur", tur);
        out.putLong("album", seciliId);
        out.putString("grup", grup);
    }

    @Override public void onDestroyView() {
        if (pencere != null) pencere.dismiss();
        pencere = null;
        b.kartlar.setAdapter(null);
        b = null;
        kartlar = null;
        super.onDestroyView();
    }

    private Set<Long> uyeler(long id) {
        Set<Long> sonuc = new HashSet<>();
        for (AlbumAni bag : baglar) if (bag.albumId == id) sonuc.add(bag.aniId);
        return sonuc;
    }

    private void goster() {
        if (b == null) return;
        boolean manuel = tur == AlbumGruplari.MANUEL;
        String baslik = null;
        List<Ani> sonuc = new ArrayList<>();
        b.tur.setText(getString(R.string.album_tur_dugme,
                getResources().getStringArray(R.array.album_turleri)[tur]));
        b.yeni.setVisibility(manuel ? View.VISIBLE : View.GONE);
        b.islemler.setVisibility(manuel && !albumler.isEmpty() ? View.VISIBLE : View.GONE);
        int mesaj = R.string.album_yardim;
        if (manuel && !albumler.isEmpty()) {
            List<Album> liste = new ArrayList<>(albumler);
            String[] adlar = new String[liste.size()];
            int secim = 0;
            for (int i = 0; i < liste.size(); i++) {
                adlar[i] = liste.get(i).ad;
                if (liste.get(i).id == seciliId) secim = i;
            }
            Album album = liste.get(secim);
            seciliId = album.id;
            baslik = album.ad;
            Set<Long> uyeler = uyeler(album.id);
            for (Ani ani : anilar) if (uyeler.contains(ani.id)) sonuc.add(ani);
            b.sec.setOnClickListener(v -> pencere = new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.album_sec).setItems(adlar, (d, i) -> {
                        seciliId = liste.get(i).id;
                        goster();
                    }).show());
            b.ad.setOnClickListener(v -> adSor(album));
            b.uyeler.setEnabled(baglarHazir && !anilar.isEmpty());
            b.uyeler.setOnClickListener(v -> uyeleriSec(album));
            b.sil.setOnClickListener(v -> silSor(album));
            if (sonuc.isEmpty()) mesaj = anilar.isEmpty()
                    ? R.string.album_ani_yok : R.string.album_uye_yok;
        } else if (manuel) {
            mesaj = R.string.album_ilk;
        } else {
            Map<String, List<Ani>> gruplar = AlbumGruplari.grupla(anilar, tur);
            if (!gruplar.isEmpty()) {
                String[] adlar = gruplar.keySet().toArray(new String[0]);
                if (grup == null || !gruplar.containsKey(grup)) grup = adlar[0];
                baslik = grup;
                sonuc.addAll(gruplar.get(grup));
                if (tur == AlbumGruplari.TEMEL_RENK) {
                    mesaj = R.string.album_temel_renk_yardim;
                    b.sec.setOnClickListener(v -> pencere = RenkGosterimi.sec(
                            requireContext(), gruplar, grup, null, ad -> {
                                grup = ad;
                                goster();
                            }));
                } else {
                    b.sec.setOnClickListener(v -> pencere = new MaterialAlertDialogBuilder(requireContext())
                            .setTitle(R.string.album_sec).setItems(adlar, (d, i) -> {
                                grup = adlar[i];
                                goster();
                            }).show());
                }
            } else {
                mesaj = tur == AlbumGruplari.SEHIR
                        ? R.string.album_sehir_bos : R.string.album_otomatik_bos;
            }
        }
        b.sec.setVisibility(baslik == null ? View.GONE : View.VISIBLE);
        if (baslik != null) b.sec.setText(getString(R.string.album_sec_dugme, baslik, sonuc.size()));
        RenkGosterimi.dugme(b.sec, tur == AlbumGruplari.TEMEL_RENK ? baslik : null);
        b.bilgi.setText(mesaj);
        kartlar.submitList(sonuc);
    }

    private void adSor(@Nullable Album eski) {
        EditText alan = new EditText(requireContext());
        alan.setHint(R.string.album_ad);
        alan.setSingleLine(true);
        alan.setFilters(new InputFilter[]{new InputFilter.LengthFilter(64)});
        if (eski != null) alan.setText(eski.ad);
        AlertDialog soru = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(eski == null ? R.string.album_yeni : R.string.album_duzenle)
                .setView(alan).setNegativeButton(R.string.album_iptal, null)
                .setPositiveButton(R.string.album_kaydet, null).show();
        pencere = soru;
        soru.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String ad = alan.getText().toString().trim();
            boolean uygun = !ad.isEmpty();
            for (Album a : albumler) {
                if ((eski == null || eski.id != a.id) && ad.equalsIgnoreCase(a.ad)) uygun = false;
            }
            if (!uygun) {
                alan.setError(getString(R.string.album_ad_hata));
                return;
            }
            soru.dismiss();
            if (eski != null) {
                yaz(() -> dao.adlandir(eski.id, ad));
            } else {
                yaz(() -> {
                    Album yeni = new Album();
                    yeni.ad = ad;
                    yeni.tur = "manuel";
                    long id = dao.olustur(yeni);
                    AppExecutors.runOnMain(() -> {
                        seciliId = id;
                        goster();
                    });
                });
            }
        });
    }

    private void uyeleriSec(Album album) {
        List<Ani> liste = new ArrayList<>(anilar);
        Set<Long> once = uyeler(album.id);
        String[] satirlar = new String[liste.size()];
        boolean[] secim = new boolean[liste.size()];
        DateFormat tarih = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT);
        for (int i = 0; i < liste.size(); i++) {
            Ani a = liste.get(i);
            String not = a.notMetni == null ? "" : a.notMetni;
            String duygu = a.duyguEtiketi == null ? "" : a.duyguEtiketi;
            satirlar[i] = "#" + a.id + " · " + tarih.format(new Date(a.olusturmaTarihi))
                    + " " + duygu + " " + not;
            secim[i] = once.contains(a.id);
        }
        pencere = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.album_uyeler)
                .setMultiChoiceItems(satirlar, secim, (d, i, deger) -> secim[i] = deger)
                .setNegativeButton(R.string.album_iptal, null)
                .setPositiveButton(R.string.album_kaydet, (d, w) -> yaz(() ->
                        db.runInTransaction(() -> {
                            for (int i = 0; i < liste.size(); i++) {
                                long id = liste.get(i).id;
                                if (secim[i] == once.contains(id)) continue;
                                if (secim[i]) {
                                    AlbumAni bag = new AlbumAni();
                                    bag.albumId = album.id;
                                    bag.aniId = id;
                                    dao.ekle(bag);
                                } else {
                                    dao.cikar(album.id, id);
                                }
                            }
                        }))).show();
    }

    private void silSor(Album album) {
        pencere = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.album_sil)
                .setMessage(getString(R.string.album_sil_uyari, album.ad))
                .setNegativeButton(R.string.album_iptal, null)
                .setPositiveButton(R.string.album_sil, (d, w) -> yaz(() -> dao.sil(album)))
                .show();
    }

    private void yaz(Runnable is) {
        Context uygulama = requireContext().getApplicationContext();
        AppExecutors.runInBackground(() -> {
            try {
                is.run();
            } catch (RuntimeException hata) {
                AppExecutors.runOnMain(() ->
                        Toast.makeText(uygulama, R.string.album_hata, Toast.LENGTH_LONG).show());
            }
        });
    }
}
