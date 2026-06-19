package com.milkledger;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class EditingCorrectionActivity extends AppCompatActivity {
    private TextView tvDate;
    private ListView lvEntries;
    private Button btnLoad, btnBack;
    private DatabaseHelper db;
    private SessionManager sessionManager;
    private String selectedDate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_editing_correction);

        tvDate = findViewById(R.id.tvDate);
        lvEntries = findViewById(R.id.lvEntries);
        btnLoad = findViewById(R.id.btnLoad);
        btnBack = findViewById(R.id.btnBack);
        db = new DatabaseHelper(this);
        sessionManager = new SessionManager(this);

        selectedDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            .format(Calendar.getInstance().getTime());
        tvDate.setText("Date: " + selectedDate);
        tvDate.setOnClickListener(v -> showDatePicker());

        btnLoad.setOnClickListener(v -> loadEntries());
        btnBack.setOnClickListener(v -> finish());
    }

    private void loadEntries() {
        List<DatabaseHelper.Entry> entries = db.getEntriesByDate(
            sessionManager.getCurrentSession(), selectedDate);

        if (entries.isEmpty()) {
            Toast.makeText(this, "No entries found!", Toast.LENGTH_SHORT).show();
            return;
        }

        EditEntryAdapter adapter = new EditEntryAdapter(this, entries,
            new EditEntryAdapter.EditListener() {
                @Override
                public void onEdit(int entryId, double currentLiters) {
                    showEditDialog(entryId, currentLiters);
                }

                @Override
                public void onDelete(int entryId) {
                    showDeleteDialog(entryId);
                }
            });
        lvEntries.setAdapter(adapter);
    }

    private void showEditDialog(int entryId, double currentLiters) {
        final EditText input = new EditText(this);
        input.setText(String.valueOf(currentLiters));
        input.setInputType(android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);

        new AlertDialog.Builder(this)
            .setTitle("Edit Liters")
            .setView(input)
            .setPositiveButton("Save", (dialog, which) -> {
                double newLiters = Double.parseDouble(input.getText().toString());
                db.updateEntry(entryId, newLiters, 0);
                Toast.makeText(this, "Updated!", Toast.LENGTH_SHORT).show();
                loadEntries();
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void showDeleteDialog(int entryId) {
        new AlertDialog.Builder(this)
            .setTitle("Delete Entry?")
            .setMessage("Remove this entry permanently?")
            .setPositiveButton("Delete", (dialog, which) -> {
                db.deleteEntry(entryId);
                Toast.makeText(this, "Deleted!", Toast.LENGTH_SHORT).show();
                loadEntries();
            })
            .setNegativeButton("Cancel", null)
            .show();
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
