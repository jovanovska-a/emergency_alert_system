package com.example.emergencyalertsystem;

import android.annotation.SuppressLint;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.location.Address;
import android.location.Geocoder;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.UiSettings;
import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

public class MapActivity extends AppCompatActivity implements OnMapReadyCallback {

    private GoogleMap mMap;
    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;
    private FirebaseFirestore db;
    private final Handler mainHandler = new Handler();
    private SearchView searchView;
    private Geocoder geocoder;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_view_map);

        // Status bar styling
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
            );
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            getWindow().setStatusBarColor(Color.WHITE);
        }

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        db = FirebaseFirestore.getInstance();
        geocoder = new Geocoder(this, Locale.getDefault());
        searchView = findViewById(R.id.search_location);

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) mapFragment.getMapAsync(this);

        setupSearchView();
        startLocationUpdates();
    }

    private void setupSearchView() {
        searchView.setIconified(false);
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                searchAddress(query.trim());
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                return false;
            }
        });

        searchView.setFocusable(true);
        searchView.setIconifiedByDefault(false);
        searchView.requestFocus();
        searchView.clearFocus();

        searchView.setQueryHint("Search location");
    }

    private void searchAddress(String query) {
        Toast.makeText(this, "Searching '" + query + "'", Toast.LENGTH_SHORT).show();  // Debug

        new Thread(() -> {
            try {
                List<Address> addresses = geocoder.getFromLocationName(query, 5);
                runOnUiThread(() -> {
                    if (!addresses.isEmpty()) {
                        Address address = addresses.get(0);
                        LatLng latLng = new LatLng(address.getLatitude(), address.getLongitude());
                        mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, 16f));
                        loadIncidentMarkers();
                        searchView.clearFocus();
                        Toast.makeText(this, "Moved to: " + query, Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "No results for '" + query + "' - Try 'Kumanovo'", Toast.LENGTH_LONG).show();
                    }
                });
            } catch (IOException | IllegalArgumentException e) {
                runOnUiThread(() -> {
                    Toast.makeText(this, "Geocoder failed - Check internet", Toast.LENGTH_LONG).show();
                    LatLng kumanovo = new LatLng(42.1364, 21.7155);
                    mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(kumanovo, 14f));
                    loadIncidentMarkers();
                });
            }
        }).start();
    }

    @SuppressLint("MissingPermission")
    private void startLocationUpdates() {
        LocationRequest request = LocationRequest.create()
                .setPriority(LocationRequest.PRIORITY_HIGH_ACCURACY)
                .setInterval(10_000)
                .setFastestInterval(5_000);

        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult locationResult) {
                if (locationResult == null || mMap == null) return;

                android.location.Location loc = locationResult.getLastLocation();
                if (loc != null) {
                    LatLng latLng = new LatLng(loc.getLatitude(), loc.getLongitude());
                    mMap.clear();
                    mMap.addMarker(new MarkerOptions().position(latLng).title("Your Location"));
                    mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, 16f));
                    loadIncidentMarkers();
                }
            }
        };

        fusedLocationClient.requestLocationUpdates(request, locationCallback, getMainLooper());
    }

    @SuppressLint("MissingPermission")
    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;
        UiSettings uiSettings = mMap.getUiSettings();
        uiSettings.setZoomControlsEnabled(true);
        uiSettings.setMyLocationButtonEnabled(true);
        mMap.setMyLocationEnabled(true);

        mMap.setOnMarkerClickListener(marker -> {
            marker.showInfoWindow();
            Object tag = marker.getTag();
            if (tag instanceof HashMap) {
                mainHandler.postDelayed(() -> marker.hideInfoWindow(), 1000);
            }
            return true;
        });
    }

    private void loadIncidentMarkers() {
        db.collection("Incidents").get().addOnCompleteListener(task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                mMap.clear();
                if (locationCallback != null) {
                }

                for (QueryDocumentSnapshot document : task.getResult()) {
                    Double lat = document.getDouble("latitude");
                    Double lng = document.getDouble("longitude");
                    if (lat == null || lng == null) continue;

                    LatLng latLng = new LatLng(lat, lng);
                    Marker marker = mMap.addMarker(new MarkerOptions()
                            .position(latLng)
                            .title(document.getString("incidentType"))
                            .snippet(document.getString("location"))
                            .icon(getMarkerIconForIncident(document.getString("incidentType"))));

                    if (marker != null) {
                        marker.setTag(new HashMap<>(document.getData()));
                    }
                }
            }
        });
    }

    private BitmapDescriptor getMarkerIconForIncident(String type) {
        int iconRes = R.drawable.other;
        if (type != null) {
            switch (type.toLowerCase()) {
                case "crime":
                    iconRes = R.drawable.crime;
                    break;
                case "road":
                    iconRes = R.drawable.road;
                    break;
                case "natural disaster":
                    iconRes = R.drawable.disaster;
                    break;
                case "fire":
                    iconRes = R.drawable.fire;
                    break;
                case "animal":
                    iconRes = R.drawable.animal;
                    break;
                case "other":
                    iconRes = R.drawable.other;
                    break;
            }
        }

        Resources res = getResources();
        float density = res.getDisplayMetrics().density;
        int sizePx = (int) (32 * density);

        Bitmap bmp = BitmapFactory.decodeResource(res, iconRes);
        Bitmap smallBmp = Bitmap.createScaledBitmap(bmp, sizePx, sizePx, false);

        return BitmapDescriptorFactory.fromBitmap(smallBmp);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (locationCallback != null) fusedLocationClient.removeLocationUpdates(locationCallback);
    }
}
