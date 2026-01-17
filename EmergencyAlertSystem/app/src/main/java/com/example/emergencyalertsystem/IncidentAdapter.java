package com.example.emergencyalertsystem;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class IncidentAdapter extends RecyclerView.Adapter<IncidentAdapter.IncidentViewHolder> {

    private List<Incident> incidentList;
    private Context context;
    private OnIncidentClickListener clickListener;

    public interface OnIncidentClickListener {
        void onIncidentClick(Incident incident);
    }

    public IncidentAdapter(Context context, List<Incident> incidentList, OnIncidentClickListener listener) {
        this.context = context;
        this.incidentList = incidentList != null ? incidentList : new ArrayList<>();
        this.clickListener = listener;
    }

    @NonNull
    @Override
    public IncidentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_incident, parent, false);
        return new IncidentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull IncidentViewHolder holder, int position) {
        Incident incident = incidentList.get(position);

        holder.tvTitle.setText(incident.getTitle() != null ? incident.getTitle() : "");
        holder.tvDescription.setVisibility(View.GONE);
        holder.tvLocation.setText(incident.getLocation() != null ? incident.getLocation() : "");

        if (incident.getTimestamp() != null) {
            holder.tvTimestamp.setText(android.text.format.DateFormat.format("EEE dd/MM/yy 'at' HH:mm", incident.getTimestamp().toDate()));
        } else {
            holder.tvTimestamp.setText("");
        }

        List<String> imageUrls = incident.getImageUrls();
        if (imageUrls == null || imageUrls.isEmpty()) {
            holder.rvGallery.setVisibility(View.GONE);
        } else {
            holder.rvGallery.setVisibility(View.VISIBLE);
            if (holder.rvGallery.getAdapter() == null) {
                holder.galleryAdapter = new GalleryAdapter(context, imageUrls,
                        allUrls -> {
                            if (clickListener != null) {
                                clickListener.onIncidentClick(incident);
                            }
                        },
                        (allUrls, tappedPosition) -> {
                            if (clickListener != null) {
                                clickListener.onIncidentClick(incident);
                            }
                        });
                holder.rvGallery.setAdapter(holder.galleryAdapter);
            }
            else if (holder.galleryAdapter != null) {
                holder.galleryAdapter.updateImageUrls(imageUrls);
            }
        }

        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null) {
                clickListener.onIncidentClick(incident);
            }
        });
    }

    @Override
    public int getItemCount() {
        return incidentList != null ? incidentList.size() : 0;
    }

    static class IncidentViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvDescription, tvTimestamp, tvLocation;
        RecyclerView rvGallery;
        GalleryAdapter galleryAdapter;

        public IncidentViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tv_incident_title);
            tvDescription = itemView.findViewById(R.id.tv_incident_description);
            tvTimestamp = itemView.findViewById(R.id.tv_incident_timestamp);
            tvLocation = itemView.findViewById(R.id.tv_incident_location);
            rvGallery = itemView.findViewById(R.id.rv_gallery);
            rvGallery.setLayoutManager(new LinearLayoutManager(itemView.getContext(), LinearLayoutManager.HORIZONTAL, false));
        }
    }
}
