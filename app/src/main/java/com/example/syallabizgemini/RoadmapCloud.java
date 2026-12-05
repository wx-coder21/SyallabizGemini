package com.example.syallabizgemini;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import io.appwrite.Permission;
import io.appwrite.Query;
import io.appwrite.Role;
import io.appwrite.coroutines.CoroutineCallback;
import io.appwrite.exceptions.AppwriteException;
import io.appwrite.services.Account;
import io.appwrite.services.TablesDB;

public final class RoadmapCloud {

    private static final String DATABASE_ID = "6b0c34ac0020c21c73fe";
    private static final String ROADMAP_TABLE = "6b0eceab001bf3153140";
    private static final String PROGRESS_TABLE = "6b0ed0930034fc148970";

    private static final Handler MAIN =
            new Handler(Looper.getMainLooper());

    private final TablesDB database;
    private final String userId;

    public interface Result<T> {
        void onResult(T value, String error);
    }

    private RoadmapCloud(Context context, String userId) {
        this.userId = userId;
        database = new TablesDB(AppwriteClient.getClient(context));
    }

    public String getUserId() {
        return userId;
    }

    public static void connect(
            Context context,
            Result<RoadmapCloud> callback
    ) {
        Context app = context.getApplicationContext();

        try {
            Account account = new Account(AppwriteClient.getClient(app));

            account.get(new CoroutineCallback<>((user, error) -> {
                if (error != null || user == null) {
                    reply(callback, null,
                            "Please log in again. " + message(error));
                    return;
                }

                reply(callback,
                        new RoadmapCloud(app, user.getId()), null);
            }));
        } catch (Exception error) {
            reply(callback, null, message(error));
        }
    }

    public String roadmapId(String jobKey) {
        return makeId("roadmap|" + userId + "|" + jobKey);
    }

    private static String makeId(String value) {
        return UUID.nameUUIDFromBytes(
                value.getBytes(StandardCharsets.UTF_8)
        ).toString();
    }

    private List<String> ownerPermissions() {
        return Arrays.asList(
                Permission.read(Role.user(userId)),
                Permission.update(Role.user(userId)),
                Permission.delete(Role.user(userId))
        );
    }

    public void loadRoadmap(
            String jobKey,
            Result<JSONObject> callback
    ) {
        try {
            database.getRow(
                    DATABASE_ID,
                    ROADMAP_TABLE,
                    roadmapId(jobKey),
                    new CoroutineCallback<>((row, error) -> {
                        if (error != null) {
                            if (hasType(error, "row_not_found")) {
                                // A missing roadmap is not a connection failure.
                                reply(callback, null, null);
                            } else {
                                reply(callback, null, message(error));
                            }
                            return;
                        }

                        if (row == null) {
                            reply(callback, null, "Empty database response.");
                            return;
                        }

                        try {
                            Object raw = row.getData().get("roadmapJson");

                            if (raw == null) {
                                throw new Exception("roadmapJson is missing.");
                            }

                            JSONObject roadmap =
                                    new JSONObject(raw.toString());

                            if (roadmap.optJSONArray("skill_types") == null) {
                                throw new Exception("Saved roadmap is invalid.");
                            }

                            reply(callback, roadmap, null);
                        } catch (Exception parseError) {
                            reply(callback, null, message(parseError));
                        }
                    })
            );
        } catch (Exception error) {
            reply(callback, null, message(error));
        }
    }

    public void saveRoadmap(
            String jobKey,
            String jobTitle,
            String jobCompany,
            JSONObject roadmap,
            Result<JSONObject> callback
    ) {
        Map<String, Object> data = new HashMap<>();
        data.put("userId", userId);
        data.put("jobKey", jobKey);
        data.put("jobTitle", jobTitle == null ? "" : jobTitle);
        data.put("jobCompany", jobCompany == null ? "" : jobCompany);
        data.put("roadmapJson", roadmap.toString());

        try {
            database.createRow(
                    DATABASE_ID,
                    ROADMAP_TABLE,
                    roadmapId(jobKey),
                    data,
                    ownerPermissions(),
                    new CoroutineCallback<>((row, error) -> {
                        if (error == null) {
                            reply(callback, roadmap, null);
                            return;
                        }

                        if (hasType(error, "row_already_exists")) {
                            // Another device may have saved first.
                            // Use that roadmap so section IDs stay consistent.
                            loadRoadmap(jobKey, (existing, loadError) -> {
                                if (loadError != null || existing == null) {
                                    reply(callback, null,
                                            loadError == null
                                                    ? "Could not read the existing roadmap."
                                                    : loadError);
                                    return;
                                }

                                reply(callback, existing, null);
                            });
                            return;
                        }

                        reply(callback, null, message(error));
                    })
            );
        } catch (Exception error) {
            reply(callback, null, message(error));
        }
    }

    public void markPassed(
            String roadmapId,
            String sectionId,
            Result<Boolean> callback
    ) {
        if (roadmapId.isEmpty() || sectionId.isEmpty()) {
            reply(callback, false, "Missing roadmap or section ID.");
            return;
        }

        Map<String, Object> data = new HashMap<>();
        data.put("userId", userId);
        data.put("roadmapId", roadmapId);
        data.put("sectionId", sectionId);

        String progressId = makeId(
                "progress|" + userId + "|" + roadmapId + "|" + sectionId
        );

        try {
            database.createRow(
                    DATABASE_ID,
                    PROGRESS_TABLE,
                    progressId,
                    data,
                    ownerPermissions(),
                    new CoroutineCallback<>((row, error) -> {
                        if (error == null
                                || hasType(error, "row_already_exists")) {
                            reply(callback, true, null);
                        } else {
                            reply(callback, false, message(error));
                        }
                    })
            );
        } catch (Exception error) {
            reply(callback, false, message(error));
        }
    }

    public void loadPassedSections(
            String roadmapId,
            Result<Set<String>> callback
    ) {
        loadProgressPage(
                roadmapId, null, new HashSet<>(), callback
        );
    }

    private void loadProgressPage(
            String roadmapId,
            String cursor,
            Set<String> passed,
            Result<Set<String>> callback
    ) {
        List<String> queries = new ArrayList<>();

        queries.add(Query.equal(
                "roadmapId", Collections.singletonList(roadmapId)
        ));
        queries.add(Query.limit(100));

        if (cursor != null) {
            queries.add(Query.cursorAfter(cursor));
        }

        try {
            database.listRows(
                    DATABASE_ID,
                    PROGRESS_TABLE,
                    queries,
                    new CoroutineCallback<>((result, error) -> {
                        if (error != null || result == null) {
                            reply(callback, null, message(error));
                            return;
                        }

                        for (int i = 0; i < result.getRows().size(); i++) {
                            Object section = result.getRows()
                                    .get(i).getData().get("sectionId");

                            if (section != null) {
                                passed.add(section.toString());
                            }
                        }

                        int count = result.getRows().size();

                        if (count == 100) {
                            String nextCursor =
                                    result.getRows().get(count - 1).getId();

                            loadProgressPage(
                                    roadmapId, nextCursor, passed, callback
                            );
                        } else {
                            reply(callback, passed, null);
                        }
                    })
            );
        } catch (Exception error) {
            reply(callback, null, message(error));
        }
    }

    private static boolean hasType(Throwable error, String type) {
        return error instanceof AppwriteException
                && type.equals(((AppwriteException) error).getType());
    }

    private static String message(Throwable error) {
        return error == null || error.getMessage() == null
                ? "No response received."
                : error.getMessage();
    }

    private static <T> void reply(
            Result<T> callback,
            T value,
            String error
    ) {
        MAIN.post(() -> callback.onResult(value, error));
    }
}
