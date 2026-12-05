package com.example.syallabizgemini;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import java.util.HashMap;
import java.util.Map;

import io.appwrite.coroutines.CoroutineCallback;
import io.appwrite.services.Account;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageDecoder;
import android.net.Uri;
import android.os.Build;
import android.widget.ImageView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.UUID;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import io.appwrite.Permission;
import io.appwrite.Role;
import io.appwrite.exceptions.AppwriteException;
import io.appwrite.services.TablesDB;
import io.appwrite.models.InputFile;
import io.appwrite.services.Storage;

public class ProfileActivity extends Activity {

    private static final String DATABASE_ID = "6b0c34ac0020c21c73fe";
    private static final String PROFILE_TABLE_ID = "6b0ec4e400343328b546";

    private TablesDB profileDatabase;
    private String currentUserId = "";
    private static final String PHOTO_BUCKET_ID =
            "6b0c2b6200140244c95b";

    private static final int PICK_PROFILE_PHOTO = 501;

    private ImageView profileImage;
    private Storage storage;
    private Account account;

    private EditText profileName;
    private TextView profileEmail;
    private EditText profileCollege;
    private EditText profileCourse;
    private EditText profileSkills;
    private EditText profileCertificates;
    private EditText profileCareerInsterests;

    private Button saveProfileButton;
    private Button backHomeButton;
    private Button logoutButton;

    private boolean profileLoaded = false;
    private boolean busy = false;

    private Map<String, Object> preferences = new HashMap<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        account = new Account(AppwriteClient.getClient(this));

        profileDatabase = new TablesDB(AppwriteClient.getClient(this));

        profileName = findViewById(R.id.profileName);
        profileEmail = findViewById(R.id.profileEmail);
        profileCollege = findViewById(R.id.profileCollege);
        profileCourse = findViewById(R.id.profileCourse);
        profileSkills = findViewById(R.id.profileSkills);
        profileSkills.setHint("For example: Java, Python, Communication");
        profileCertificates = findViewById(R.id.profileCertificates);
        profileCareerInsterests =
                findViewById(R.id.profileCareerInterests);

        saveProfileButton = findViewById(R.id.saveProfileButton);
        backHomeButton = findViewById(R.id.backHomeButton);
        logoutButton = findViewById(R.id.logoutButton);

        saveProfileButton.setOnClickListener(view -> saveProfile());

        backHomeButton.setOnClickListener(view -> {
            Intent intent = new Intent(
                    ProfileActivity.this, Homepage.class
            );
            intent.addFlags(
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
                            | Intent.FLAG_ACTIVITY_SINGLE_TOP
            );
            startActivity(intent);
            finish();
        });

        logoutButton.setOnClickListener(view -> logout());

        storage = new Storage(AppwriteClient.getClient(this));

        profileImage = findViewById(R.id.profileImage);
        profileImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
        profileImage.setContentDescription("Tap to change your profile photo");

        profileImage.setOnClickListener(view -> {
            if (busy || !profileLoaded) {
                showMessage("Please wait for your profile to finish loading or saving.");
                return;
            }

            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("image/*");
            intent.addCategory(Intent.CATEGORY_OPENABLE);

            startActivityForResult(
                    Intent.createChooser(intent, "Choose profile photo"),
                    PICK_PROFILE_PHOTO
            );
        });
        loadProfile();
    }
    private void saveDetails(Map<String, Object> updated) {
        // Send only columns that exist in the profiles table.
        Map<String, Object> data = new HashMap<>();

        data.put("userId", currentUserId);
        data.put("college", profileText(updated, "college"));
        data.put("course", profileText(updated, "course"));
        data.put("skills", profileText(updated, "skills"));
        data.put("certificates", profileText(updated, "certificates"));
        data.put("careerInsterest", profileText(updated, "careerInsterest"));

        List<String> permissions = Arrays.asList(
                Permission.read(Role.user(currentUserId)),
                Permission.update(Role.user(currentUserId)),
                Permission.delete(Role.user(currentUserId))
        );

        try {
            // The user's Auth ID is also their profile row ID.
            // Upsert creates the row or updates it if it already exists.
            profileDatabase.upsertRow(
                    DATABASE_ID,
                    PROFILE_TABLE_ID,
                    currentUserId,
                    data,
                    permissions,
                    new CoroutineCallback<>((row, error) -> {
                        runOnUiThread(() -> {
                            if (isFinishing() || isDestroyed()) return;

                            setBusy(false);

                            if (error != null) {
                                showMessage(
                                        "Name saved, but profile details failed: "
                                                + error.getMessage()
                                );
                                return;
                            }

                            showMessage("Profile and skills saved!");
                        });
                    })
            );
        } catch (Exception error) {
            setBusy(false);
            showMessage(
                    "Name saved, but profile details failed: "
                            + error.getMessage()
            );
        }
    }

    private void loadDatabaseProfile() {
        try {
            profileDatabase.getRow(
                    DATABASE_ID,
                    PROFILE_TABLE_ID,
                    currentUserId,
                    new CoroutineCallback<>((row, error) -> {
                        runOnUiThread(() -> {
                            if (isFinishing() || isDestroyed()) return;

                            if (error != null) {
                                // Only a missing ROW triggers the old-data fallback.
                                // A missing table or a connection error must not
                                // be mistaken for a new profile.
                                boolean missingProfile =
                                        error instanceof AppwriteException
                                                && "row_not_found".equals(
                                                ((AppwriteException) error).getType()
                                        );

                                if (missingProfile) {
                                    fillProfileFields(preferences);
                                    profileLoaded = true;
                                    setBusy(false);

                                    showMessage(
                                            "Review your details, then tap Save profile "
                                                    + "to store them in the database."
                                    );
                                } else {
                                    setBusy(false);
                                    new android.app.AlertDialog.Builder(ProfileActivity.this)
                                            .setTitle("Profile photo loading failed")
                                            .setMessage(
                                                    error.getMessage() == null
                                                            ? error.toString()
                                                            : error.getMessage()
                                            )
                                            .setPositiveButton("OK", null)
                                            .show();
                                }
                                return;
                            }

                            if (row == null) {
                                setBusy(false);
                                showMessage("No profile response. Go back and try again.");
                                return;
                            }

                            fillProfileFields(row.getData());
                            profileLoaded = true;
                            setBusy(false);
                        });
                    })
            );
        } catch (Exception error) {
            setBusy(false);
            showMessage("Could not load profile details: " + error.getMessage());
        }
    }

    private void fillProfileFields(Map<String, Object> data) {
        profileCollege.setText(profileText(data, "college"));
        profileCourse.setText(profileText(data, "course"));
        profileCertificates.setText(profileText(data, "certificates"));
        profileCareerInsterests.setText(profileText(data, "careerInsterests"));

        Object skills = data.get("skills");

        if (skills instanceof List<?>) {
            StringBuilder text = new StringBuilder();

            for (Object skill : (List<?>) skills) {
                if (skill == null) continue;

                String value = skill.toString().trim();
                if (value.isEmpty()) continue;

                if (text.length() > 0) text.append(", ");
                text.append(value);
            }

            profileSkills.setText(text.toString());
        } else {
            // Older preferences stored skills as a single string.
            profileSkills.setText(profileText(data, "skills"));
        }
    }

    private String profileText(Map<String, Object> data, String key) {
        Object value = data.get(key);
        return value == null ? "" : value.toString();
    }

    private ArrayList<String> parseSkills(String text) {
        ArrayList<String> skills = new ArrayList<>();

        // Accept commas or a separate line for each skill.
        for (String part : text.split("[,\\r\\n]+")) {
            String skill = part.trim();
            if (skill.isEmpty()) continue;

            boolean duplicate = false;

            for (String existing : skills) {
                if (existing.equalsIgnoreCase(skill)) {
                    duplicate = true;
                    break;
                }
            }

            if (!duplicate) {
                skills.add(skill);
            }
        }

        return skills;
    }

    private void loadProfile() {
        profileLoaded = false;
        setBusy(true);
        saveProfileButton.setText("Loading...");

        try {
            account.get(new CoroutineCallback<>((user, error) -> {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;

                    if (error != null || user == null) {
                        setBusy(false);
                        showMessage("Could not load account. Go back and try again.");
                        return;
                    }

                    currentUserId = user.getId();

                    profileName.setText(user.getName());
                    profileEmail.setText(user.getEmail());

                    // Keep preferences for the existing photo reference
                    // and for importing previously saved profile details.
                    preferences = new HashMap<>(user.getPrefs().getData());

                    loadDatabaseProfile();
                    loadProfilePhoto();
                });
            }));
        } catch (Exception error) {
            setBusy(false);
            showMessage("Could not load account: " + error.getMessage());
        }
    }

    private String readValue(String key) {
        Object value = preferences.get(key);
        return value == null ? "" : value.toString();
    }

    private void saveProfile() {
        if (busy || !profileLoaded) return;

        String name = profileName.getText().toString().trim();

        if (name.isEmpty() || name.length() > 128) {
            profileName.setError("Enter a name of 1–128 characters");
            profileName.requestFocus();
            return;
        }

        EditText[] fields = {
                profileCollege,
                profileCourse,
                profileSkills,
                profileCertificates,
                profileCareerInsterests
        };

        String[] keys = {
                "college",
                "course",
                "skills",
                "certificates",
                "careerInterests"
        };

        Map<String, Object> updated = new HashMap<>(preferences);

        for (int i = 0; i < fields.length; i++) {
            String text = fields[i].getText().toString().trim();

            if (text.length() > 1000) {
                fields[i].setError("Use 1,000 characters or fewer");
                fields[i].requestFocus();
                return;
            }

            updated.put(keys[i], text);
        }

        setBusy(true);
        saveProfileButton.setText("Saving...");

        try {
            account.updateName(
                    name,
                    new CoroutineCallback<>((user, error) -> {
                        runOnUiThread(() -> {
                            if (isFinishing() || isDestroyed()) return;

                            if (error != null) {
                                setBusy(false);
                                showMessage(
                                        "Could not save name: "
                                                + error.getMessage()
                                );
                                return;
                            }

                            saveDetails(updated);
                        });
                    })
            );
        } catch (Exception error) {
            setBusy(false);
            showMessage("Could not save name: " + error.getMessage());
        }
    }


    private void logout() {
        if (busy) return;

        setBusy(true);
        logoutButton.setText("Logging out...");

        try {
            account.deleteSession(
                    "current",
                    new CoroutineCallback<>((result, error) -> {
                        runOnUiThread(() -> {
                            if (isFinishing() || isDestroyed()) return;

                            if (error != null) {
                                setBusy(false);
                                showMessage(
                                        "Logout failed: " + error.getMessage()
                                );
                                return;
                            }

                            Intent intent = new Intent(
                                    ProfileActivity.this,
                                    LoginActivity.class
                            );

                            intent.setFlags(
                                    Intent.FLAG_ACTIVITY_NEW_TASK
                                            | Intent.FLAG_ACTIVITY_CLEAR_TASK
                            );

                            startActivity(intent);
                            finish();
                        });
                    })
            );
        } catch (Exception error) {
            setBusy(false);
            showMessage("Logout failed: " + error.getMessage());
        }
    }

    private void setBusy(boolean value) {
        busy = value;

        boolean canEdit = profileLoaded && !busy;

        profileName.setEnabled(canEdit);
        profileCollege.setEnabled(canEdit);
        profileCourse.setEnabled(canEdit);
        profileSkills.setEnabled(canEdit);
        profileCertificates.setEnabled(canEdit);
        profileCareerInsterests.setEnabled(canEdit);

        saveProfileButton.setEnabled(canEdit);
        backHomeButton.setEnabled(!busy);
        logoutButton.setEnabled(!busy);

        if (!busy) {
            saveProfileButton.setText("Save profile");
            logoutButton.setText("Log out");
        }
    }

    private void showMessage(String message) {
        if (isFinishing() || isDestroyed()) return;

        new android.app.AlertDialog.Builder(ProfileActivity.this)
                .setTitle("Profile message")
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show();
    }
    private void loadProfilePhoto() {
        String fileId = readValue("photoFileId");

        if (fileId.isEmpty()) {
            return;
        }

        try {
            storage.getFileDownload(
                    PHOTO_BUCKET_ID,
                    fileId,
                    new CoroutineCallback<>((bytes, error) -> {
                        if (error != null) {
                            runOnUiThread(() -> {
                                if (!isFinishing() && !isDestroyed()) {
                                    new android.app.AlertDialog.Builder(ProfileActivity.this)
                                            .setTitle("Photo loading error")
                                            .setMessage(
                                                    error.getMessage() == null
                                                            ? error.toString()
                                                            : error.getMessage()
                                            )
                                            .setPositiveButton("OK", null)
                                            .show();
                                }
                            });
                            return;
                        }

                        Bitmap bitmap = BitmapFactory.decodeByteArray(
                                bytes, 0, bytes.length
                        );

                        runOnUiThread(() -> {
                            if (isFinishing() || isDestroyed()) return;

                            if (!fileId.equals(readValue("photoFileId"))) {
                                return;
                            }

                            if (bitmap != null) {
                                profileImage.setImageBitmap(bitmap);
                            }
                        });
                    })
            );
        } catch (Exception error) {
            showMessage("Could not load photo: " + error.getMessage());
        }
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode != PICK_PROFILE_PHOTO
                || resultCode != RESULT_OK
                || data == null
                || data.getData() == null) {
            return;
        }

        if (busy || !profileLoaded || currentUserId.isEmpty()) {
            showMessage("Please wait until your profile finishes loading.");
            return;
        }

        uploadProfilePhoto(data.getData());
    }

    private void uploadProfilePhoto(Uri uri) {
        String mimeType = getContentResolver().getType(uri);

        // Your bucket currently accepts JPG and PNG.
        final String extension;

        if ("image/jpeg".equals(mimeType)) {
            extension = ".jpg";
        } else if ("image/png".equals(mimeType)) {
            extension = ".png";
        } else {
            showMessage("Please choose a JPG or PNG photo.");
            return;
        }

        setBusy(true);
        saveProfileButton.setText("Uploading photo...");

        final String ownerId = currentUserId;

        new Thread(() -> {
            File temporaryFile = null;

            try {
                temporaryFile = File.createTempFile(
                        "profile_",
                        extension,
                        getCacheDir()
                );

                // Copy the selected photo into the app's temporary folder.
                try (
                        InputStream input =
                                getContentResolver().openInputStream(uri);
                        FileOutputStream output =
                                new FileOutputStream(temporaryFile)
                ) {
                    if (input == null) {
                        throw new Exception("Cannot open the selected photo.");
                    }

                    byte[] buffer = new byte[8192];
                    long totalBytes = 0;
                    int bytesRead;

                    while ((bytesRead = input.read(buffer)) != -1) {
                        totalBytes += bytesRead;

                        if (totalBytes > 5L * 1024 * 1024) {
                            throw new Exception(
                                    "Please choose a photo smaller than 5 MB."
                            );
                        }

                        output.write(buffer, 0, bytesRead);
                    }

                    if (totalBytes == 0) {
                        throw new Exception("The selected file is empty.");
                    }
                }

                final File uploadFile = temporaryFile;

                storage.createFile(
                        PHOTO_BUCKET_ID,
                        UUID.randomUUID().toString(),
                        InputFile.fromPath(uploadFile.getAbsolutePath()),
                        Arrays.asList(
                                Permission.read(Role.user(ownerId)),
                                Permission.update(Role.user(ownerId)),
                                Permission.delete(Role.user(ownerId))
                        ),
                        new CoroutineCallback<>((file, error) -> {
                            uploadFile.delete();

                            if (error != null || file == null) {
                                photoUploadFailed(
                                        error == null
                                                ? "No upload response."
                                                : error.getMessage()
                                );
                                return;
                            }

                            saveUploadedPhotoId(file.getId());
                        })
                );

            } catch (Exception error) {
                if (temporaryFile != null) {
                    temporaryFile.delete();
                }

                photoUploadFailed(error.getMessage());
            }
        }).start();
    }

    private void saveUploadedPhotoId(String fileId) {
        // Fetch current preferences so existing values are preserved.
        try {
            account.get(new CoroutineCallback<>((user, error) -> {
                if (error != null || user == null) {
                    photoUploadFailed(
                            "Photo uploaded, but the account could not be read."
                    );
                    return;
                }

                if (!currentUserId.equals(user.getId())) {
                    photoUploadFailed(
                            "The signed-in account changed. Please reopen your profile."
                    );
                    return;
                }

                Map<String, Object> updated =
                        new HashMap<>(user.getPrefs().getData());

                updated.put("photoFileId", fileId);

                try {
                    account.updatePrefs(
                            updated,
                            new CoroutineCallback<>((result, saveError) -> {
                                if (saveError != null) {
                                    photoUploadFailed(
                                            "Photo uploaded, but linking it to your "
                                                    + "profile failed: "
                                                    + saveError.getMessage()
                                    );
                                    return;
                                }

                                runOnUiThread(() -> {
                                    if (isFinishing() || isDestroyed()) return;

                                    preferences = new HashMap<>(updated);
                                    setBusy(false);
                                    loadProfilePhoto();
                                    showMessage("Profile photo saved!");
                                });
                            })
                    );
                } catch (Exception saveError) {
                    photoUploadFailed(saveError.getMessage());
                }
            }));
        } catch (Exception error) {
            photoUploadFailed(error.getMessage());
        }
    }

    private void photoUploadFailed(String message) {
        runOnUiThread(() -> {
            if (isFinishing() || isDestroyed()) return;

            setBusy(false);
            showMessage("Could not save photo: " + message);
        });
    }
}