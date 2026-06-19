package com.milkledger;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class DailyEntryActivity extends AppCompatActivity {
    private TextView tvDate, tvSellerName, tvProgress, tvSellerNumber;
    private EditText etLiters;
    private Button btnSaveNext, btnSkip, btnViewList;
    private DatabaseHelper db;
    private SessionManager sessionManager;
    private List<Seller> sellers;
    private int currentIndex = 0;
    private String selectedDate;
    private boolean isEditMode = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_daily_entry);

        tvDate = findViewById(R.id.tvDate);
        tvSellerName = findViewById(R.id.tvSellerName);
        tvSellerNumber = findViewById(R.id.tvSellerNumber);
        tvProgress = findViewById(R.id.tvProgress);
        etLiters = findViewById(R.id.etLiters);
        btnSaveNext = findViewById(R.id.btnSaveNext);
        btnSkip = findViewById(R.id.btnSkip);
        btnViewList = findViewById(R.id.btnViewList);
        db = new DatabaseHelper(this);
        sessionManager = new SessionManager(this);

        selectedDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            .format(Calendar.getInstance().getTime());
        tvDate.setText("Date: " + selectedDate);

        tvDate.setOnClickListener(v -> showDatePicker());
        btnSaveNext.setOnClickListener(v -> saveAndNext());
        btnSkip.setOnClickListener(v -> skipSeller());
        btnViewList.setOnClickListener(v -> showDailyList());

        checkExistingEntries();
    }

    private void checkExistingEntries() {
        if (db.hasEntryForDate(sessionManager.getCurrentSession(), selectedDate)) {
            new AlertDialog.Builder(this)
                .setTitle("Entries Already Exist!")
                .setMessage("Data for " + selectedDate + " exists. Edit or Overwrite?")
                .setPositiveButton("Edit", (dialog, which) -> {
                    isEditMode = true;
                    loadSellers();
                })
                .setNegativeButton("Overwrite", (dialog, which) -> {
                    db.deleteEntriesForDate(sessionManager.getCurrentSession(), selectedDate);
                    loadSellers();
                })
                .setNeutralButton("Cancel", (dialog, which) -> finish())
                .show();
        } else {
            loadSellers();
        }
    }

    private void loadSellers() {
        sellers = db.getAllSellers(sessionManager.getCurrentSession());
        if (sellers.isEmpty()) {
            Toast.makeText(this, "No sellers found! Add first.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        currentIndex = 0;
        showCurrentSeller();
    }

    private void showCurrentSeller() {
        if (currentIndex >= sellers.size()) {
            showDailyList();
            return;
        }

        Seller seller = sellers.get(currentIndex);
        tvSellerName.setText(seller.getName());
        tvSellerNumber.setText("(" + seller.getSellerNumber() + ")");
        tvProgress.setText((currentIndex + 1) + " / " + sellers.size());

        if (isEditMode) {
            List<DatabaseHelper.Entry> entries = db.getEntriesByDate(
                sessionManager.getCurrentSession(), selectedDate);
            etLiters.setText("");
            for (DatabaseHelper.Entry e : entries) {
                if (e.sellerId == seller.getId()) {
                    etLiters.setText(String.valueOf(e.liters));
                    break;
                }
            }
        } else {
            double lastLiters = db.getLastDayLiters(seller.getId(), 
                sessionManager.getCurrentSession(), selectedDate);
            if (lastLiters > 0) {
                etLiters.setText(String.valueOf(lastLiters));
            } else {
                etLiters.setText("");
            }
        }

        etLiters.requestFocus();
        etLiters.selectAll();
    }

    private void saveAndNext() {
        String input = etLiters.getText().toString().trim();

        if (!input.isEmpty() && !input.matches("^\d+\.?\d*$")) {
            etLiters.setError("Enter valid number!");
            etLiters.setText("");
            etLiters.requestFocus();
            Toast.makeText(this, "Invalid! Digits only.", Toast.LENGTH_SHORT).show();
            return;
        }

        Seller seller = sellers.get(currentIndex);
        double liters = input.isEmpty() ? 0 : Double.parseDouble(input);

        if (isEditMode) {
            List<DatabaseHelper.Entry> entries = db.getEntriesByDate(
                sessionManager.getCurrentSession(), selectedDate);
            boolean updated = false;
            for (DatabaseHelper.Entry e : entries) {
                if (e.sellerId == seller.getId()) {
                    if (liters > 0) {
                        db.updateEntry(e.id, liters, seller.getPricePerLiter());
                    } else {
                        db.deleteEntry(e.id);
                    }
                    updated = true;
                    break;
                }
            }
            if (!updated && liters > 0) {
                db.addEntry(seller.getId(), sessionManager.getCurrentSession(),
                    selectedDate, liters, seller.getPricePerLiter());
            }
        } else {
            if (liters > 0) {
                db.addEntry(seller.getId(), sessionManager.getCurrentSession(),
                    selectedDate, liters, seller.getPricePerLiter());
            }
        }

        currentIndex++;
        showCurrentSeller();
    }

    private void skipSeller() {
        currentIndex++;
        showCurrentSeller();
    }

    private void showDatePicker() {
        Calendar cal = Calendar.getInstance();
        new DatePickerDialog(this, (view, y, m, d) -> {
            selectedDate = String.format(Locale.getDefault(), "%04d-%02d-%02d", y, m+1, d);
            tvDate.setText("Date: " + selectedDate);
            checkExistingEntries();
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH),
           cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void showDailyList() {
        List<DatabaseHelper.Entry> entries = db.getEntriesByDate(
            sessionManager.getCurrentSession(), selectedDate);

        StringBuilder sb = new StringBuilder();
        sb.append("=== DAILY REPORT: ").append(selectedDate).append(" ===\n\n");

        double totalLiters = 0;
        double totalAmount = 0;

        for (DatabaseHelper.Entry e : entries) {
            sb.append(e.sellerNumber).append(" - ").append(e.sellerName).append("\n");
            sb.append("  Milk: ").append(e.liters).append(" L\n");
            sb.append("  Amount: ").append(String.format("%.2f", e.amount)).append("\n\n");
            totalLiters += e.liters;
            totalAmount += e.amount;
        }

        sb.append("----------------------------\n");
        sb.append("TOTAL MILK: ").append(String.format("%.2f", totalLiters)).append(" L\n");
        sb.append("TOTAL AMOUNT: ").append(String.format("%.2f", totalAmount)).append("\n");

        saveDailyReportToFile(sb.toString());

        new AlertDialog.Builder(this)
            .setTitle("Daily Report - " + selectedDate)
            .setMessage(sb.toString())
            .setPositiveButton("OK", (dialog, which) -> finish())
            .setNeutralButton("Share", (dialog, which) -> {
                android.content.Intent shareIntent = new android.content.Intent();
                shareIntent.setAction(android.content.Intent.ACTION_SEND);
                shareIntent.setType("text/plain");
                shareIntent.putExtra(android.content.Intent.EXTRA_TEXT, sb.toString());
                startActivity(android.content.Intent.createChooser(shareIntent, "Share"));
            })
            .show();
    }

    private void saveDailyReportToFile(String content) {
        try {
            String fileName = selectedDate.replace("-", "_") + "_dailyreport.txt";
            java.io.FileOutputStream fos = openFileOutput(fileName, MODE_PRIVATE);
            fos.write(content.getBytes());
            fos.close();
            Toast.makeText(this, "Saved: " + fileName, Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
