package pk.edu.nfciet.shopease;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.EditText;
import android.text.Editable;
import android.text.TextWatcher;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HomeFragment extends Fragment {

    private ProductAdapter adapter;
    private ProgressBar progress;
    private TextView tvMessage;
    private EditText etSearch;

    private List<Product> allProducts = new ArrayList<>();
    private boolean productsLoaded = false;

    public HomeFragment() {
        super(R.layout.fragment_home);
    }

    @Override
    public void onViewCreated(@NonNull View view,
                              @Nullable Bundle savedInstanceState) {

        super.onViewCreated(view, savedInstanceState);

        etSearch = view.findViewById(R.id.etSearch);
        progress = view.findViewById(R.id.progress);
        tvMessage = view.findViewById(R.id.tvMessage);

        RecyclerView rv = view.findViewById(R.id.rvProducts);

        rv.setLayoutManager(
                new GridLayoutManager(requireContext(), 2));

        adapter = new ProductAdapter(p -> {

            Intent intent = new Intent(
                    requireContext(),
                    ProductDetailActivity.class);

            intent.putExtra("productId", p.id);
            startActivity(intent);
        });

        rv.setAdapter(adapter);

        // Search bar listener
        etSearch.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {

                filterProducts(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        loadProducts();
    }

    // Load products from Firebase
    private void loadProducts() {

        View currentView = getView();

        productsLoaded = false;

        progress.setVisibility(View.VISIBLE);
        tvMessage.setVisibility(View.GONE);
        tvMessage.setOnClickListener(null);

        FirebaseFirestore.getInstance()
                .collection("products")
                .get()

                .addOnSuccessListener(snap -> {

                    if (!isAdded() || getView() != currentView) {
                        return;
                    }

                    progress.setVisibility(View.GONE);

                    allProducts = snap.toObjects(Product.class);
                    productsLoaded = true;

                    filterProducts(etSearch.getText().toString());

                    if (allProducts.isEmpty()) {
                        showMessage("No products yet.");
                    }
                })

                .addOnFailureListener(e -> {

                    if (!isAdded() || getView() != currentView) {
                        return;
                    }

                    progress.setVisibility(View.GONE);

                    showMessage(
                            "Could not load products. Tap to retry.");

                    tvMessage.setOnClickListener(
                            v -> loadProducts());
                });
    }

    // Filter products using search bar
    private void filterProducts(String query) {

        if (!productsLoaded) {
            return;
        }

        List<Product> filteredList = new ArrayList<>();

        String search = query.trim().toLowerCase(Locale.ROOT);

        for (Product product : allProducts) {

            if (search.isEmpty() ||
                    (product.title != null &&
                            product.title.toLowerCase(Locale.ROOT)
                                    .contains(search))) {

                filteredList.add(product);
            }
        }

        adapter.setItems(filteredList);

        tvMessage.setOnClickListener(null);

        if (filteredList.isEmpty()) {

            showMessage("No products found");

        } else {

            tvMessage.setVisibility(View.GONE);
        }
    }

    // Display message
    private void showMessage(String message) {

        tvMessage.setText(message);
        tvMessage.setVisibility(View.VISIBLE);
    }
}