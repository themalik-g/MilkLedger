package com.milkledger;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import java.util.Calendar;
import java.util.List;

public class SessionSetupActivity extends AppCompatActivity {
    private Spinner spinnerMonth;
    private EditText etYear;
    private Button btnStartSession, btnContinueSession;
    private SessionManager sessionManager;
    private DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_session_setup);

        spinnerMonth = findViewById(R.id.spinnerMonth);
        etYear = findViewById(R.id.etYear);
        btnStartSession = findViewById(R.id.btnStartSession);
        btnContinueSession = findViewById(R.id.btnContinueSession);
        sessionManager = new SessionManager(this);
        db = new DatabaseHelper(this);

        String[] months = {"January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"};
        ArrayAdapter<String> monthAdapter = new ArrayAdapter<>(this,
            android.R.layout.simple_spinner_item, months);
        monthAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerMonth.setAdapter(monthAdapter);

        etYear.setText(String.valueOf(Calendar.getInstance().get(Calendar.YEAR)));

        btnStartSession.setOnClickListener(v -> startNewSession());
        btnContinueSession.setOnClickListener(v -> continueSession());

        if (sessionManager.isSessionActive()) {
            goToDashboard();
        }
    }

    private void startNewSession() {
        String month = spinnerMonth.getSelectedItem().toString();
        String yearStr = etYear.getText().toString().trim();

        if (yearStr.isEmpty()) {
            etYear.setError("Enter year!");
            return;
        }

        int year = Integer.parseInt(yearStr);
        if (year < 2006 || year > 2100) {
            Toast.makeText(this, "Year must be between 2006-2100", Toast.LENGTH_SHORT).show();
            return;
        }

        String sessionName = month + "_" + year;

        List<DatabaseHelper.Session> sessions = db.getAllSessions();
        for (DatabaseHelper.Session s : sessions) {
            if (s.sessionName.equals(sessionName) && "COMPLETED".equals(s.status)) {
                Toast.makeText(this, "This session is already completed!",
                    Toast.LENGTH_LONG).show();
                return;
            }
        }

        sessionManager.createSession(month, year);
        db.startSession(sessionName, month, year);

        if (sessions.size() > 0) {
            new AlertDialog.Builder(this)
                .setTitle("Copy Sellers?")
                .setMessage("Copy all sellers from previous session?")
                .setPositiveButton("Yes", (dialog, which) -> {
                    DatabaseHelper.Session prevSession = sessions.get(0);
                    db.copySellersFromSession(prevSession.sessionName, sessionName);
                    Toast.makeText(this, "Sellers copied!", Toast.LENGTH_SHORT).show();
                    goToDashboard();
                })
                .setNegativeButton("No", (dialog, which) -> goToDashboard())
                .show();
        } else {
            goToDashboard();
        }
    }

    private void continueSession() {
        if (sessionManager.isSessionActive()) {
            goToDashboard();
        } else {
            Toast.makeText(this, "No active session!", Toast.LENGTH_SHORT).show();
        }
    }

    private void goToDashboard() {
        startActivity(new Intent(this, DashboardActivity.class));
        finish();
    }
}
