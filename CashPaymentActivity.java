package com.milkledger;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class CashPaymentActivity extends AppCompatActivity {
    private TextView tvDate;
    private LinearLayout container;
    private Button btnSaveAll;
    private DatabaseHelper db;
    private SessionManager sessionManager;
    private String selectedDate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cash_payment);

        tvDate = findViewById(R.id.tvDate);
        container = findViewById(R.id.container);
        btnSaveAll = findViewById(R.id.btnSaveAll);
        db = new DatabaseHelper(this);
        sessionManager = new SessionManager(this);

        selectedDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            .format(Calendar.getInstance().getTime());
        tvDate.setText("Date: " + selectedDate);
        tvDate.setOnClickListener(v -> showDatePicker());

        btnSaveAll.setOnClickListener(v -> saveAllPayments());
        loadSellers();
    }

    private void loadSellers() {
        container.removeAllViews();
        List<Seller> sellers = db.getAllSellers(sessionManager.getCurrentSession());

        for (Seller s : sellers) {
            View row = LayoutInflater.from(this).inflate(R.layout.item_cash_entry, container, false);
            TextView tvName = row.findViewById(R.id.tvSellerName);
            EditText etAmount = row.findViewById(R.id.etCashAmount);
            EditText etNotes = row.findViewById(R.id.etNotes);

            tvName.setText(s.getSellerNumber() + " - " + s.getName());
            etAmount.setTag(s.getId());
            etNotes.setTag("notes_" + s.getId());

            container.addView(row);
        }
    }

    private void saveAllPayments() {
        int saved = 0;
        for (int i = 0; i < container.getChildCount(); i++) {
            View row = container.getChildAt(i);
            EditText etAmount = row.findViewById(R.id.etCashAmount);
            EditText etNotes = row.findViewById(R.id.etNotes);

            String amountStr = etAmount.getText().toString().trim();
            if (!amountStr.isEmpty()) {
                int sellerId = (int) etAmount.getTag();
                double amount = Double.parseDouble(amountStr);
                String notes = etNotes.getText().toString().trim();

                db.addCashPayment(sellerId, sessionManager.getCurrentSession(),
                    selectedDate, amount, notes);
                saved++;
            }
        }
        Toast.makeText(this, saved + " payments saved!", Toast.LENGTH_SHORT).show();
        finish();
    }

    private void showDatePicker() {
        Calendar cal = Calendar.getInstance();
        new DatePickerDialog(this, (view, y, m, d) -> {
            selectedDate = String.format(Locale.getDefault(), "%04d-%02d-%02d", y, m+1, d);
            tvDate.setText("Date: " + selectedDate);
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH),
           cal.get(Calendar.DAY_OF_MONTH)).show();
    }
}
