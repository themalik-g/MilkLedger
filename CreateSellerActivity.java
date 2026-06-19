package com.milkledger;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class CreateSellerActivity extends AppCompatActivity {
    private TextView tvSellerNumber;
    private EditText etName, etPhone, etRemarks, etPrice;
    private Button btnSave;
    private DatabaseHelper db;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_seller);

        tvSellerNumber = findViewById(R.id.tvSellerNumber);
        etName = findViewById(R.id.etName);
        etPhone = findViewById(R.id.etPhone);
        etRemarks = findViewById(R.id.etRemarks);
        etPrice = findViewById(R.id.etPrice);
        btnSave = findViewById(R.id.btnSave);
        db = new DatabaseHelper(this);
        sessionManager = new SessionManager(this);

        String sellerNumber = db.generateSellerNumber();
        tvSellerNumber.setText("Seller Number: " + sellerNumber);

        btnSave.setOnClickListener(v -> saveSeller(sellerNumber));
    }

    private void saveSeller(String sellerNumber) {
        String name = etName.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String remarks = etRemarks.getText().toString().trim();
        String priceStr = etPrice.getText().toString().trim();

        if (name.isEmpty()) {
            etName.setError("Name is required!");
            return;
        }

        double price = priceStr.isEmpty() ? 0 : Double.parseDouble(priceStr);

        long id = db.addSeller(sellerNumber, name, phone, remarks, price,
            sessionManager.getCurrentSession());

        if (id > 0) {
            Toast.makeText(this, "Seller " + sellerNumber + " added!", Toast.LENGTH_SHORT).show();
            finish();
        }
    }
}
