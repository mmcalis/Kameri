package com.kameri.app.ui;

import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.text.TextUtils;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.core.graphics.ColorUtils;
import androidx.palette.graphics.Palette;
import androidx.recyclerview.widget.RecyclerView;

import com.kameri.app.R;
import com.kameri.app.databinding.ItemAkisPaylasimBinding;

import java.util.ArrayList;
import java.util.List;

public class AkisAdapter extends RecyclerView.Adapter<AkisAdapter.PaylasimViewHolder> {

    private static final int RENK_ANA_YAZI = Color.parseColor("#0F172A");
    private static final int RENK_IKINCIL_YAZI = Color.parseColor("#475569");
    private static final int RENK_IKON_KOYU = Color.parseColor("#1E293B");
    private static final int RENK_CERCEVE = Color.parseColor("#CBD5E1");
    private static final int RENK_KALP_KIRMIZI = Color.parseColor("#E11D48");
    private static final int RENK_FAVORI_VURGU = Color.parseColor("#0F766E");

    public static class Paylasim {
        public String id;
        public String yazarUid;
        public String yazarAd;
        public String fotoBase64;
        public String notMetni;
        public String konumAdi;
        public String baskinRenkHex;
        public long begeniSayisi;
        public long yorumSayisi;
        public boolean begenildiMi;
        public boolean favoriMi;
        public boolean benimPaylasimim;
        public boolean takipEdiyorMu;
    }

    public interface EtkilesimDinleyici {
        void onBegenTiklandi(Paylasim paylasim);
        void onYorumTiklandi(Paylasim paylasim);
        void onFavoriTiklandi(Paylasim paylasim);
        void onIndirTiklandi(Paylasim paylasim);
        void onSilTiklandi(Paylasim paylasim);
        void onTakipTiklandi(Paylasim paylasim);
    }

    private final List<Paylasim> liste = new ArrayList<>();
    private final EtkilesimDinleyici dinleyici;

    public AkisAdapter(EtkilesimDinleyici dinleyici) {
        this.dinleyici = dinleyici;
    }

    public void listeyiGuncelle(List<Paylasim> yeniListe) {
        liste.clear();
        liste.addAll(yeniListe);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public PaylasimViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemAkisPaylasimBinding binding = ItemAkisPaylasimBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new PaylasimViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull PaylasimViewHolder holder, int position) {
        Paylasim p = liste.get(position);
        float yogunluk = holder.itemView.getResources().getDisplayMetrics().density;
        holder.binding.getRoot().setTag(p.id);
        holder.binding.tvYazar.setText(!TextUtils.isEmpty(p.yazarAd) ? p.yazarAd : "Kullanıcı");

        Bitmap fotoBitmap = null;
        if (!TextUtils.isEmpty(p.fotoBase64)) {
            try {
                byte[] bytes = Base64.decode(p.fotoBase64, Base64.DEFAULT);
                fotoBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                holder.binding.ivPaylasimFoto.setImageBitmap(fotoBitmap);
                holder.binding.ivPaylasimFoto.setVisibility(View.VISIBLE);
            } catch (Exception e) {
                holder.binding.ivPaylasimFoto.setVisibility(View.GONE);
            }
        } else {
            holder.binding.ivPaylasimFoto.setVisibility(View.GONE);
        }

        if (!TextUtils.isEmpty(p.baskinRenkHex)) {
            renkTemasiniUygula(holder, p.baskinRenkHex);
        } else {
            renkTemasiniUygula(holder, "#0F766E");
            if (fotoBitmap != null) {
                final String beklenenId = p.id;
                Palette.from(fotoBitmap).generate(palette -> {
                    int varsayilan = Color.parseColor("#0F766E");
                    int cikanRenk = palette != null
                            ? palette.getVibrantColor(palette.getDominantColor(varsayilan))
                            : varsayilan;
                    p.baskinRenkHex = String.format("#%06X", (0xFFFFFF & cikanRenk));
                    if (beklenenId != null && beklenenId.equals(holder.binding.getRoot().getTag())) {
                        renkTemasiniUygula(holder, p.baskinRenkHex);
                    }
                });
            }
        }

        if (!TextUtils.isEmpty(p.konumAdi)) {
            holder.binding.tvKonum.setText(p.konumAdi);
            holder.binding.tvKonum.setVisibility(View.VISIBLE);
        } else {
            holder.binding.tvKonum.setVisibility(View.GONE);
        }

        if (!TextUtils.isEmpty(p.notMetni)) {
            holder.binding.tvNot.setText(p.notMetni);
            holder.binding.tvNot.setVisibility(View.VISIBLE);
        } else {
            holder.binding.tvNot.setVisibility(View.GONE);
        }

        long guvenliBegeni = Math.max(0L, p.begeniSayisi);
        holder.binding.btnBegen.setText(String.valueOf(guvenliBegeni));
        holder.binding.btnBegen.setTextColor(RENK_IKON_KOYU);
        holder.binding.btnBegen.setBackgroundTintList(ColorStateList.valueOf(Color.WHITE));
        holder.binding.btnBegen.setStrokeColor(ColorStateList.valueOf(RENK_CERCEVE));
        holder.binding.btnBegen.setStrokeWidth(Math.round(yogunluk));
        if (p.begenildiMi) {
            holder.binding.btnBegen.setIconResource(R.drawable.ic_kalp_dolu);
            holder.binding.btnBegen.setIconTint(ColorStateList.valueOf(RENK_KALP_KIRMIZI));
        } else {
            holder.binding.btnBegen.setIconResource(R.drawable.ic_kalp_bos);
            holder.binding.btnBegen.setIconTint(ColorStateList.valueOf(RENK_IKON_KOYU));
        }

        long guvenliYorum = Math.max(0L, p.yorumSayisi);
        holder.binding.btnYorum.setText(String.valueOf(guvenliYorum));
        holder.binding.btnYorum.setTextColor(RENK_IKON_KOYU);
        holder.binding.btnYorum.setIconTint(ColorStateList.valueOf(RENK_IKON_KOYU));
        holder.binding.btnYorum.setBackgroundTintList(ColorStateList.valueOf(Color.WHITE));
        holder.binding.btnYorum.setStrokeColor(ColorStateList.valueOf(RENK_CERCEVE));
        holder.binding.btnYorum.setStrokeWidth(Math.round(yogunluk));

        if (p.favoriMi) {
            holder.binding.btnFavori.setIconResource(R.drawable.ic_favori_dolu);
            holder.binding.btnFavori.setIconTint(ColorStateList.valueOf(RENK_FAVORI_VURGU));
        } else {
            holder.binding.btnFavori.setIconResource(R.drawable.ic_favori_bos);
            holder.binding.btnFavori.setIconTint(ColorStateList.valueOf(RENK_IKON_KOYU));
        }
        holder.binding.btnIndir.setIconTint(ColorStateList.valueOf(RENK_IKON_KOYU));

        holder.binding.btnBegen.setOnClickListener(v -> {
            if (dinleyici != null) dinleyici.onBegenTiklandi(p);
        });
        holder.binding.btnYorum.setOnClickListener(v -> {
            if (dinleyici != null) dinleyici.onYorumTiklandi(p);
        });
        holder.binding.btnFavori.setOnClickListener(v -> {
            if (dinleyici != null) dinleyici.onFavoriTiklandi(p);
        });
        holder.binding.btnIndir.setOnClickListener(v -> {
            if (dinleyici != null) dinleyici.onIndirTiklandi(p);
        });

        // Takip sistemi: kendi paylaşımında buton görünmez
        boolean takipGoster = !p.benimPaylasimim && !TextUtils.isEmpty(p.yazarUid);
        holder.binding.btnTakip.setVisibility(takipGoster ? View.VISIBLE : View.GONE);
        holder.binding.btnTakip.setText(p.takipEdiyorMu ? R.string.takip_ediliyor : R.string.takip_et);
        holder.binding.btnTakip.setOnClickListener(v -> {
            if (dinleyici != null) dinleyici.onTakipTiklandi(p);
        });

        if (holder.btnSil != null) {
            holder.btnSil.setVisibility(p.benimPaylasimim ? View.VISIBLE : View.GONE);
            holder.btnSil.setImageTintList(ColorStateList.valueOf(RENK_IKON_KOYU));
            holder.btnSil.setOnClickListener(v -> {
                if (dinleyici != null && p.benimPaylasimim) dinleyici.onSilTiklandi(p);
            });
        }

        holder.binding.getRoot().setOnLongClickListener(v -> {
            if (dinleyici != null && p.benimPaylasimim) {
                dinleyici.onSilTiklandi(p);
                return true;
            }
            return false;
        });
    }

    private void renkTemasiniUygula(PaylasimViewHolder holder, String renkHex) {
        try {
            int baskinRenk = Color.parseColor(renkHex);
            int ferahZemin = ColorUtils.blendARGB(baskinRenk, Color.WHITE, 0.90f);
            int inceCerceve = ColorUtils.blendARGB(baskinRenk, Color.WHITE, 0.65f);

            holder.binding.getRoot().setCardBackgroundColor(ferahZemin);
            holder.binding.getRoot().setStrokeColor(inceCerceve);
            holder.binding.getRoot().setStrokeWidth(Math.round(
                    1.2f * holder.itemView.getResources().getDisplayMetrics().density));

            holder.binding.cardRenkRozeti.setCardBackgroundColor(baskinRenk);
            holder.binding.cardRenkRozeti.setVisibility(View.VISIBLE);

            holder.binding.tvYazar.setTextColor(RENK_ANA_YAZI);
            holder.binding.tvNot.setTextColor(RENK_ANA_YAZI);
            holder.binding.tvKonum.setTextColor(RENK_IKINCIL_YAZI);
        } catch (Exception e) {
            holder.binding.getRoot().setCardBackgroundColor(Color.WHITE);
            holder.binding.cardRenkRozeti.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return liste.size();
    }

    static class PaylasimViewHolder extends RecyclerView.ViewHolder {
        final ItemAkisPaylasimBinding binding;
        final ImageButton btnSil;

        PaylasimViewHolder(ItemAkisPaylasimBinding binding) {
            super(binding.getRoot());
            this.binding = binding;

            if (binding.btnIndir.getParent() instanceof LinearLayout) {
                LinearLayout satir = (LinearLayout) binding.btnIndir.getParent();
                float yogunluk = itemView.getResources().getDisplayMetrics().density;
                int boyut = Math.round(36 * yogunluk);
                int icBosluk = Math.round(8 * yogunluk);

                ImageButton silBtn = new ImageButton(itemView.getContext());
                silBtn.setImageResource(R.drawable.ic_sil);
                silBtn.setScaleType(ImageView.ScaleType.FIT_CENTER);
                silBtn.setImageTintList(ColorStateList.valueOf(RENK_IKON_KOYU));
                silBtn.setBackgroundColor(Color.TRANSPARENT);
                silBtn.setContentDescription("Paylaşımı Sil");
                silBtn.setPadding(icBosluk, icBosluk, icBosluk, icBosluk);
                silBtn.setVisibility(View.GONE);

                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(boyut, boyut);
                params.setMarginStart(Math.round(2 * yogunluk));
                satir.addView(silBtn, params);
                this.btnSil = silBtn;
            } else {
                this.btnSil = null;
            }
        }
    }
}