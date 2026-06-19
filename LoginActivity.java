package com.milkledger;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class LoginActivity extends AppCompatActivity {
    private EditText etUsername, etPassword;
    private Button btnLogin, btnRegister;
    private TextView tvTitle;
    private DatabaseHelper db;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        btnRegister = findViewById(R.id.btnRegister);
        tvTitle = findViewById(R.id.tvTitle);
        db = new DatabaseHelper(this);
        sessionManager = new SessionManager(this);

        if (!db.hasUsers()) {
            tvTitle.setText("Create Account");
            btnLogin.setVisibility(android.view.View.GONE);
            btnRegister.setText("CREATE ACCOUNT");
        } else {
            tvTitle.setText("Login");
            btnRegister.setVisibility(android.view.View.GONE);
        }

        btnLogin.setOnClickListener(v -> login());
        btnRegister.setOnClickListener(v -> register());
    }

    private void login() {
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (username.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Enter username and password!", Toast.LENGTH_SHORT).show();
            return;
        }

        if (db.validateUser(username, password)) {
            sessionManager.setCurrentUser(username);
            startActivity(new Intent(this, SessionSetupActivity.class));
            finish();
        } else {
            Toast.makeText(this, "Invalid username or password!", Toast.LENGTH_SHORT).show();
        }
    }

    private void register() {
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (username.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Enter username and password!", Toast.LENGTH_SHORT).show();
            return;
        }

        if (password.length() < 4) {
            Toast.makeText(this, "Password must be at least 4 characters!", Toast.LENGTH_SHORT).show();
            return;
        }

        long id = db.addUser(username, password);
        if (id > 0) {
            Toast.makeText(this, "Account created! Please login.", Toast.LENGTH_SHORT).show();
            sessionManager.setCurrentUser(username);
            startActivity(new Intent(this, SessionSetupActivity.class));
            finish();
        } else {
            Toast.makeText(this, "Username already exists!", Toast.LENGTH_SHORT).show();
        }
    }
}
