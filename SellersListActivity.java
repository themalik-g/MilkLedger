package com.milkledger;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import java.util.List;

public class SellersListActivity extends AppCompatActivity {
    private ListView lvSellers;
    private Button btnBack;
    private DatabaseHelper db;
    private SessionManager sessionManager;
    private String mode;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sellers_list);

        lvSellers = findViewById(R.id.lvSellers);
        btnBack = findViewById(R.id.btnBack);
        db = new DatabaseHelper(this);
        sessionManager = new SessionManager(this);
        mode = getIntent().getStringExtra("mode");

        btnBack.setOnClickListener(v -> finish());
        loadSellers();
    }

    private void loadSellers() {
        List<Seller> sellers = db.getAllSellers(sessionManager.getCurrentSession());
        SellerAdapter adapter = new SellerAdapter(this, sellers, mode,
            new SellerAdapter.SellerActionListener() {
                @Override
                public void onViewReport(int sellerId) {
                    Intent intent = new Intent(SellersListActivity.this,
                        MonthlyReportActivity.class);
                    intent.putExtra("seller_id", sellerId);
                    startActivity(intent);
                }

                @Override
                public void onRemove(int sellerId) {
                    showRemoveDialog(sellerId);
                }

                @Override
                public void onEditPrice(int sellerId, double currentPrice) {
                    showEditPriceDialog(sellerId, currentPrice);
                }
            });
        lvSellers.setAdapter(adapter);
    }

    private void showRemoveDialog(int sellerId) {
        Seller seller = db.getSeller(sellerId);
        double totalLiters = db.getTotalLiters(sellerId, sessionManager.getCurrentSession());
        double totalCashPaid = db.getTotalCashPayments(sellerId, sessionManager.getCurrentSession());
        double totalCashReceived = db.getTotalCashReceived(sellerId, sessionManager.getCurrentSession());
        double balance = (totalLiters * seller.getPricePerLiter()) - totalCashPaid + totalCashReceived;

        String message;
        if (Math.abs(balance) < 0.01) {
            message = "Seller has ZERO balance. This will PERMANENTLY DELETE all data.";
        } else {
            message = "Balance: " + String.format("%.2f", balance) +
                "\nWill be moved to OLD SELLERS with data retained.";
        }

        new AlertDialog.Builder(this)
            .setTitle("Remove " + seller.getName() + "?")
            .setMessage(message)
            .setPositiveButton("Remove", (dialog, which) -> {
                if (Math.abs(balance) < 0.01) {
                    db.permanentlyDeleteSeller(sellerId);
                    Toast.makeText(this, "Deleted permanently", Toast.LENGTH_SHORT).show();
                } else {
                    db.removeSeller(sellerId, sessionManager.getCurrentSession());
                    Toast.makeText(this, "Moved to Old Sellers", Toast.LENGTH_SHORT).show();
                }
                loadSellers();
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void showEditPriceDialog(int sellerId, double currentPrice) {
        final EditText input = new EditText(this);
        input.setText(String.valueOf(currentPrice));
        input.setInputType(android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);

        new AlertDialog.Builder(this)
            .setTitle("Update Price Per Liter")
            .setView(input)
            .setPositiveButton("Update", (dialog, which) -> {
                double newPrice = Double.parseDouble(input.getText().toString());
                db.updateSellerPrice(sellerId, newPrice);
                Toast.makeText(this, "Price updated!", Toast.LENGTH_SHORT).show();
                loadSellers();
            })
            .setNegativeButton("Cancel", null)
            .show();
    }
}
