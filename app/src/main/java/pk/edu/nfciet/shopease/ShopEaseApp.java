package pk.edu.nfciet.shopease;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;

public class ShopEaseApp extends Application {

    @Override
    public void onCreate() {

        super.onCreate();

        boolean darkMode = getSharedPreferences(
                "settings", MODE_PRIVATE)
                .getBoolean("dark_mode", false);

        if (darkMode) {

            AppCompatDelegate.setDefaultNightMode(
                    AppCompatDelegate.MODE_NIGHT_YES);

        } else {

            AppCompatDelegate.setDefaultNightMode(
                    AppCompatDelegate.MODE_NIGHT_NO);
        }
    }
}