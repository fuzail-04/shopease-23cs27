package pk.edu.nfciet.shopease;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.tasks.CancellationTokenSource;

import java.util.Locale;

public class MapsActivity extends AppCompatActivity
        implements OnMapReadyCallback {

    private GoogleMap mMap;

    private LatLng selectedLocation;

    private TextView tvLocationInfo;
    private Button btnConfirmLocation;
    private Button btnCurrentLocation;

    private FusedLocationProviderClient fusedLocationClient;

    private CancellationTokenSource locationToken;

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(),
                    result -> {

                        if (hasLocationPermission()) {
                            getCurrentLocation();
                        } else {
                            Toast.makeText(this,
                                    "Location permission denied",
                                    Toast.LENGTH_SHORT).show();
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_maps);

        tvLocationInfo = findViewById(R.id.tvLocationInfo);

        btnConfirmLocation =
                findViewById(R.id.btnConfirmLocation);

        btnCurrentLocation =
                findViewById(R.id.btnCurrentLocation);

        btnConfirmLocation.setEnabled(false);
        btnCurrentLocation.setEnabled(false);

        fusedLocationClient =
                LocationServices.getFusedLocationProviderClient(this);

        SupportMapFragment mapFragment =
                (SupportMapFragment) getSupportFragmentManager()
                        .findFragmentById(R.id.map);

        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        } else {
            tvLocationInfo.setText("Map could not be initialized");
        }

        btnCurrentLocation.setOnClickListener(v ->
                getCurrentLocation());

        btnConfirmLocation.setOnClickListener(v -> {

            if (selectedLocation == null) {
                return;
            }

            Intent result = new Intent();

            result.putExtra(
                    "latitude", selectedLocation.latitude);

            result.putExtra(
                    "longitude", selectedLocation.longitude);

            setResult(RESULT_OK, result);

            finish();
        });
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {

        mMap = googleMap;

        mMap.setMapType(GoogleMap.MAP_TYPE_NORMAL);

        mMap.getUiSettings()
                .setZoomControlsEnabled(true);

        btnCurrentLocation.setEnabled(true);

        // Default camera position: Faisalabad
        LatLng faisalabad = new LatLng(
                31.4504, 73.1350);

        mMap.moveCamera(
                CameraUpdateFactory.newLatLngZoom(
                        faisalabad, 12f));

        // Restore previously selected delivery location
        if (getIntent().hasExtra("latitude") &&
                getIntent().hasExtra("longitude")) {

            double lat = getIntent()
                    .getDoubleExtra("latitude", 0);

            double lng = getIntent()
                    .getDoubleExtra("longitude", 0);

            selectLocation(new LatLng(lat, lng));
        }

        // Select a location by tapping the map
        mMap.setOnMapClickListener(this::selectLocation);
    }

    private void selectLocation(LatLng location) {

        if (mMap == null) {
            return;
        }

        selectedLocation = location;

        mMap.clear();

        mMap.addMarker(
                new MarkerOptions()
                        .position(location)
                        .title("Delivery Location"));

        mMap.animateCamera(
                CameraUpdateFactory.newLatLngZoom(
                        location, 16f));

        tvLocationInfo.setText(
                String.format(Locale.US,
                        "Latitude: %.5f\nLongitude: %.5f",
                        location.latitude,
                        location.longitude));

        btnConfirmLocation.setEnabled(true);
    }

    private boolean hasLocationPermission() {

        return ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED

                || ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void getCurrentLocation() {

        if (!hasLocationPermission()) {

            permissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });

            return;
        }

        if (locationToken != null) {
            locationToken.cancel();
        }

        locationToken = new CancellationTokenSource();

        try {

            fusedLocationClient.getCurrentLocation(
                            Priority.PRIORITY_HIGH_ACCURACY,
                            locationToken.getToken())

                    .addOnSuccessListener(this, location -> {

                        if (location != null) {

                            selectLocation(new LatLng(
                                    location.getLatitude(),
                                    location.getLongitude()));

                        } else {

                            Toast.makeText(this,
                                    "Location unavailable. Select manually.",
                                    Toast.LENGTH_LONG).show();
                        }
                    })

                    .addOnFailureListener(this, e ->
                            Toast.makeText(this,
                                    "Could not get current location",
                                    Toast.LENGTH_SHORT).show());

        } catch (SecurityException e) {

            Toast.makeText(this,
                    "Location permission required",
                    Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onDestroy() {

        if (locationToken != null) {
            locationToken.cancel();
        }

        super.onDestroy();
    }
}