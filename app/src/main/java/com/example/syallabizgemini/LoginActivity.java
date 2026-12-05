package com.example.syallabizgemini;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;
import android.util.Log;
import io.appwrite.coroutines.CoroutineCallback;
import android.widget.EditText;
import android.widget.Button;
import io.appwrite.services.Account;
public class LoginActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        EditText emailInput = findViewById(R.id.loginEmail);
        EditText passwordInput = findViewById(R.id.loginPassword);
        Button loginButton = findViewById(R.id.loginButton);

        Account account = new Account(AppwriteClient.getClient(this));

        loginButton.setOnClickListener(view -> {
            String email = emailInput.getText().toString().trim();
            String password = passwordInput.getText().toString();

            if (email.isEmpty()) {
                emailInput.setError("Enter your email");
                return;
            }

            if (password.isEmpty()) {
                passwordInput.setError("Enter your password");
                return;
            }

            loginButton.setEnabled(false);
            loginButton.setText("Logging in...");

            try {
                account.createEmailPasswordSession(
                        email,
                        password,
                        new CoroutineCallback<>((session, error) -> {
                            runOnUiThread(() -> {
                                loginButton.setEnabled(true);
                                loginButton.setText("Log in");

                                if (error != null) {
                                    Toast.makeText(
                                            this,
                                            "Login failed: " + error.getMessage(),
                                            Toast.LENGTH_LONG
                                    ).show();
                                    return;
                                }

                                Intent intent =
                                        new Intent(LoginActivity.this, Homepage.class);

                                startActivity(intent);
                                finish();
                            });
                        })
                );
            } catch (Exception error) {
                loginButton.setEnabled(true);
                loginButton.setText("Log in");

                Toast.makeText(
                        this,
                        "Login failed: " + error.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
        findViewById(R.id.openRegisterButton).setOnClickListener(view -> {
            Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
            startActivity(intent);
        });

        findViewById(R.id.testConnectionButton).setOnClickListener(view -> {
            view.setEnabled(false);

            try {
                AppwriteClient.getClient(this).ping(
                        new CoroutineCallback<>((result, error) -> {
                            runOnUiThread(() -> {
                                view.setEnabled(true);

                                if (error != null) {
                                    Log.e("Appwrite", "Connection failed", error);

                                    Toast.makeText(
                                            this,
                                            "Connection failed: " + error.getMessage(),
                                            Toast.LENGTH_LONG
                                    ).show();
                                } else {
                                    Toast.makeText(
                                            this,
                                            "Connected to Appwrite!",
                                            Toast.LENGTH_LONG
                                    ).show();
                                }
                            });
                        })
                );
            } catch (Exception error) {
                view.setEnabled(true);
                Log.e("Appwrite", "Connection failed", error);

                Toast.makeText(
                        this,
                        "Connection failed: " + error.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        });

        // Check whether the user is already logged in
        try {
            account.get(new CoroutineCallback<>((user, error) -> {
                if (error == null && user != null) {
                    runOnUiThread(() -> {
                        Intent intent =
                                new Intent(LoginActivity.this, Homepage.class);

                        startActivity(intent);
                        finish();
                    });
                }
                // If there is no valid session, stay on the login screen.
            }));
        } catch (Exception error) {
            Log.e("Appwrite", "Could not check existing session", error);
        }
    }
}