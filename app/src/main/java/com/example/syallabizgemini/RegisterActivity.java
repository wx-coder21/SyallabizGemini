package com.example.syallabizgemini;

import android.app.Activity;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import java.util.UUID;

import io.appwrite.coroutines.CoroutineCallback;
import io.appwrite.services.Account;

public class RegisterActivity extends Activity {

    private Button registerButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        EditText nameInput = findViewById(R.id.registerName);
        EditText emailInput = findViewById(R.id.registerEmail);
        EditText passwordInput = findViewById(R.id.registerPassword);
        EditText confirmInput = findViewById(R.id.registerConfirmPassword);

        registerButton = findViewById(R.id.registerButton);

        Account account = new Account(AppwriteClient.getClient(this));

        findViewById(R.id.backToLoginButton)
                .setOnClickListener(view -> finish());

        registerButton.setOnClickListener(view -> {
            String name = nameInput.getText().toString().trim();
            String email = emailInput.getText().toString().trim();
            String password = passwordInput.getText().toString();
            String confirmPassword = confirmInput.getText().toString();

            if (name.isEmpty() || name.length() > 128) {
                nameInput.setError("Enter a name between 1 and 128 characters");
                return;
            }

            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                emailInput.setError("Enter a valid email address");
                return;
            }

            if (password.length() < 8 || password.length() > 256) {
                passwordInput.setError("Use between 8 and 256 characters");
                return;
            }

            if (!password.equals(confirmPassword)) {
                confirmInput.setError("Passwords do not match");
                return;
            }

            registerButton.setEnabled(false);
            registerButton.setText("Creating account...");

            try {
                account.create(
                        UUID.randomUUID().toString(),
                        email,
                        password,
                        name,
                        new CoroutineCallback<>((user, error) -> {
                            runOnUiThread(() -> {
                                resetButton();

                                if (error != null) {
                                    Toast.makeText(
                                            this,
                                            "Registration failed: " + error.getMessage(),
                                            Toast.LENGTH_LONG
                                    ).show();
                                    return;
                                }

                                Toast.makeText(
                                        this,
                                        "Account created! Please log in.",
                                        Toast.LENGTH_LONG
                                ).show();

                                finish();
                            });
                        })
                );
            } catch (Exception error) {
                resetButton();

                Toast.makeText(
                        this,
                        "Registration failed: " + error.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    private void resetButton() {
        registerButton.setEnabled(true);
        registerButton.setText("Register");
    }
}