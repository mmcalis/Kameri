package com.kameri.app.ui;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.kameri.app.data.TemizlikOnerisi;
import com.kameri.app.databinding.ItemTemizlikOneriBinding;
import com.kameri.app.temizlik.GaleriTemizlikAnalizoru;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * O6: Temizlik onerilerini kart listesi halinde gosteren, tekli ve coklu secim destekli RecyclerView adaptoru.
 */
public class TemizlikOneriAdapter extends RecyclerView.Adapter<TemizlikOneriAdapter.OneriViewHolder> {

    public interface OneriIslemDinleyici {
        void onTutTiklandi(TemizlikOnerisi oneri);
        void onSilTiklandi(TemizlikOnerisi oneri);
        void onGorselTiklandi(TemizlikOnerisi oneri);
        void onSecimDegisti(int seciliSayisi);
    }

    private final List<TemizlikOnerisi> oneriler = new ArrayList<>();
    private final Set<Long> seciliIdler = new HashSet<>();
    private final OneriIslemDinleyici dinleyici;

    public TemizlikOneriAdapter(OneriIslemDinleyici dinleyici) {
        this.dinleyici = dinleyici;
    }

    public void listeyiGuncelle(List<TemizlikOnerisi> yeniListe) {
        oneriler.clear();
        Set<Long> mevcutIdler = new HashSet<>();
        if (yeniListe != null) {
            oneriler.addAll(yeniListe);
            for (TemizlikOnerisi oneri : yeniListe) {
                mevcutIdler.add(oneri.id);
            }
        }
        seciliIdler.retainAll(mevcutIdler);
        notifyDataSetChanged();
        if (dinleyici != null) {
            dinleyici.onSecimDegisti(seciliIdler.size());
        }
    }

    public List<TemizlikOnerisi> seciliOnerileriGetir() {
        List<TemizlikOnerisi> secilenler = new ArrayList<>();
        for (TemizlikOnerisi oneri : oneriler) {
            if (seciliIdler.contains(oneri.id)) {
                secilenler.add(oneri);
            }
        }
        return secilenler;
    }

    public void tumunuSecVeyaKaldir() {
        if (oneriler.isEmpty()) {
            return;
        }
        if (seciliIdler.size() == oneriler.size()) {
            seciliIdler.clear();
        } else {
            for (TemizlikOnerisi oneri : oneriler) {
                seciliIdler.add(oneri.id);
            }
        }
        notifyDataSetChanged();
        if (dinleyici != null) {
            dinleyici.onSecimDegisti(seciliIdler.size());
        }
    }

    public void secimiTemizle() {
        seciliIdler.clear();
        notifyDataSetChanged();
        if (dinleyici != null) {
            dinleyici.onSecimDegisti(0);
        }
    }

    public int seciliSayisi() {
        return seciliIdler.size();
    }

    @NonNull
    @Override
    public OneriViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemTemizlikOneriBinding binding = ItemTemizlikOneriBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new OneriViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull OneriViewHolder holder, int position) {
        TemizlikOnerisi oneri = oneriler.get(position);
        ItemTemizlikOneriBinding b = holder.binding;

        String tur = oneri.tur != null ? oneri.tur : "";
        String etiketMetni;
        String detayMetni;
        int etiketRengi;

        if ("ekran_goruntusu".equals(tur)) {
            etiketMetni = "Ekran Görüntüsü";
            detayMetni = "Ekran kaydı / ekran görüntüsü";
            etiketRengi = Color.parseColor("#1976D2");
        } else if ("indirilen".equals(tur)) {
            etiketMetni = "İndirilen Görsel";
            detayMetni = "İndirilenler klasöründen tespit edildi";
            etiketRengi = Color.parseColor("#00796B");
        } else if ("benzer".equals(tur)) {
            etiketMetni = "Benzer Kare";
            int yuzde = (int) Math.min(100, Math.max(1, Math.round(oneri.skor)));
            detayMetni = String.format(Locale.forLanguageTag("tr"), "Benzerlik: %%%d", yuzde);
            etiketRengi = Color.parseColor("#7B1FA2");
        } else {
            etiketMetni = "Bulanık Kare";
            int netlik = GaleriTemizlikAnalizoru.netlikYuzdesiHesapla(oneri.skor);
            detayMetni = String.format(Locale.forLanguageTag("tr"), "Netlik: %%%d (Düşük)", netlik);
            etiketRengi = Color.parseColor("#E65100");
        }

        b.txtTurEtiketi.setText(etiketMetni);
        b.txtDetay.setText(detayMetni);
        b.txtUyari.setText("Bunu silmek isteyebilirsin.");

        float density = holder.itemView.getResources().getDisplayMetrics().density;
        GradientDrawable etiketArkaplan = new GradientDrawable();
        etiketArkaplan.setColor(etiketRengi);
        etiketArkaplan.setCornerRadius(10f * density);
        b.txtTurEtiketi.setBackground(etiketArkaplan);

        if (oneri.medyaUri != null && !oneri.medyaUri.trim().isEmpty()) {
            Glide.with(holder.itemView.getContext())
                    .load(Uri.parse(oneri.medyaUri))
                    .centerCrop()
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_menu_report_image)
                    .into(b.imgOnizleme);
        } else {
            b.imgOnizleme.setImageResource(android.R.drawable.ic_menu_report_image);
        }

        boolean secili = seciliIdler.contains(oneri.id);
        b.chkSec.setOnCheckedChangeListener(null);
        b.chkSec.setChecked(secili);
        b.cardKok.setStrokeColor(secili ? Color.parseColor("#D32F2F") : Color.parseColor("#E0E0E0"));
        b.cardKok.setStrokeWidth(Math.round((secili ? 2f : 1f) * density));

        b.chkSec.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                seciliIdler.add(oneri.id);
            } else {
                seciliIdler.remove(oneri.id);
            }
            b.cardKok.setStrokeColor(isChecked ? Color.parseColor("#D32F2F") : Color.parseColor("#E0E0E0"));
            b.cardKok.setStrokeWidth(Math.round((isChecked ? 2f : 1f) * density));
            if (dinleyici != null) {
                dinleyici.onSecimDegisti(seciliIdler.size());
            }
        });

        b.imgOnizleme.setOnClickListener(v -> {
            if (dinleyici != null) dinleyici.onGorselTiklandi(oneri);
        });

        b.btnGorseliGoster.setOnClickListener(v -> {
            if (dinleyici != null) dinleyici.onGorselTiklandi(oneri);
        });

        b.btnTut.setOnClickListener(v -> {
            if (dinleyici != null) dinleyici.onTutTiklandi(oneri);
        });

        b.btnSil.setOnClickListener(v -> {
            if (dinleyici != null) dinleyici.onSilTiklandi(oneri);
        });
    }

    @Override
    public int getItemCount() {
        return oneriler.size();
    }

    static class OneriViewHolder extends RecyclerView.ViewHolder {
        final ItemTemizlikOneriBinding binding;

        OneriViewHolder(ItemTemizlikOneriBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}