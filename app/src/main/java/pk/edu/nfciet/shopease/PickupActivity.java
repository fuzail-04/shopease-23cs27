package pk.edu.nfciet.shopease;

import android.Manifest;
import android.content.Intent;
import android.content.ActivityNotFoundException;
import android.content.pm.PackageManager;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.app.ActivityCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.CameraUpdateFactory;

import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PickupActivity extends AppCompatActivity {

    private final List<PickupPoint> points =
            new ArrayList<>();

    private PickupAdapter adapter;

    private TextView tvStatus;

    private GoogleMap map;

    private FusedLocationProviderClient client;

    private Location lastLocation;

    private CancellationTokenSource locationRequest;

    // Location permission launcher

    private final ActivityResultLauncher<String[]> askLocation =
            registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(),
                    result -> {

                        boolean fine = Boolean.TRUE.equals(
                                result.get(
                                        Manifest.permission.ACCESS_FINE_LOCATION
                                )
                        );

                        boolean coarse = Boolean.TRUE.equals(
                                result.get(
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                        );

                        if (fine || coarse) {

                            findNearest();

                        } else {

                            tvStatus.setText(
                                    "Location permission denied"
                            );
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_pickup);

        // Initialize toolbar

        setSupportActionBar(
                findViewById(R.id.toolbar)
        );

        if (getSupportActionBar() != null) {

            getSupportActionBar()
                    .setDisplayHomeAsUpEnabled(true);
        }

        // Initialize views

        tvStatus = findViewById(R.id.tvStatus);

        RecyclerView rvPoints =
                findViewById(R.id.rvPoints);

        rvPoints.setLayoutManager(
                new LinearLayoutManager(this)
        );

        // Initialize adapter

        adapter = new PickupAdapter(
                points,
                this::pick,
                this::openInMaps
        );

        rvPoints.setAdapter(adapter);

        // Initialize location client

        client = LocationServices
                .getFusedLocationProviderClient(this);

        // Initialize Google Maps

        SupportMapFragment mapFragment =
                (SupportMapFragment)
                        getSupportFragmentManager()
                                .findFragmentById(R.id.map);

        if (mapFragment != null) {

            mapFragment.getMapAsync(googleMap -> {

                map = googleMap;

                LatLng faisalabad =
                        new LatLng(31.4187, 73.0791);

                map.moveCamera(
                        CameraUpdateFactory.newLatLngZoom(
                                faisalabad, 12f
                        )
                );

                map.getUiSettings()
                        .setZoomControlsEnabled(true);

                // Select pickup point using map marker

                map.setOnInfoWindowClickListener(marker -> {

                    Object tag = marker.getTag();

                    if (tag instanceof PickupPoint) {

                        pick((PickupPoint) tag);
                    }
                });

                showMarkers();

                if (lastLocation != null) {

                    enableMyLocation();

                    showNearest(lastLocation);
                }
            });
        }

        // Find nearest pickup point button

        findViewById(R.id.btnNearest)
                .setOnClickListener(v -> findNearest());

        // Load Firebase pickup points

        loadPoints();
    }

    // Load pickup points from Firestore

    private void loadPoints() {

        tvStatus.setText("Loading pickup points...");

        FirebaseFirestore.getInstance()
                .collection("pickupPoints")
                .get()
                .addOnSuccessListener(snapshot -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    points.clear();

                    for (DocumentSnapshot doc : snapshot) {

                        PickupPoint p =
                                doc.toObject(PickupPoint.class);

                        if (p != null) {

                            p.id = doc.getId();

                            points.add(p);
                        }
                    }

                    adapter.notifyDataSetChanged();

                    if (lastLocation != null) {

                        showNearest(lastLocation);

                    } else {

                        tvStatus.setText(
                                points.size()
                                        + " pickup points available"
                        );

                        showMarkers();
                    }
                })
                .addOnFailureListener(e -> {

                    if (!isFinishing() && !isDestroyed()) {

                        tvStatus.setText(
                                "Failed to load pickup points"
                        );
                    }
                });
    }

    // Display pickup points on Google Maps

    private void showMarkers() {

        if (map == null) {
            return;
        }

        map.clear();

        for (PickupPoint p : points) {

            LatLng position =
                    new LatLng(p.lat, p.lng);

            Marker marker = map.addMarker(
                    new MarkerOptions()
                            .position(position)
                            .title(p.name)
                            .snippet(p.address + " - Tap to select")
                            .icon(
                                    BitmapDescriptorFactory
                                            .defaultMarker(
                                                    BitmapDescriptorFactory
                                                            .HUE_ORANGE
                                            )
                            )
            );

            if (marker != null) {

                marker.setTag(p);
            }
        }
    }

    // Enable customer's location on Google Maps

    private void enableMyLocation() {

        if (map == null) {
            return;
        }

        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
        ) != PackageManager.PERMISSION_GRANTED

                &&

                ActivityCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                ) != PackageManager.PERMISSION_GRANTED) {

            return;
        }

        try {

            map.setMyLocationEnabled(true);

        } catch (SecurityException e) {

            tvStatus.setText(
                    "Location permission is required"
            );
        }
    }

    // Get current customer location

    private void findNearest() {

        // Check location permission

        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
        ) != PackageManager.PERMISSION_GRANTED

                &&

                ActivityCompat.checkSelfPermission(
                        this,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                ) != PackageManager.PERMISSION_GRANTED) {

            askLocation.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });

            return;
        }

        enableMyLocation();

        tvStatus.setText("Getting your location...");

        if (locationRequest != null) {

            locationRequest.cancel();
        }

        locationRequest = new CancellationTokenSource();

        // Request current location safely

        try {

            client.getCurrentLocation(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    locationRequest.getToken()
            ).addOnSuccessListener(location -> {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                if (location != null) {

                    lastLocation = location;

                    showNearest(location);

                } else {

                    tvStatus.setText(
                            "Unable to get location. Turn on GPS."
                    );
                }

            }).addOnFailureListener(e -> {

                if (!isFinishing() && !isDestroyed()) {

                    tvStatus.setText(
                            "Failed to get current location"
                    );
                }
            });

        } catch (SecurityException e) {

            tvStatus.setText(
                    "Location permission is required"
            );
        }
    }

    // Calculate nearest pickup point

    private void showNearest(Location location) {

        lastLocation = location;

        if (points.isEmpty()) {

            tvStatus.setText(
                    "No pickup points available"
            );

            if (map != null) {

                map.animateCamera(
                        CameraUpdateFactory.newLatLngZoom(
                                new LatLng(
                                        location.getLatitude(),
                                        location.getLongitude()
                                ),
                                14f
                        )
                );
            }

            return;
        }

        // Calculate distance of every pickup point

        for (PickupPoint p : points) {

            float[] results = new float[1];

            Location.distanceBetween(
                    location.getLatitude(),
                    location.getLongitude(),
                    p.lat,
                    p.lng,
                    results
            );

            p.distance = results[0];
        }

        // Sort nearest pickup point first

        points.sort(
                (a, b) -> Float.compare(
                        a.distance, b.distance
                )
        );

        adapter.notifyDataSetChanged();

        PickupPoint nearest = points.get(0);

        // Display nearest pickup point

        tvStatus.setText(
                "Nearest: " + nearest.name
                        + " ("
                        + String.format(
                        Locale.getDefault(),
                        "%.1f",
                        nearest.distance / 1000f
                )
                        + " km)"
        );

        // Display customer and nearest pickup point

        if (map != null) {

            showMarkers();

            LatLng userPosition = new LatLng(
                    location.getLatitude(),
                    location.getLongitude()
            );

            LatLng nearestPosition = new LatLng(
                    nearest.lat,
                    nearest.lng
            );

            if (nearest.distance < 5) {

                map.animateCamera(
                        CameraUpdateFactory.newLatLngZoom(
                                nearestPosition, 16f
                        )
                );

                return;
            }

            LatLngBounds bounds =
                    new LatLngBounds.Builder()
                            .include(userPosition)
                            .include(nearestPosition)
                            .build();

            View mapView = findViewById(R.id.map);

            if (mapView != null) {

                mapView.post(() -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    int padding = Math.min(
                            mapView.getWidth(),
                            mapView.getHeight()
                    ) / 5;

                    if (padding > 0) {

                        map.animateCamera(
                                CameraUpdateFactory
                                        .newLatLngBounds(
                                                bounds, padding
                                        )
                        );

                    } else {

                        map.animateCamera(
                                CameraUpdateFactory
                                        .newLatLngZoom(
                                                nearestPosition, 13f
                                        )
                        );
                    }
                });
            }
        }
    }

    // Select pickup point and return to CheckoutActivity

    private void pick(PickupPoint p) {

        Intent result = new Intent();

        result.putExtra("id", p.id);
        result.putExtra("name", p.name);
        result.putExtra("address", p.address);
        result.putExtra("lat", p.lat);
        result.putExtra("lng", p.lng);

        setResult(RESULT_OK, result);

        finish();
    }

    // Open directions in external maps app

    private void openInMaps(PickupPoint p) {

        String uri = "geo:"
                + p.lat + "," + p.lng
                + "?q="
                + p.lat + "," + p.lng
                + "(" + Uri.encode(p.name) + ")";

        Intent intent = new Intent(
                Intent.ACTION_VIEW,
                Uri.parse(uri)
        );

        try {

            startActivity(intent);

        } catch (ActivityNotFoundException e) {

            Toast.makeText(
                    this,
                    "No maps application installed",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // Back button

    @Override
    public boolean onSupportNavigateUp() {

        finish();

        return true;
    }

    // Cancel location request

    @Override
    protected void onDestroy() {

        if (locationRequest != null) {

            locationRequest.cancel();
        }

        super.onDestroy();
    }
}