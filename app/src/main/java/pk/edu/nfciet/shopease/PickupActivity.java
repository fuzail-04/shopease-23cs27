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

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class PickupActivity extends AppCompatActivity {

    private final List<PickupPoint> points =
            new ArrayList<>();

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

                showMarkers();
            });
        }
    }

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