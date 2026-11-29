package com.example.nutriplan.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.nutriplan.R;
import com.example.nutriplan.ui.profile.ProfileActivity;
import com.google.firebase.auth.FirebaseAuth;

/**
 * Creates a new account with Firebase Auth, then opens the profile screen
 * so the user fills in their data (needed to calculate the daily calories).
 */
public class RegisterActivity extends AppCompatActivity {

    private static final int MIN_PASSWORD_LENGTH = 6; // Firebase needs at least 6

    private EditText etEmail;
    private EditText etPassword;
    private EditText etPasswordConfirm;
    private Button btnRegister;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etPasswordConfirm = findViewById(R.id.etPasswordConfirm);
        btnRegister = findViewById(R.id.btnRegister);
        progress = findViewById(R.id.progressRegister);

        btnRegister.setOnClickListener(v -> register());
    }

    private void register() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();
        String confirm = etPasswordConfirm.getText().toString();

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError(getString(R.string.error_email));
            return;
        }
        if (password.length() < MIN_PASSWORD_LENGTH) {
            etPassword.setError(getString(R.string.error_password_short));
            return;
        }
        if (!password.equals(confirm)) {
            etPasswordConfirm.setError(getString(R.string.error_password_match));
            return;
        }

        progress.setVisibility(View.VISIBLE);
        btnRegister.setEnabled(false);

        FirebaseAuth.getInstance().createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    Toast.makeText(this, R.string.account_created, Toast.LENGTH_SHORT).show();
                    // New user -> fill the profile first
                    Intent intent = new Intent(this, ProfileActivity.class);
                    intent.putExtra(ProfileActivity.EXTRA_FIRST_TIME, true);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .addOnFailureListener(e -> {
                    progress.setVisibility(View.GONE);
                    btnRegister.setEnabled(true);
                    Toast.makeText(this, getString(R.string.register_failed, e.getMessage()),
                            Toast.LENGTH_LONG).show();
                });
    }
}
