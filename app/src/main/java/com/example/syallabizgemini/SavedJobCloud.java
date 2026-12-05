package com.example.syallabizgemini;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import io.appwrite.Client;
import io.appwrite.Permission;
import io.appwrite.Role;
import io.appwrite.coroutines.CoroutineCallback;
import io.appwrite.exceptions.AppwriteException;
import io.appwrite.services.Account;
import io.appwrite.services.TablesDB;

import java.util.ArrayList;
import java.util.List;

import io.appwrite.Query;
import io.appwrite.models.Row;

public final class SavedJobCloud {

    private static final String DATABASE_ID =
            "6b0c34ac0020c21c73fe";

    private static final String TABLE_ID = "saved_jobs";

    private static final Handler MAIN =
            new Handler(Looper.getMainLooper());

    private SavedJobCloud() {}

    public interface SaveCallback {
        void onComplete(boolean newlySaved, String error);
    }

    public static void save(
            Context context,
            JobListing job,
            SaveCallback callback
    ) {
        final String json;
        final String jobKey;

        try {
            if (job == null) {
                throw new Exception("No job was selected.");
            }

            json = toJson(job);

            // Match the Text limit shown in your Appwrite console.
            if (json.length() > 16383) {
                throw new Exception(
                        "This job exceeds the database text limit. "
                                + "It has not been saved."
                );
            }

            String identity;

            if (!text(job.id).isEmpty()) {
                identity = "id:" + job.id;
            } else {
                identity = "title:"
                        + text(job.title).toLowerCase(Locale.ROOT)
                        + "\ncompany:"
                        + text(job.company).toLowerCase(Locale.ROOT);
            }

            jobKey = sha256(identity);

        } catch (Exception error) {
            complete(callback, false, error.getMessage());
            return;
        }

        Client client = AppwriteClient.getClient(context);
        Account account = new Account(client);
        TablesDB database = new TablesDB(client);

        try {
            account.get(new CoroutineCallback<>((user, accountError) -> {
                if (accountError != null) {
                    complete(
                            callback,
                            false,
                            "Could not check your login: "
                                    + accountError.getMessage()
                    );
                    return;
                }

                try {
                    String userId = user.getId();

                    // Same user + same job produces the same row ID.
                    // Different users get separate saved-job rows.
                    String rowId = sha256(userId + ":" + jobKey)
                            .substring(0, 36);

                    Map<String, Object> data = new HashMap<>();
                    data.put("userId", userId);
                    data.put("jobKey", jobKey);
                    data.put("jobData", json);

                    database.createRow(
                            DATABASE_ID,
                            TABLE_ID,
                            rowId,
                            data,
                            Arrays.asList(
                                    Permission.read(Role.user(userId)),
                                    Permission.update(Role.user(userId)),
                                    Permission.delete(Role.user(userId))
                            ),
                            new CoroutineCallback<>((row, saveError) -> {
                                if (saveError == null) {
                                    complete(callback, true, null);
                                    return;
                                }

                                if (saveError instanceof AppwriteException
                                        && Integer.valueOf(409).equals(
                                        ((AppwriteException) saveError)
                                                .getCode())) {

                                    complete(callback, false, null);
                                    return;
                                }

                                complete(
                                        callback,
                                        false,
                                        saveError.getMessage()
                                );
                            })
                    );

                } catch (Exception error) {
                    complete(callback, false, error.getMessage());
                }
            }));

        } catch (Exception error) {
            complete(callback, false, error.getMessage());
        }
    }

    private static String toJson(JobListing job) throws Exception {
        JSONObject data = new JSONObject();

        data.put("id", text(job.id));
        data.put("title", text(job.title));
        data.put("company", text(job.company));
        data.put("location", text(job.location));
        data.put("description", text(job.description));
        data.put("applyUrl", text(job.applyUrl));
        data.put("sourceUrl", text(job.sourceUrl));
        data.put("source", text(job.source));
        data.put("attributionText", text(job.attributionText));
        data.put("attributionUrl", text(job.attributionUrl));
        data.put("aiSkillsAnalyzed", job.aiSkillsAnalyzed);

        JSONArray skills = new JSONArray();

        if (job.aiRequiredSkills != null) {
            for (String skill : job.aiRequiredSkills) {
                skills.put(text(skill));
            }
        }

        data.put("aiRequiredSkills", skills);

        return data.toString();
    }

    private static String text(String value) {
        return value == null ? "" : value;
    }

    private static String sha256(String value) throws Exception {
        byte[] bytes = MessageDigest.getInstance("SHA-256")
                .digest(value.getBytes(StandardCharsets.UTF_8));

        StringBuilder result = new StringBuilder();

        for (byte item : bytes) {
            result.append(
                    String.format(Locale.ROOT, "%02x", item & 0xff)
            );
        }

        return result.toString();
    }

    private static void complete(
            SaveCallback callback,
            boolean newlySaved,
            String error
    ) {
        MAIN.post(() -> callback.onComplete(newlySaved, error));
    }

    public interface DeleteCallback {
        void onComplete(String error);
    }

    public static void unsave(
            Context context,
            JobListing job,
            DeleteCallback callback
    ) {
        if (job == null) {
            MAIN.post(() -> callback.onComplete("No job was selected."));
            return;
        }

        // Use exactly the same job identity as the save() method.
        final String identity;

        if (!text(job.id).isEmpty()) {
            identity = "id:" + job.id;
        } else {
            identity = "title:"
                    + text(job.title).toLowerCase(Locale.ROOT)
                    + "\ncompany:"
                    + text(job.company).toLowerCase(Locale.ROOT);
        }

        Client client = AppwriteClient.getClient(context);
        Account account = new Account(client);
        TablesDB database = new TablesDB(client);

        try {
            account.get(new CoroutineCallback<>((user, accountError) -> {
                if (accountError != null) {
                    MAIN.post(() -> callback.onComplete(
                            "Could not check your login: "
                                    + accountError.getMessage()
                    ));
                    return;
                }

                try {
                    String jobKey = sha256(identity);

                    String rowId = sha256(user.getId() + ":" + jobKey)
                            .substring(0, 36);

                    database.deleteRow(
                            DATABASE_ID,
                            TABLE_ID,
                            rowId,
                            new CoroutineCallback<>((result, deleteError) -> {
                                MAIN.post(() -> callback.onComplete(
                                        deleteError == null
                                                ? null
                                                : deleteError.getMessage()
                                ));
                            })
                    );

                } catch (Exception error) {
                    MAIN.post(() ->
                            callback.onComplete(error.getMessage())
                    );
                }
            }));
        } catch (Exception error) {
            MAIN.post(() -> callback.onComplete(error.getMessage()));
        }
    }
    public interface LoadCallback {
        void onComplete(ArrayList<JobListing> jobs, String error);
    }

    public static void load(Context context, LoadCallback callback) {
        Client client = AppwriteClient.getClient(context);
        Account account = new Account(client);
        TablesDB database = new TablesDB(client);

        try {
            account.get(new CoroutineCallback<>((user, error) -> {
                if (error != null || user == null) {
                    completeLoad(callback, null,
                            error == null
                                    ? "Please sign in again."
                                    : errorText(error));
                    return;
                }

                loadPage(
                        database,
                        account,
                        user.getId(),
                        null,
                        new ArrayList<>(),
                        callback
                );
            }));
        } catch (Exception error) {
            completeLoad(callback, null, errorText(error));
        }
    }

    private static void loadPage(
            TablesDB database,
            Account account,
            String userId,
            String cursor,
            ArrayList<JobListing> jobs,
            LoadCallback callback
    ) {
        List<String> queries = new ArrayList<>();

        queries.add(Query.equal("userId", Arrays.asList(userId)));
        queries.add(Query.orderAsc("$createdAt"));
        queries.add(Query.limit(100));

        if (cursor != null) {
            queries.add(Query.cursorAfter(cursor));
        }

        try {
            database.listRows(
                    DATABASE_ID,
                    TABLE_ID,
                    queries,
                    new CoroutineCallback<>((result, error) -> {
                        if (error != null || result == null) {
                            completeLoad(callback, null,
                                    error == null
                                            ? "No response from the database."
                                            : errorText(error));
                            return;
                        }

                        try {
                            for (Row<Map<String, Object>> row : result.getRows()) {
                                Map<String, Object> data = row.getData();

                                // Only accept this account's saved jobs.
                                if (!userId.equals(data.get("userId"))) {
                                    throw new Exception(
                                            "A saved job belongs to a different account."
                                    );
                                }

                                Object json = data.get("jobData");

                                if (!(json instanceof String)) {
                                    throw new Exception(
                                            "Saved job " + row.getId()
                                                    + " has invalid jobData."
                                    );
                                }

                                jobs.add(fromJson((String) json));
                            }

                            int size = result.getRows().size();

                            if (size == 100) {
                                String nextCursor =
                                        result.getRows().get(size - 1).getId();

                                loadPage(
                                        database,
                                        account,
                                        userId,
                                        nextCursor,
                                        jobs,
                                        callback
                                );
                                return;
                            }

                            // Check that the account did not change while loading.
                            account.get(new CoroutineCallback<>((user, loginError) -> {
                                if (loginError != null) {
                                    completeLoad(
                                            callback, null, errorText(loginError)
                                    );
                                } else if (user == null
                                        || !userId.equals(user.getId())) {
                                    completeLoad(callback, null,
                                            "Your account changed. Reopen Saved Jobs.");
                                } else {
                                    completeLoad(callback, jobs, null);
                                }
                            }));
                        } catch (Exception parseError) {
                            completeLoad(callback, null, errorText(parseError));
                        }
                    })
            );
        } catch (Exception error) {
            completeLoad(callback, null, errorText(error));
        }
    }

    private static JobListing fromJson(String json) throws Exception {
        JSONObject data = new JSONObject(json);
        JobListing job = new JobListing();

        job.id = data.optString("id", "");
        job.title = data.optString("title", "");
        job.company = data.optString("company", "");
        job.location = data.optString("location", "");
        job.description = data.optString("description", "");
        job.applyUrl = data.optString("applyUrl", "");
        job.sourceUrl = data.optString("sourceUrl", "");
        job.source = data.optString("source", "");
        job.attributionText = data.optString("attributionText", "");
        job.attributionUrl = data.optString("attributionUrl", "");
        job.aiSkillsAnalyzed = data.optBoolean("aiSkillsAnalyzed", false);

        job.aiRequiredSkills = new ArrayList<>();
        JSONArray skills = data.optJSONArray("aiRequiredSkills");

        if (skills != null) {
            for (int i = 0; i < skills.length(); i++) {
                job.aiRequiredSkills.add(skills.getString(i));
            }
        }

        return job;
    }

    private static String errorText(Throwable error) {
        String message = error.getMessage();
        return message == null || message.trim().isEmpty()
                ? error.toString()
                : message;
    }

    private static void completeLoad(
            LoadCallback callback,
            ArrayList<JobListing> jobs,
            String error
    ) {
        MAIN.post(() -> callback.onComplete(jobs, error));
    }
}
