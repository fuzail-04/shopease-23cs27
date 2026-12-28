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

        tvStatus.setText(String.format(
                Locale.US,
                "You are here (±%.0f m)",
                me.getAccuracy()));

        if (map != null) {

            map.animateCamera(
                    CameraUpdateFactory.newLatLngZoom(
                            new LatLng(
                                    me.getLatitude(),
                                    me.getLongitude()),
                            14f));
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
                });
    }

    private void pick(PickupPoint p) {

        Toast.makeText(this,
                p.name, Toast.LENGTH_SHORT).show();
    }

    private void openInMaps(PickupPoint p) {

        Toast.makeText(this,
                "Directions will be added in Step 4",
                Toast.LENGTH_SHORT).show();
    }


    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}