package com.example.emergencyalertsystem;

import android.content.Context;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

public class PhotoAdapter extends RecyclerView.Adapter<PhotoAdapter.PhotoViewHolder> {
    private final ArrayList<Uri> photoUris;
    private final Context context;
    private final PhotoDeleteListener deleteListener;

    public interface PhotoDeleteListener {
        void onPhotoListChanged(int listSize);
    }

    public PhotoAdapter(ArrayList<Uri> photoUris, Context context, PhotoDeleteListener deleteListener) {
        this.photoUris = photoUris;
        this.context = context;
        this.deleteListener = deleteListener;
    }

    @NonNull
    @Override
    public PhotoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_photo, parent, false);
        int size = (int) (100 * context.getResources().getDisplayMetrics().density);
        RecyclerView.LayoutParams params = new RecyclerView.LayoutParams(size, size);
        params.setMargins(8, 8, 8, 8);
        view.setLayoutParams(params);
        return new PhotoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PhotoViewHolder holder, int position) {
        holder.photoImage.setImageURI(photoUris.get(position));
        holder.btnDelete.setOnClickListener(v -> {
            photoUris.remove(position);
            notifyItemRemoved(position);
            notifyItemRangeChanged(position, getItemCount());
            if (deleteListener != null) {
                deleteListener.onPhotoListChanged(photoUris.size());
            }
        });
    }

    @Override
    public int getItemCount() {
        return photoUris.size();
    }

    static class PhotoViewHolder extends RecyclerView.ViewHolder {
        ImageView photoImage, btnDelete;

        PhotoViewHolder(@NonNull View itemView) {
            super(itemView);
            photoImage = itemView.findViewById(R.id.photo_image);
            btnDelete = itemView.findViewById(R.id.btn_delete_photo);
        }
    }
}
