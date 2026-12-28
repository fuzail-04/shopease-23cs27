package pk.edu.nfciet.shopease;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.Exclude;

public class PickupPoint {

    @DocumentId
    public String id;

    public String name;
    public String address;

    public double lat;
    public double lng;

    @Exclude
    public float distance = -1;

    public PickupPoint() {
    }
}