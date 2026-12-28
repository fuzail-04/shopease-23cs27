
package pk.edu.nfciet.shopease;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.RadioGroup;
import android.view.View;
import android.content.Intent;

import android.content.Intent;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import com.google.firebase.firestore.GeoPoint;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CheckoutActivity extends AppCompatActivity {

    private EditText etName, etPhone, etCity, etAddress;
    private Button btnPlace;
    private ProgressBar progress;

    private PickupPoint chosen;
    private RadioGroup rgDelivery;
    private View addressBox, pickupBox;

    private Double deliveryLatitude = null;
    private Double deliveryLongitude = null;

    private TextView tvSelectedLocation;

    private final FirebaseFirestore db =
            FirebaseFirestore.getInstance();

    private CollectionReference cartRef;
    private List<DocumentSnapshot> cartDocs = new ArrayList<>();

    private long subtotal, delivery;


    @Override
    protected void onCreate(Bundle savedInstanceState) {


        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_checkout);

        Button btnSelectLocation =
                findViewById(R.id.btnSelectLocation);

        tvSelectedLocation =
                findViewById(R.id.tvSelectedLocation);

        if (savedInstanceState != null &&
                savedInstanceState.containsKey("latitude")) {

            deliveryLatitude =
                    savedInstanceState.getDouble("latitude");

            deliveryLongitude =
                    savedInstanceState.getDouble("longitude");

            tvSelectedLocation.setText(
                    "Delivery location selected");
        }

        btnSelectLocation.setOnClickListener(v -> {

            Intent intent = new Intent(
                    CheckoutActivity.this,
                    MapsActivity.class);

            if (deliveryLatitude != null &&
                    deliveryLongitude != null) {

                intent.putExtra("latitude", deliveryLatitude);
                intent.putExtra("longitude", deliveryLongitude);
            }

            mapLauncher.launch(intent);
        });

        rgDelivery = findViewById(R.id.rgDelivery);
        addressBox = findViewById(R.id.addressBox);
        pickupBox = findViewById(R.id.pickupBox);

        rgDelivery.setOnCheckedChangeListener((group, id) -> {

            boolean pickup = id == R.id.rbPickup;

            addressBox.setVisibility(
                    pickup ? View.GONE : View.VISIBLE);

            pickupBox.setVisibility(
                    pickup ? View.VISIBLE : View.GONE);
        });

        findViewById(R.id.btnChoosePickup)
                .setOnClickListener(v ->
                        startActivity(new Intent(
                                this, PickupActivity.class)));

        setSupportActionBar(findViewById(R.id.toolbar));
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);

        etName = findViewById(R.id.etName);
        etPhone = findViewById(R.id.etPhone);
        etCity = findViewById(R.id.etCity);
        etAddress = findViewById(R.id.etAddress);
        btnPlace = findViewById(R.id.btnPlaceOrder);
        progress = findViewById(R.id.progress);

        btnPlace.setEnabled(false);

        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) {
            finish();
            return;
        }

        cartRef = db.collection("carts")
                .document(uid)
                .collection("items");

        cartRef.get()
                .addOnSuccessListener(snap -> {
                    cartDocs = snap.getDocuments();
                    subtotal = 0;

                    for (DocumentSnapshot d : cartDocs) {
                        Long price = d.getLong("price");
                        Long quantity = d.getLong("quantity");

                        if (price != null && quantity != null) {
                            subtotal += price * quantity;
                        }
                    }

                    delivery = (subtotal == 0 || subtotal >= 5000)
                            ? 0 : 200;

                    ((TextView) findViewById(R.id.tvSummary))
                            .setText(cartDocs.size()
                                    + " items · Total: Rs "
                                    + (subtotal + delivery));

                    btnPlace.setEnabled(!cartDocs.isEmpty());
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this,
                                "Could not load cart",
                                Toast.LENGTH_LONG).show());

        btnPlace.setOnClickListener(v -> placeOrder());
    }

    @Override
    protected void onSaveInstanceState(
            @NonNull Bundle outState) {

        super.onSaveInstanceState(outState);

        if (deliveryLatitude != null &&
                deliveryLongitude != null) {

            outState.putDouble("latitude", deliveryLatitude);
            outState.putDouble("longitude", deliveryLongitude);
        }
    }

    private final ActivityResultLauncher<Intent> mapLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {

                        if (result.getResultCode() == RESULT_OK
                                && result.getData() != null) {

                            Intent data = result.getData();

                            if (!data.hasExtra("latitude")
                                    || !data.hasExtra("longitude")) {
                                return;
                            }

                            deliveryLatitude =
                                    data.getDoubleExtra("latitude", 0);

                            deliveryLongitude =
                                    data.getDoubleExtra("longitude", 0);

                            tvSelectedLocation.setText(
                                    "Delivery location selected");
                        }
                    });


    private void placeOrder() {
        if (rgDelivery.getCheckedRadioButtonId() == R.id.rbPickup) {

            Toast.makeText(this,
                    "Pickup checkout is not ready yet",
                    Toast.LENGTH_SHORT).show();

            return;
        }
        if (deliveryLatitude == null ||
                deliveryLongitude == null) {

            Toast.makeText(this,
                    "Please select your delivery location",
                    Toast.LENGTH_SHORT).show();

            return;
        }
        String name = etName.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String city = etCity.getText().toString().trim();
        String address = etAddress.getText().toString().trim();

        if (name.isEmpty()) {
            etName.setError("Enter your name");
            return;
        }

        if (!phone.matches("03\\d{9}")) {
            etPhone.setError("11 digits starting with 03");
            return;
        }

        if (city.isEmpty()) {
            etCity.setError("Enter your city");
            return;
        }

        if (address.isEmpty()) {
            etAddress.setError("Enter your address");
            return;
        }

        if (cartDocs.isEmpty()) {
            Toast.makeText(this,
                    "Your cart is empty",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        List<Map<String, Object>> items = new ArrayList<>();

        for (DocumentSnapshot d : cartDocs) {
            Map<String, Object> it = new HashMap<>();
            it.put("productId", d.getId());
            it.put("title", d.getString("title"));
            it.put("price", d.getLong("price"));
            it.put("quantity", d.getLong("quantity"));
            items.add(it);
        }

        Map<String, Object> addr = new HashMap<>();
        addr.put("name", name);
        addr.put("phone", phone);
        addr.put("city", city);
        addr.put("street", address);

        Map<String, Object> order = new HashMap<>();

        order.put("userId",
                FirebaseAuth.getInstance().getUid());
        order.put("items", items);
        order.put("subtotal", subtotal);
        order.put("deliveryFee", delivery);
        order.put("total", subtotal + delivery);
        order.put("address", addr);
        order.put("paymentMethod", "COD");
        order.put("status", "placed");
        order.put("latitude", deliveryLatitude);

        order.put("longitude", deliveryLongitude);
        order.put("createdAt",
                FieldValue.serverTimestamp());

        btnPlace.setEnabled(false);
        progress.setVisibility(View.VISIBLE);

        WriteBatch batch = db.batch();

        DocumentReference orderRef =
                db.collection("orders").document();

        batch.set(orderRef, order);

        for (DocumentSnapshot d : cartDocs) {
            batch.delete(d.getReference());
        }

        batch.commit()
                .addOnSuccessListener(v -> {
                    OrderNotifier.show(
                            getApplicationContext(),
                            orderRef.getId());

                    Toast.makeText(this,
                            "Order placed! ID: " + orderRef.getId(),
                            Toast.LENGTH_LONG).show();

                    Intent i = new Intent(
                            this, ProductListActivity.class);

                    i.setFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK |
                                    Intent.FLAG_ACTIVITY_CLEAR_TASK);

                    startActivity(i);
                })
                .addOnFailureListener(e -> {
                    btnPlace.setEnabled(true);
                    progress.setVisibility(View.GONE);

                    Toast.makeText(this,
                            e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }


    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}