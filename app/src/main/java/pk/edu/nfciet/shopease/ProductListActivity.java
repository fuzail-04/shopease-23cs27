package pk.edu.nfciet.shopease;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import android.Manifest;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.firebase.auth.FirebaseAuth;

public class ProductListActivity extends AppCompatActivity {
    private final ActivityResultLauncher<String> askNotify =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    granted -> {
                        // Ordering works even if permission is denied.
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            goToLogin();
            return;
        }

        setContentView(R.layout.activity_product_list);

        setSupportActionBar(findViewById(R.id.toolbar));

        BottomNavigationView nav = findViewById(R.id.bottomNav);

        nav.setOnItemSelectedListener(item -> {

            if (item.getItemId() == R.id.nav_profile) {
                show(new ProfileFragment());
            } else {
                show(new HomeFragment());
            }

            return true;
        });

        if (savedInstanceState == null) {
            show(new HomeFragment());
        }
        OrderNotifier.createChannel(this);

        SharedPreferences prefs =
                getSharedPreferences("settings", MODE_PRIVATE);

        if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED &&
                !prefs.getBoolean("notification_asked", false)) {

            prefs.edit()
                    .putBoolean("notification_asked", true)
                    .apply();

            askNotify.launch(
                    Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    private void show(Fragment fragment) {

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.container, fragment)
                .commit();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {

        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {

        if (item.getItemId() == R.id.action_cart) {

            startActivity(new Intent(this, CartActivity.class));
            return true;

        } else if (item.getItemId() == R.id.action_logout) {

            FirebaseAuth.getInstance().signOut();
            goToLogin();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    private void goToLogin() {

        Intent intent = new Intent(this, LoginActivity.class);

        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK |
                Intent.FLAG_ACTIVITY_CLEAR_TASK);

        startActivity(intent);
    }
}