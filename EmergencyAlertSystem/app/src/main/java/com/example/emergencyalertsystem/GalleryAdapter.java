package com.example.emergencyalertsystem;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;

import java.util.ArrayList;
import java.util.List;

public class GalleryAdapter extends RecyclerView.Adapter<GalleryAdapter.GalleryViewHolder> {
    private List<String> imageUrls;
    private Context context;
    public static final int PREVIEW_LIMIT = 4;

    public interface OnOverlayClickListener {
        void onOverlayClick(List<String> allUrls);
    }

    public interface OnImageClickListener {
        void onImageClick(List<String> allUrls, int position);
    }

    private OnOverlayClickListener overlayClickListener;
    private OnImageClickListener imageClickListener;

    public GalleryAdapter(Context context, List<String> imageUrls,
                          OnOverlayClickListener overlayClickListener,
                          OnImageClickListener imageClickListener) {
        this.context = context;
        this.imageUrls = (imageUrls != null) ? imageUrls : new ArrayList<>();
        this.overlayClickListener = overlayClickListener;
        this.imageClickListener = imageClickListener;
    }

    public void updateImageUrls(List<String> newImageUrls) {
        this.imageUrls = (newImageUrls != null) ? newImageUrls : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public GalleryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_gallery_image, parent, false);
        return new GalleryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull GalleryViewHolder holder, int position) {
        if (imageUrls == null || imageUrls.size() == 0) {
            holder.imgGallery.setImageResource(R.drawable.default_photo);
            holder.tvOverlayCount.setVisibility(View.GONE);
            holder.tvOverlayCount.setOnClickListener(null);
            holder.imgGallery.setOnClickListener(null);
            return;
        }

        String url = imageUrls.get(position);

        float density = holder.itemView.getResources().getDisplayMetrics().density;
        int sizePx = (int) (96 * density);

        Glide.with(context)
                .load(url)
                .override(sizePx, sizePx)
                .centerCrop()
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .skipMemoryCache(false)
                .thumbnail(0.25f)
                .placeholder(R.drawable.default_photo)
                .into(holder.imgGallery);

        holder.imgGallery.setOnClickListener(v -> {
            if (imageClickListener != null) {
                imageClickListener.onImageClick(imageUrls, position);
            }
        });

        if (position == PREVIEW_LIMIT - 1 && imageUrls.size() > PREVIEW_LIMIT) {
            holder.tvOverlayCount.setVisibility(View.VISIBLE);
            holder.tvOverlayCount.setText("+" + (imageUrls.size() - (PREVIEW_LIMIT - 1)));
            holder.tvOverlayCount.setOnClickListener(v -> {
                if (overlayClickListener != null) {
                    overlayClickListener.onOverlayClick(imageUrls);
                }
            });
        } else {
            holder.tvOverlayCount.setVisibility(View.GONE);
            holder.tvOverlayCount.setOnClickListener(null);
        }
    }

    @Override
    public int getItemCount() {
        if (imageUrls == null) return 0;
        return imageUrls.size() > PREVIEW_LIMIT ? PREVIEW_LIMIT : imageUrls.size();
    }

    static class GalleryViewHolder extends RecyclerView.ViewHolder {
        ImageView imgGallery;
        TextView tvOverlayCount;

        public GalleryViewHolder(@NonNull View itemView) {
            super(itemView);
            imgGallery = itemView.findViewById(R.id.img_gallery);
            tvOverlayCount = itemView.findViewById(R.id.tv_overlay_count);
        }
    }
}
