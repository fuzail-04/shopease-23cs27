package pk.edu.nfciet.shopease;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import android.Manifest;
import android.annotation.SuppressLint;
import android.content.pm.PackageManager;
import android.location.Location;
import java.util.Collections;
import android.view.View;
import android.content.Intent;
import android.content.ActivityNotFoundException;
import android.net.Uri;
import com.google.android.gms.maps.model.LatLngBounds;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

import java.util.Locale;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;



public class PickupActivity extends AppCompatActivity {

    private final List<PickupPoint> points =
            new ArrayList<>();
    private FusedLocationProviderClient client;
    private Location lastLocation;
    private CancellationTokenSource locationRequest;

    private PickupAdapter adapter;
    private TextView tvStatus;

    private GoogleMap map;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pickup);

        setSupportActionBar(findViewById(R.id.toolbar));

        if (getSupportActionBar() != null) {
            getSupportActionBar()
                    .setDisplayHomeAsUpEnabled(true);
        }

        tvStatus = findViewById(R.id.tvStatus);

        RecyclerView rv = findViewById(R.id.rvPoints);

        rv.setLayoutManager(new LinearLayoutManager(this));

        adapter = new PickupAdapter(
                points, this::pick, this::openInMaps);

        rv.setAdapter(adapter);

        loadPoints();
        SupportMapFragment fragment =
                (SupportMapFragment)
                        getSupportFragmentManager()
                                .findFragmentById(R.id.map);

        if (fragment != null) {

            fragment.getMapAsync(m -> {

                map = m;

                map.getUiSettings()
                        .setZoomControlsEnabled(true);

                map.moveCamera(
                        CameraUpdateFactory.newLatLngZoom(
                                new LatLng(31.4187, 73.0791),
                                12f));
                client = LocationServices
                        .getFusedLocationProviderClient(this);

                findViewById(R.id.btnNearest)
                        .setOnClickListener(v ->
                                onFindNearestClicked());

                showMarkers();

                if (lastLocation != null && hasLocationPermission()) {
                    map.setMyLocationEnabled(true);
                    showNearest(lastLocation);
                }

            });
        }
    }

    private boolean hasLocationPermission() {

        return ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED

                ||

                ContextCompat.checkSelfPermission(
                        this, Manifest.permission.ACCESS_COARSE_LOCATION)
                        == PackageManager.PERMISSION_GRANTED;
    }

    private void onFindNearestClicked() {

        if (hasLocationPermission()) {

            findNearest();

        } else {

            askLocation.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    @SuppressLint("MissingPermission")
    private void findNearest() {

        if (!hasLocationPermission()) {
            return;
        }

        tvStatus.setText("Finding your location...");

        if (map != null) {
            map.setMyLocationEnabled(true);
        }

        if (locationRequest != null) {
            locationRequest.cancel();
        }

        CancellationTokenSource request =
                new CancellationTokenSource();

        locationRequest = request;

        client.getCurrentLocation(
                        Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                        request.getToken())

                .addOnSuccessListener(loc -> {

                    if (isFinishing() || isDestroyed()
                            || locationRequest != request) {
                        return;
                    }

                    if (loc == null) {

                        tvStatus.setText(
                                "Turn on location and try again");

                        return;
                    }

                    lastLocation = loc;

                    showNearest(loc);
                })

                .addOnFailureListener(e -> {

                    if (!isFinishing() && !isDestroyed()
                            && locationRequest == request) {

                        tvStatus.setText(
                                "Could not get your location");
                    }
                });
    }

    private void showNearest(Location me) {

        if (points.isEmpty()) {
            tvStatus.setText("No pickup points available");
            return;
        }

        for (PickupPoint p : points) {

            float[] result = new float[1];

            Location.distanceBetween(
                    me.getLatitude(),
                    me.getLongitude(),
                    p.lat,
                    p.lng,
                    result);

            p.distance = result[0];
        }

        Collections.sort(points, (a, b) ->
                Float.compare(a.distance, b.distance));

        adapter.notifyDataSetChanged();

        PickupPoint nearest = points.get(0);

        tvStatus.setText(String.format(
                Locale.US,
                "Nearest: %s · %.1f km",
                nearest.name,
                nearest.distance / 1000f));

        if (map != null) {

            LatLng user = new LatLng(
                    me.getLatitude(),
                    me.getLongitude());

            LatLng store = new LatLng(
                    nearest.lat, nearest.lng);

            View mapView = findViewById(R.id.map);

            mapView.post(() -> {

                if (isFinishing() || isDestroyed()
                        || mapView.getWidth() == 0
                        || mapView.getHeight() == 0) {
                    return;
                }

                if (nearest.distance < 5) {

                    map.animateCamera(
                            CameraUpdateFactory.newLatLngZoom(
                                    store, 16f));

                } else {

                    LatLngBounds bounds =
                            new LatLngBounds.Builder()
                                    .include(user)
                                    .include(store)
                                    .build();

                    int padding = Math.min(
                            mapView.getWidth(),
                            mapView.getHeight()) / 5;

                    map.animateCamera(
                            CameraUpdateFactory.newLatLngBounds(
                                    bounds, padding));
                }
            });
        }
    }
    @Override
    protected void onDestroy() {

        if (locationRequest != null) {
            locationRequest.cancel();
        }

        super.onDestroy();
    }
    private final ActivityResultLauncher<String[]> askLocation =
            registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(),
                    result -> {

                        if (hasLocationPermission()) {

                            findNearest();

                        } else {

                            tvStatus.setText(
                                    "Location not allowed. Choose a point from the list.");
                        }
                    });
    private void showMarkers() {

        if (map == null) {
            return;
        }

        map.clear();

        for (PickupPoint p : points) {

            Marker marker = map.addMarker(
                    new MarkerOptions()
                            .position(new LatLng(p.lat, p.lng))
                            .title(p.name)
                            .snippet(p.address)
                            .icon(BitmapDescriptorFactory
                                    .defaultMarker(
                                            BitmapDescriptorFactory.HUE_ORANGE
                                    )));

            if (marker != null) {
                marker.setTag(p);
            }
        }
    }

    private void loadPoints() {

        tvStatus.setText("Loading pickup points...");

        FirebaseFirestore.getInstance()
                .collection("pickupPoints")
                .get()
                .addOnSuccessListener(snap -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    points.clear();
                    points.addAll(
                            snap.toObjects(PickupPoint.class));

                    adapter.notifyDataSetChanged();

                    if (points.isEmpty()) {
                        tvStatus.setText("No pickup points found");
                    } else {
                        tvStatus.setText(
                                points.size() + " pickup points");
                    }
                })
                .addOnFailureListener(e -> {

                    tvStatus.setText(
                            "Error: " + e.getMessage());

                    android.util.Log.e(
                            "PickupActivity",
                            "Failed to load pickup points", e);
                    showMarkers();

                    if (lastLocation != null) {
                        showNearest(lastLocation);
                    }
                });
    }

    private void pick(PickupPoint p) {

        Toast.makeText(this,
                p.name, Toast.LENGTH_SHORT).show();
    }

    private void openInMaps(PickupPoint p) {

        Uri uri = Uri.parse(
                "geo:" + p.lat + "," + p.lng
                        + "?q=" + p.lat + "," + p.lng
                        + "(" + Uri.encode(p.name) + ")");

        Intent intent = new Intent(
                Intent.ACTION_VIEW, uri);

        try {

            startActivity(intent);

        } catch (ActivityNotFoundException e) {

            Toast.makeText(this,
                    "No map application found",
                    Toast.LENGTH_SHORT).show();
        }
    }


    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}