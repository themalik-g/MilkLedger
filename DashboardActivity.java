package com.milkledger;

import android.content.Intent;
import android.os.Bundle;
import android.os.Environment;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import java.io.File;

public class DashboardActivity extends AppCompatActivity {
    private TextView tvSessionInfo, tvUser;
    private Button btnCreateSeller, btnRemoveSeller, btnSellersList,
                   btnDailyEntry, btnEditing, btnOldSellers,
                   btnMonthlyReport, btnCashPayment, btnCashReceived,
                   btnBackup, btnRestore, btnEndSession;
    private SessionManager sessionManager;
    private DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        sessionManager = new SessionManager(this);
        db = new DatabaseHelper(this);

        tvSessionInfo = findViewById(R.id.tvSessionInfo);
        tvUser = findViewById(R.id.tvUser);
        btnCreateSeller = findViewById(R.id.btnCreateSeller);
        btnRemoveSeller = findViewById(R.id.btnRemoveSeller);
        btnSellersList = findViewById(R.id.btnSellersList);
        btnDailyEntry = findViewById(R.id.btnDailyEntry);
        btnEditing = findViewById(R.id.btnEditing);
        btnOldSellers = findViewById(R.id.btnOldSellers);
        btnMonthlyReport = findViewById(R.id.btnMonthlyReport);
        btnCashPayment = findViewById(R.id.btnCashPayment);
        btnCashReceived = findViewById(R.id.btnCashReceived);
        btnBackup = findViewById(R.id.btnBackup);
        btnRestore = findViewById(R.id.btnRestore);
        btnEndSession = findViewById(R.id.btnEndSession);

        tvSessionInfo.setText("Session: " + sessionManager.getMonth() + " " + sessionManager.getYear());
        tvUser.setText("User: " + sessionManager.getCurrentUser());

        btnCreateSeller.setOnClickListener(v ->
            startActivity(new Intent(this, CreateSellerActivity.class)));
        btnRemoveSeller.setOnClickListener(v ->
            startActivity(new Intent(this, SellersListActivity.class)
                .putExtra("mode", "remove")));
        btnSellersList.setOnClickListener(v ->
            startActivity(new Intent(this, SellersListActivity.class)
                .putExtra("mode", "view")));
        btnDailyEntry.setOnClickListener(v ->
            startActivity(new Intent(this, DailyEntryActivity.class)));
        btnEditing.setOnClickListener(v ->
            startActivity(new Intent(this, EditingCorrectionActivity.class)));
        btnOldSellers.setOnClickListener(v ->
            startActivity(new Intent(this, OldSellersActivity.class)));
        btnMonthlyReport.setOnClickListener(v ->
            startActivity(new Intent(this, MonthlyReportActivity.class)));
        btnCashPayment.setOnClickListener(v ->
            startActivity(new Intent(this, CashPaymentActivity.class)));
        btnCashReceived.setOnClickListener(v ->
            startActivity(new Intent(this, CashReceivedActivity.class)));
        btnBackup.setOnClickListener(v -> backupDatabase());
        btnRestore.setOnClickListener(v -> restoreDatabase());
        btnEndSession.setOnClickListener(v -> showEndSessionDialog());
    }

    private void backupDatabase() {
        String backupPath = Environment.getExternalStorageDirectory() + "/Download/MilkLedger_Backup_" + 
            System.currentTimeMillis() + ".db";
        if (db.exportDatabase(backupPath)) {
            Toast.makeText(this, "Backup saved to: " + backupPath, Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(this, "Backup failed!", Toast.LENGTH_SHORT).show();
        }
    }

    private void restoreDatabase() {
        new AlertDialog.Builder(this)
            .setTitle("Restore Backup")
            .setMessage("This will replace all current data. Continue?")
            .setPositiveButton("Restore", (dialog, which) -> {
                String backupPath = Environment.getExternalStorageDirectory() + "/Download/MilkLedger_Backup.db";
                File file = new File(backupPath);
                if (!file.exists()) {
                    Toast.makeText(this, "No backup file found in Downloads!", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (db.importDatabase(backupPath)) {
                    Toast.makeText(this, "Backup restored! Restart app.", Toast.LENGTH_LONG).show();
                    finish();
                } else {
                    Toast.makeText(this, "Restore failed!", Toast.LENGTH_SHORT).show();
                }
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void showEndSessionDialog() {
        new AlertDialog.Builder(this)
            .setTitle("End Session?")
            .setMessage("Close " + sessionManager.getCurrentSession() +
                ". Generate monthly report first?")
            .setPositiveButton("Generate & End", (dialog, which) -> {
                Intent intent = new Intent(this, MonthlyReportActivity.class);
                intent.putExtra("end_session", true);
                startActivity(intent);
                db.endSession(sessionManager.getCurrentSession());
                sessionManager.endSession();
                Toast.makeText(this, "Session ended!", Toast.LENGTH_LONG).show();
                finish();
            })
            .setNegativeButton("Cancel", null)
            .show();
    }
}
