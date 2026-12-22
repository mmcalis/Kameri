package com.kameri.app.ui;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.text.TextUtils;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.core.graphics.ColorUtils;
import androidx.palette.graphics.Palette;
import androidx.recyclerview.widget.RecyclerView;

import com.kameri.app.databinding.ItemAkisPaylasimBinding;

import java.util.ArrayList;
import java.util.List;

public class AkisAdapter extends RecyclerView.Adapter<AkisAdapter.PaylasimViewHolder> {

    private static final int RENK_ANA_YAZI = Color.parseColor("#09090B");
    private static final int RENK_IKINCIL_YAZI = Color.parseColor("#71717A");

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
    }

    public interface EtkilesimDinleyici {
        void onKartTiklandi(Paylasim paylasim);
        void onSilTiklandi(Paylasim paylasim);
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

        // Pinterest tarzi dogal oranli fotograf gorunumu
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
            renkTemasiniUygula(holder, p.baskinRenkHex);
        } else {
            renkTemasiniUygula(holder, "#18181B");
            if (fotoBitmap != null) {
                final String beklenenId = p.id;
                Palette.from(fotoBitmap).generate(palette -> {
                    int varsayilan = Color.parseColor("#18181B");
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

        // Ana akista goz yormamasi icin not ve alt butonlar gizli; dokununca detay kartinda acilir
        holder.binding.tvNot.setVisibility(View.GONE);
        if (holder.binding.btnBegen.getParent() instanceof View) {
            ((View) holder.binding.btnBegen.getParent()).setVisibility(View.GONE);
        }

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

    private void renkTemasiniUygula(PaylasimViewHolder holder, String renkHex) {
        try {
            int baskinRenk = Color.parseColor(renkHex);
            int ferahZemin = ColorUtils.blendARGB(baskinRenk, Color.WHITE, 0.92f);
            int inceCerceve = ColorUtils.blendARGB(baskinRenk, Color.WHITE, 0.72f);

            holder.binding.getRoot().setCardBackgroundColor(ferahZemin);
            holder.binding.getRoot().setStrokeColor(inceCerceve);
            holder.binding.getRoot().setStrokeWidth(Math.round(
                    1.0f * holder.itemView.getResources().getDisplayMetrics().density));

            holder.binding.cardRenkRozeti.setCardBackgroundColor(baskinRenk);
            holder.binding.cardRenkRozeti.setVisibility(View.VISIBLE);

            holder.binding.tvYazar.setTextColor(RENK_ANA_YAZI);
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

        PaylasimViewHolder(ItemAkisPaylasimBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}