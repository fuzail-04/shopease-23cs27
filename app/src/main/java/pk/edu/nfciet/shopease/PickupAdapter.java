package pk.edu.nfciet.shopease;

import android.content.res.Configuration;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.Locale;

public class PickupAdapter
        extends RecyclerView.Adapter<PickupAdapter.Holder> {

    public interface OnPoint {
        void on(PickupPoint p);
    }

    private final List<PickupPoint> points;
    private final OnPoint onPick;
    private final OnPoint onDirections;

    public PickupAdapter(List<PickupPoint> points,
                         OnPoint onPick,
                         OnPoint onDirections) {

        this.points = points;
        this.onPick = onPick;
        this.onDirections = onDirections;
    }

    static class Holder extends RecyclerView.ViewHolder {

        TextView name, address, distance;
        Button directions;

        Holder(View v) {
            super(v);

            name = v.findViewById(R.id.tvName);
            address = v.findViewById(R.id.tvAddress);
            distance = v.findViewById(R.id.tvDistance);
            directions = v.findViewById(R.id.btnDirections);
        }
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_pickup, parent, false);

        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull Holder h, int position) {

        PickupPoint p = points.get(position);

        h.name.setText(p.name);
        h.address.setText(p.address);

        h.distance.setText(p.distance >= 0
                ? String.format(Locale.US, "%.1f km",
                p.distance / 1000f)
                : "");

        boolean dark = (h.itemView.getResources()
                .getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;

        h.itemView.setBackgroundColor(
                p.distance >= 0 && position == 0
                        ? (dark ? 0xFF4A3A20 : 0xFFFFF1D6)
                        : 0x00000000);

        h.itemView.setOnClickListener(v -> onPick.on(p));

        h.directions.setOnClickListener(v ->
                onDirections.on(p));
    }

    @Override
    public int getItemCount() {
        return points.size();
    }
}