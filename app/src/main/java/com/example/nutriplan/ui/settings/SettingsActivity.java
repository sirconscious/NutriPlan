package com.example.nutriplan.ui.settings;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.SwitchCompat;

import com.example.nutriplan.NutriPlanApplication;
import com.example.nutriplan.R;
import com.example.nutriplan.ui.auth.LoginActivity;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class SettingsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnChangePassword).setOnClickListener(v -> showChangePassword());
        findViewById(R.id.btnDeleteAccount).setOnClickListener(v -> confirmDeleteAccount());

        SwitchCompat darkMode = findViewById(R.id.switchDarkMode);
        boolean enabled = getSharedPreferences(NutriPlanApplication.PREFS, MODE_PRIVATE)
                .getBoolean(NutriPlanApplication.DARK_MODE, false);
        darkMode.setChecked(enabled);
        darkMode.setOnCheckedChangeListener((button, checked) -> {
            getSharedPreferences(NutriPlanApplication.PREFS, MODE_PRIVATE).edit()
                    .putBoolean(NutriPlanApplication.DARK_MODE, checked).apply();
            AppCompatDelegate.setDefaultNightMode(checked
                    ? AppCompatDelegate.MODE_NIGHT_YES
                    : AppCompatDelegate.MODE_NIGHT_NO);
        });
    }

    private void showChangePassword() {
        LinearLayout fields = passwordFields("Current password", "New password", "Confirm new password");
        EditText current = (EditText) fields.getChildAt(0);
        EditText next = (EditText) fields.getChildAt(1);
        EditText confirm = (EditText) fields.getChildAt(2);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Change password")
                .setView(fields)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String oldPassword = current.getText().toString();
                    String newPassword = next.getText().toString();
                    if (oldPassword.isEmpty() || newPassword.length() < 6
                            || !newPassword.equals(confirm.getText().toString())) {
                        Toast.makeText(this, "Enter your current password and matching new passwords (6+ characters).", Toast.LENGTH_LONG).show();
                        return;
                    }
                    FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
                    if (user == null || user.getEmail() == null) return;
                    user.reauthenticate(EmailAuthProvider.getCredential(user.getEmail(), oldPassword))
                            .addOnSuccessListener(result -> user.updatePassword(newPassword)
                                    .addOnSuccessListener(done -> {
                                        Toast.makeText(this, "Password updated.", Toast.LENGTH_SHORT).show();
                                        dialog.dismiss();
                                    })
                                    .addOnFailureListener(error -> showError(error.getMessage())))
                            .addOnFailureListener(error -> showError(error.getMessage()));
                }));
        dialog.show();
    }

    private void confirmDeleteAccount() {
        new AlertDialog.Builder(this)
                .setTitle("Delete account?")
                .setMessage("This permanently deletes your account and NutriPlan data.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Continue", (dialog, which) -> askDeletePassword())
                .show();
    }

    private void askDeletePassword() {
        LinearLayout fields = passwordFields("Current password");
        EditText password = (EditText) fields.getChildAt(0);
        new AlertDialog.Builder(this)
                .setTitle("Confirm your identity")
                .setView(fields)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> deleteAccount(password.getText().toString()))
                .show();
    }

    private void deleteAccount(String password) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null || user.getEmail() == null) return;
        user.reauthenticate(EmailAuthProvider.getCredential(user.getEmail(), password))
                .addOnSuccessListener(result -> deleteUserData(user, 0))
                .addOnFailureListener(error -> showError(error.getMessage()));
    }

    // These are the user data collections used by this app.
    private void deleteUserData(FirebaseUser user, int index) {
        String[] collections = {"journal", "mealPlans", "shoppingLists", "waterLogs", "chatMessages"};
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        if (index == collections.length) {
            db.collection("users").document(user.getUid()).delete()
                    .addOnSuccessListener(done -> user.delete()
                            .addOnSuccessListener(ignored -> {
                                Toast.makeText(this, "Account deleted.", Toast.LENGTH_SHORT).show();
                                startActivity(new android.content.Intent(this, LoginActivity.class)
                                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                                                | android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK));
                                finish();
                            })
                            .addOnFailureListener(error -> showError(error.getMessage())))
                    .addOnFailureListener(error -> showError(error.getMessage()));
            return;
        }

        db.collection("users").document(user.getUid()).collection(collections[index]).get()
                .addOnSuccessListener(snapshot -> {
                    List<Task<Void>> deletes = new ArrayList<>();
                    for (com.google.firebase.firestore.DocumentSnapshot document : snapshot.getDocuments()) {
                        deletes.add(document.getReference().delete());
                    }
                    Tasks.whenAll(deletes).addOnSuccessListener(ignored -> deleteUserData(user, index + 1))
                            .addOnFailureListener(error -> showError(error.getMessage()));
                })
                .addOnFailureListener(error -> showError(error.getMessage()));
    }

    private LinearLayout passwordFields(String... hints) {
        LinearLayout fields = new LinearLayout(this);
        fields.setOrientation(LinearLayout.VERTICAL);
        int side = (int) (24 * getResources().getDisplayMetrics().density);
        fields.setPadding(side, side / 2, side, 0);
        for (String hint : hints) {
            EditText input = new EditText(this);
            input.setHint(hint);
            input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            input.setSingleLine(true);
            fields.addView(input, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        return fields;
    }

    private void showError(String message) {
        Toast.makeText(this, message == null ? "Something went wrong." : message,
                Toast.LENGTH_LONG).show();
    }
}
