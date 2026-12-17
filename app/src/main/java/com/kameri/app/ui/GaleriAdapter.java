package com.kameri.app.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import android.graphics.drawable.Drawable;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.kameri.app.R;
import com.kameri.app.data.Ani;
import com.kameri.app.databinding.KartAniBinding;

import java.io.File;
import java.util.Locale;
import java.util.Objects;

final class GaleriAdapter extends ListAdapter<Ani, GaleriAdapter.AniTutucu> {

    private static final DiffUtil.ItemCallback<Ani> FARK = new DiffUtil.ItemCallback<Ani>() {
        @Override
        public boolean areItemsTheSame(@NonNull Ani eski, @NonNull Ani yeni) {
            return eski.id == yeni.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull Ani eski, @NonNull Ani yeni) {
            return Objects.equals(eski.fotoYolu, yeni.fotoYolu)
                    && Objects.equals(eski.duyguEtiketi, yeni.duyguEtiketi)
                    && Objects.equals(eski.notMetni, yeni.notMetni);
        }
    };

    GaleriAdapter() {
        super(FARK);
        setStateRestorationPolicy(StateRestorationPolicy.PREVENT_WHEN_EMPTY);
    }

    @NonNull
    @Override
    public AniTutucu onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        return new AniTutucu(KartAniBinding.inflate(inflater, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull AniTutucu holder, int position) {
        holder.goster(getItem(position));
    }

    static final class AniTutucu extends RecyclerView.ViewHolder {
        private final KartAniBinding binding;

        AniTutucu(KartAniBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void goster(Ani ani) {
            Context context = itemView.getContext();
            // Arama sonucu değişse de dokunulan anının Room kimliğini gönder.
            itemView.setOnClickListener(v -> AniDetayActivity.ac(v.getContext(), ani.id));
            String yol = ani.fotoYolu;
            if (yol != null && !yol.isEmpty() && Uri.parse(yol).getScheme() == null
                    && !new File(yol).isAbsolute()) {
                yol = new File(context.getFilesDir(), yol).getAbsolutePath();
            }
            final String kaynak = yol;
            binding.fotoTekrar.setOnClickListener(v -> yukle(kaynak));
            yukle(kaynak);

            String not = ani.notMetni == null ? "" : ani.notMetni.trim();
            binding.fotograf.setContentDescription(not.isEmpty()
                    ? context.getString(R.string.ani_fotografi) : not);

            String duygu = ani.duyguEtiketi == null ? "" : ani.duyguEtiketi.trim();
            binding.rozet.setVisibility(duygu.isEmpty() ? View.GONE : View.VISIBLE);
            binding.rozet.setText(duygu);
            binding.rozet.setBackgroundTintList(
                    ColorStateList.valueOf(context.getColor(rozetRengi(duygu))));
        }

        private void yukle(String kaynak) {
            binding.fotoTekrar.setVisibility(View.GONE);
            Glide.with(binding.fotograf)
                    .load(kaynak)
                    .placeholder(R.drawable.galeri_fotograf)
                    .error(R.drawable.galeri_fotograf)
                    .centerCrop()
                    .listener(new RequestListener<Drawable>() {
                        @Override
                        public boolean onLoadFailed(GlideException e, Object model,
                                Target<Drawable> target, boolean ilk) {
                            binding.fotoTekrar.setVisibility(View.VISIBLE);
                            return false;
                        }

                        @Override
                        public boolean onResourceReady(Drawable veri, Object model,
                                Target<Drawable> target, DataSource tur, boolean ilk) {
                            binding.fotoTekrar.setVisibility(View.GONE);
                            return false;
                        }
                    })
                    .into(binding.fotograf);
        }
    }

    @ColorRes
    private static int rozetRengi(String duygu) {
        switch (duygu.toLowerCase(Locale.forLanguageTag("tr"))) {
            case "mutlu":
                return R.color.duygu_mutlu;
            case "huzurlu":
                return R.color.duygu_huzurlu;
            case "heyecanlı":
                return R.color.duygu_heyecanli;
            case "nostaljik":
                return R.color.duygu_nostaljik;
            case "melankolik":
                return R.color.duygu_melankolik;
            default:
                return R.color.duygu_diger;
        }
    }
}
