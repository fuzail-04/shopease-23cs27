package pk.edu.nfciet.shopease;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

public class OrderNotifier {

    private static final String CHANNEL_ID = "orders";

    public static void createChannel(Context context) {

        if (Build.VERSION.SDK_INT >= 26) {

            NotificationChannel channel =
                    new NotificationChannel(
                            CHANNEL_ID,
                            "Orders",
                            NotificationManager.IMPORTANCE_DEFAULT);

            channel.setDescription(
                    "Updates about your orders");

            NotificationManager manager =
                    context.getSystemService(
                            NotificationManager.class);

            manager.createNotificationChannel(channel);
        }
    }

    public static void show(Context context, String orderId) {

        createChannel(context);

        if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {

            return;
        }

        Intent intent = new Intent(
                context,
                ProductListActivity.class);

        PendingIntent pendingIntent =
                PendingIntent.getActivity(
                        context,
                        0,
                        intent,
                        PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(
                        context, CHANNEL_ID)

                        .setSmallIcon(
                                R.drawable.ic_shopping_cart)

                        .setContentTitle("Order placed")

                        .setContentText("Delivery in 3–5 days.")

                        .setStyle(
                                new NotificationCompat.BigTextStyle()
                                        .bigText("Order " + orderId
                                                + ": delivery in 3–5 days."))

                        .setContentIntent(pendingIntent)

                        .setAutoCancel(true);

        NotificationManagerCompat.from(context)
                .notify(1001, builder.build());
    }
}