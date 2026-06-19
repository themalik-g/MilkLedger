package com.milkledger;

import android.os.Bundle;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import java.util.List;

public class OldSellersActivity extends AppCompatActivity {
    private ListView lvOldSellers;
    private Button btnBack;
    private TextView tvEmpty;
    private DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_old_sellers);

        lvOldSellers = findViewById(R.id.lvOldSellers);
        btnBack = findViewById(R.id.btnBack);
        tvEmpty = findViewById(R.id.tvEmpty);
        db = new DatabaseHelper(this);

        btnBack.setOnClickListener(v -> finish());
        loadOldSellers();
    }

    private void loadOldSellers() {
        List<OldSeller> oldSellers = db.getOldSellers();

        if (oldSellers.isEmpty()) {
            tvEmpty.setVisibility(android.view.View.VISIBLE);
            lvOldSellers.setVisibility(android.view.View.GONE);
        } else {
            tvEmpty.setVisibility(android.view.View.GONE);
            lvOldSellers.setVisibility(android.view.View.VISIBLE);

            OldSellerAdapter adapter = new OldSellerAdapter(this, oldSellers,
                new OldSellerAdapter.ReactivateListener() {
                    @Override
                    public void onReactivate(int oldSellerId) {
                        showReactivateDialog(oldSellerId);
                    }
                });
            lvOldSellers.setAdapter(adapter);
        }
    }

    private void showReactivateDialog(int oldSellerId) {
        OldSeller seller = db.getOldSeller(oldSellerId);
        new AlertDialog.Builder(this)
            .setTitle("Reactivate " + seller.getName() + "?")
            .setMessage("Seller Number: " + seller.getSellerNumber() + 
                "\nBalance: " + String.format("%.2f", seller.getFinalBalance()) +
                "\n\nThis will restore the seller to active list.")
            .setPositiveButton("Reactivate", (dialog, which) -> {
                db.reactivateSeller(oldSellerId);
                Toast.makeText(this, "Seller reactivated!", Toast.LENGTH_SHORT).show();
                loadOldSellers();
            })
            .setNegativeButton("Cancel", null)
            .show();
    }
}
