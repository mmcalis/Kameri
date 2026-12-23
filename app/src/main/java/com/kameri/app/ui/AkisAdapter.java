package com.kameri.app.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.Base64;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.graphics.ColorUtils;
import androidx.palette.graphics.Palette;
import androidx.recyclerview.widget.RecyclerView;

import com.kameri.app.R;
import com.kameri.app.databinding.ItemAkisPaylasimBinding;
import com.kameri.app.util.TemaYoneticisi;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AkisAdapter extends RecyclerView.Adapter<AkisAdapter.PaylasimViewHolder> {

    public static class Paylasim {
        public String id;
        public String yazarUid;
        public String yazarAd;
        public Bitmap yazarAvatar;
        public String fotoBase64;
        public String notMetni;
        public String konumAdi;
        public String baskinRenkHex;
        public long begeniSayisi;
        public long yorumSayisi;
        public boolean begenildiMi;
        public boolean favoriMi;
        public boolean benimPaylasimim;
    }

    public interface EtkilesimDinleyici {
        void onKartTiklandi(Paylasim paylasim);

        void onSilTiklandi(Paylasim paylasim);

        default void onYazarTiklandi(Paylasim paylasim) {
        }
    }

    private final List<Paylasim> liste = new ArrayList<>();
    private final EtkilesimDinleyici dinleyici;
    private boolean profilSilButonuGoster = false;

    public AkisAdapter(EtkilesimDinleyici dinleyici) {
        this.dinleyici = dinleyici;
    }

    public void setProfilSilButonuGoster(boolean goster) {
        this.profilSilButonuGoster = goster;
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
        Context ctx = holder.itemView.getContext();
        float yogunluk = holder.itemView.getResources().getDisplayMetrics().density;
        holder.binding.getRoot().setTag(p.id);
        holder.binding.tvYazar.setText(!TextUtils.isEmpty(p.yazarAd) ? p.yazarAd : "@kullanici");

        // Pinterest tarzı doğal oranlı fotoğraf görünümü
        holder.binding.ivPaylasimFoto.setAdjustViewBounds(true);
        holder.binding.ivPaylasimFoto.setScaleType(ImageView.ScaleType.FIT_CENTER);
        holder.binding.ivPaylasimFoto.setMaxHeight(Math.round(280 * yogunluk));
        ViewGroup.LayoutParams fotoParams = holder.binding.ivPaylasimFoto.getLayoutParams();
        fotoParams.height = ViewGroup.LayoutParams.WRAP_CONTENT;
        holder.binding.ivPaylasimFoto.setLayoutParams(fotoParams);

        ViewGroup.MarginLayoutParams kartParams = (ViewGroup.MarginLayoutParams) holder.binding.getRoot().getLayoutParams();
        int yanBosluk = Math.round(4 * yogunluk);
        kartParams.setMargins(yanBosluk, 0, yanBosluk, Math.round(10 * yogunluk));
        holder.binding.getRoot().setLayoutParams(kartParams);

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
            renkTemasiniUygula(holder, p, p.baskinRenkHex);
        } else {
            renkTemasiniUygula(holder, p, "#18181B");
            if (fotoBitmap != null) {
                final String beklenenId = p.id;
                Palette.from(fotoBitmap).generate(palette -> {
                    int varsayilan = Color.parseColor("#18181B");
                    int cikanRenk = palette != null
                            ? palette.getVibrantColor(palette.getDominantColor(varsayilan))
                            : varsayilan;
                    p.baskinRenkHex = String.format("#%06X", (0xFFFFFF & cikanRenk));
                    if (beklenenId != null && beklenenId.equals(holder.binding.getRoot().getTag())) {
                        renkTemasiniUygula(holder, p, p.baskinRenkHex);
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

        boolean silButonuAktif = profilSilButonuGoster && p.benimPaylasimim;

        // Açıklama varsa kartta en fazla 2 satır olarak göster
        if (!TextUtils.isEmpty(p.notMetni)) {
            holder.binding.tvNot.setText(p.notMetni.trim());
            holder.binding.tvNot.setMaxLines(2);
            holder.binding.tvNot.setEllipsize(TextUtils.TruncateAt.END);
            holder.binding.tvNot.setTextColor(TemaYoneticisi.anaMetinRengi(ctx));
            holder.binding.tvNot.setTextSize(12.5f);
            holder.binding.tvNot.setPadding(
                    holder.binding.tvNot.getPaddingLeft(),
                    holder.binding.tvNot.getPaddingTop(),
                    silButonuAktif ? Math.round(34 * yogunluk) : 0,
                    holder.binding.tvNot.getPaddingBottom()
            );
            holder.binding.tvNot.setVisibility(View.VISIBLE);
        } else {
            holder.binding.tvNot.setVisibility(View.GONE);
        }

        if (holder.binding.btnBegen.getParent() instanceof View) {
            ((View) holder.binding.btnBegen.getParent()).setVisibility(View.GONE);
        }

        // Profilde sağ alt köşede silme butonu
        if (silButonuAktif) {
            boolean karanlik = TemaYoneticisi.karanlikModMu(ctx);
            GradientDrawable silBg = new GradientDrawable();
            silBg.setShape(GradientDrawable.OVAL);
            silBg.setColor(karanlik ? Color.parseColor("#CC18181C") : Color.parseColor("#E6FFFFFF"));
            silBg.setStroke(Math.round(1f * yogunluk), TemaYoneticisi.kenarlikRengi(ctx));
            holder.btnKartSil.setBackground(silBg);
            holder.btnKartSil.setImageTintList(ColorStateList.valueOf(
                    karanlik ? Color.parseColor("#F87171") : Color.parseColor("#DC2626")));
            holder.btnKartSil.setVisibility(View.VISIBLE);
            holder.btnKartSil.setOnClickListener(v -> {
                if (dinleyici != null) dinleyici.onSilTiklandi(p);
            });
        } else {
            holder.btnKartSil.setVisibility(View.GONE);
            holder.btnKartSil.setOnClickListener(null);
        }

        // Yazar adı veya mini avatara tek tıkla profiline git
        View.OnClickListener profilTiklama = v -> {
            if (dinleyici != null && !TextUtils.isEmpty(p.yazarUid)) {
                dinleyici.onYazarTiklandi(p);
            }
        };
        holder.binding.tvYazar.setOnClickListener(profilTiklama);
        holder.binding.cardRenkRozeti.setOnClickListener(profilTiklama);

        holder.binding.getRoot().setOnClickListener(v -> {
            if (dinleyici != null) dinleyici.onKartTiklandi(p);
        });

        holder.binding.getRoot().setOnLongClickListener(v -> {
            if (dinleyici != null && p.benimPaylasimim) {
                dinleyici.onSilTiklandi(p);
                return true;
            }
            return false;
        });
    }

    private void renkTemasiniUygula(PaylasimViewHolder holder, Paylasim p, String renkHex) {
        Context ctx = holder.itemView.getContext();
        float yogunluk = holder.itemView.getResources().getDisplayMetrics().density;
        int baskinRenk = Color.parseColor("#18181B");
        try {
            baskinRenk = Color.parseColor(renkHex);
            int canliZemin = TemaYoneticisi.tonlaHarmanla(ctx, baskinRenk, 0.89f, 0.82f);
            int inceRenkliCerceve = TemaYoneticisi.cerceveHarmanla(ctx, baskinRenk);

            holder.binding.getRoot().setCardBackgroundColor(canliZemin);
            holder.binding.getRoot().setStrokeColor(inceRenkliCerceve);
            holder.binding.getRoot().setStrokeWidth(Math.round(1.2f * yogunluk));

            holder.binding.tvYazar.setTextColor(TemaYoneticisi.anaMetinRengi(ctx));
            holder.binding.tvKonum.setTextColor(TemaYoneticisi.ikincilMetinRengi(ctx));
        } catch (Exception e) {
            holder.binding.getRoot().setCardBackgroundColor(TemaYoneticisi.kartZemini(ctx));
            holder.binding.tvYazar.setTextColor(TemaYoneticisi.anaMetinRengi(ctx));
            holder.binding.tvKonum.setTextColor(TemaYoneticisi.ikincilMetinRengi(ctx));
        }

        int boyut = Math.round(22 * yogunluk);
        ViewGroup.LayoutParams rozetLp = holder.binding.cardRenkRozeti.getLayoutParams();
        if (rozetLp != null) {
            rozetLp.width = boyut;
            rozetLp.height = boyut;
            holder.binding.cardRenkRozeti.setLayoutParams(rozetLp);
        }
        holder.binding.cardRenkRozeti.setRadius(boyut / 2f);
        holder.binding.cardRenkRozeti.setStrokeWidth(Math.round(1f * yogunluk));
        holder.binding.cardRenkRozeti.setStrokeColor(TemaYoneticisi.cerceveHarmanla(ctx, baskinRenk));
        holder.binding.cardRenkRozeti.removeAllViews();
        holder.binding.cardRenkRozeti.setVisibility(View.VISIBLE);

        if (p.yazarAvatar != null) {
            holder.binding.cardRenkRozeti.setCardBackgroundColor(TemaYoneticisi.kartZemini(ctx));
            ImageView iv = new ImageView(ctx);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setImageBitmap(p.yazarAvatar);
            holder.binding.cardRenkRozeti.addView(iv, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } else {
            int rozetZemin = (TemaYoneticisi.karanlikModMu(ctx) && ColorUtils.calculateLuminance(baskinRenk) < 0.08)
                    ? Color.parseColor("#3F3F46")
                    : baskinRenk;
            holder.binding.cardRenkRozeti.setCardBackgroundColor(rozetZemin);
            TextView tvHarf = new TextView(ctx);
            String temiz = !TextUtils.isEmpty(p.yazarAd) ? p.yazarAd.trim() : "@kullanici";
            String harfKaynak = temiz.startsWith("@") && temiz.length() > 1 ? temiz.substring(1) : temiz;
            String harf = !TextUtils.isEmpty(harfKaynak)
                    ? harfKaynak.substring(0, 1).toUpperCase(Locale.ROOT)
                    : "K";
            tvHarf.setText(harf);
            tvHarf.setGravity(Gravity.CENTER);
            tvHarf.setTextSize(10f);
            tvHarf.setTypeface(null, Typeface.BOLD);
            tvHarf.setTextColor(Color.WHITE);
            holder.binding.cardRenkRozeti.addView(tvHarf, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
    }

    @Override
    public int getItemCount() {
        return liste.size();
    }

    static class PaylasimViewHolder extends RecyclerView.ViewHolder {
        final ItemAkisPaylasimBinding binding;
        final ImageButton btnKartSil;

        PaylasimViewHolder(ItemAkisPaylasimBinding binding) {
            super(binding.getRoot());
            this.binding = binding;

            Context ctx = binding.getRoot().getContext();
            float d = ctx.getResources().getDisplayMetrics().density;
            int boyut = Math.round(30 * d);
            int pad = Math.round(7 * d);
            int kenarBosluk = Math.round(8 * d);

            btnKartSil = new ImageButton(ctx);
            btnKartSil.setImageResource(R.drawable.ic_sil);
            btnKartSil.setScaleType(ImageView.ScaleType.FIT_CENTER);
            btnKartSil.setPadding(pad, pad, pad, pad);
            btnKartSil.setContentDescription("Paylaşımı Sil");
            btnKartSil.setVisibility(View.GONE);
            btnKartSil.setElevation(4 * d);

            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(boyut, boyut, Gravity.BOTTOM | Gravity.END);
            lp.setMargins(0, 0, kenarBosluk, kenarBosluk);
            binding.getRoot().addView(btnKartSil, lp);
        }
    }
}