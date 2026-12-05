package com.example.syallabizgemini;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import io.appwrite.Permission;
import io.appwrite.Role;
import io.appwrite.coroutines.CoroutineCallback;
import io.appwrite.services.Account;
import io.appwrite.services.TablesDB;

public final class InterviewHistoryCloud {

    private static final String DATABASE_ID =
            "6b0c34ac0020c21c73fe";

    private static final String TABLE_ID =
            "6b0f7ec6000188f2f3f4";

    private static final Handler MAIN =
            new Handler(Looper.getMainLooper());

    private final Account account;
    private final TablesDB database;
    private final String userId;

    public interface ConnectCallback {
        void onComplete(InterviewHistoryCloud cloud, String error);
    }

    public interface SaveCallback {
        void onComplete(String error);
    }

    private InterviewHistoryCloud(Context context, String userId) {
        this.userId = userId;
        account = new Account(AppwriteClient.getClient(context));
        database = new TablesDB(AppwriteClient.getClient(context));
    }

    public static void connect(
            Context context,
            ConnectCallback callback
    ) {
        Context app = context.getApplicationContext();

        try {
            Account account =
                    new Account(AppwriteClient.getClient(app));

            account.get(new CoroutineCallback<>((user, error) -> {
                if (error != null || user == null) {
                    MAIN.post(() -> callback.onComplete(
                            null,
                            "Could not load your account. Please log in again."
                    ));
                    return;
                }

                InterviewHistoryCloud cloud =
                        new InterviewHistoryCloud(app, user.getId());

                MAIN.post(() -> callback.onComplete(cloud, null));
            }));
        } catch (Exception error) {
            MAIN.post(() -> callback.onComplete(
                    null, error.getMessage()
            ));
        }
    }

    public void save(
            String sessionId,
            String jobId,
            String jobTitle,
            String jobCompany,
            String status,
            String historyJson,
            SaveCallback callback
    ) {
        if (sessionId == null || sessionId.isEmpty()) {
            finish(callback, "Missing interview session ID.");
            return;
        }

        if (!"in_progress".equals(status)
                && !"completed".equals(status)) {
            finish(callback, "Invalid interview status.");
            return;
        }

        Map<String, Object> data = new HashMap<>();
        data.put("userId", userId);
        data.put("jobId", safe(jobId));
        data.put("jobTitle", safe(jobTitle));
        data.put("jobCompany", safe(jobCompany));
        data.put("status", status);
        data.put("historyJson", safe(historyJson));

        try {
            // Ensure this interview still belongs to the signed-in user.
            account.get(new CoroutineCallback<>((user, error) -> {
                if (error != null || user == null) {
                    finish(callback,
                            "Could not verify your account. Please retry.");
                    return;
                }

                if (!userId.equals(user.getId())) {
                    finish(callback,
                            "The signed-in account changed. "
                                    + "Reopen the interview.");
                    return;
                }

                try {
                    database.upsertRow(
                            DATABASE_ID,
                            TABLE_ID,
                            sessionId,
                            data,
                            Arrays.asList(
                                    Permission.read(Role.user(userId)),
                                    Permission.update(Role.user(userId)),
                                    Permission.delete(Role.user(userId))
                            ),
                            new CoroutineCallback<>((row, saveError) -> {
                                finish(
                                        callback,
                                        saveError == null
                                                ? null
                                                : saveError.getMessage()
                                );
                            })
                    );
                } catch (Exception saveError) {
                    finish(callback, saveError.getMessage());
                }
            }));
        } catch (Exception error) {
            finish(callback, error.getMessage());
        }
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    private static void finish(
            SaveCallback callback,
            String error
    ) {
        MAIN.post(() -> callback.onComplete(error));
    }
}