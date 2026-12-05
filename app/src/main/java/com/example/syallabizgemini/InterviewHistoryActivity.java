package com.example.syallabizgemini;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Map;

import io.appwrite.Query;
import io.appwrite.coroutines.CoroutineCallback;
import io.appwrite.services.Account;
import io.appwrite.services.TablesDB;

public class InterviewHistoryActivity extends Activity {

    private static final String DATABASE_ID =
            "6b0c34ac0020c21c73fe";

    private static final String TABLE_ID = "interview_history";

    private static final int PAGE_SIZE = 20;

    private LinearLayout historyContainer;
    private TextView status;
    private Button loadButton;

    private TablesDB database;
    private Account account;

    private String cursor = "";
    private String ownerId = "";

    private boolean loading = false;
    private int displayedCount = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        account = new Account(AppwriteClient.getClient(this));
        database = new TablesDB(AppwriteClient.getClient(this));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.WHITE);
        root.setPadding(dp(16), dp(16), dp(16), dp(16));

        root.setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(
                    dp(16) + insets.getSystemWindowInsetLeft(),
                    dp(16) + insets.getSystemWindowInsetTop(),
                    dp(16) + insets.getSystemWindowInsetRight(),
                    dp(16) + insets.getSystemWindowInsetBottom()
            );
            return insets;
        });

        Button back = new Button(this);
        back.setText("Back to interview");
        back.setAllCaps(false);
        back.setOnClickListener(view -> finish());
        root.addView(back);

        TextView title = makeText("Interview History", 24);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(title);

        status = makeText("Loading history...", 14);
        root.addView(status);

        ScrollView scroll = new ScrollView(this);

        historyContainer = new LinearLayout(this);
        historyContainer.setOrientation(LinearLayout.VERTICAL);

        scroll.addView(historyContainer);

        root.addView(
                scroll,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        0,
                        1
                )
        );

        loadButton = new Button(this);
        loadButton.setText("Load more");
        loadButton.setAllCaps(false);
        loadButton.setOnClickListener(view -> loadNextPage());
        root.addView(loadButton);

        setContentView(root);
        root.requestApplyInsets();

        loadNextPage();
    }

    private void loadNextPage() {
        if (loading) return;

        loading = true;
        loadButton.setEnabled(false);
        status.setText("Loading history...");

        try {
            account.get(new CoroutineCallback<>((user, error) ->
                    runOnUiThread(() -> {
                        if (isFinishing() || isDestroyed()) return;

                        if (error != null || user == null) {
                            showLoadError(
                                    "Could not verify your account. Please retry."
                            );
                            return;
                        }

                        if (!ownerId.isEmpty()
                                && !ownerId.equals(user.getId())) {
                            historyContainer.removeAllViews();
                            displayedCount = 0;
                            cursor = "";
                        }

                        ownerId = user.getId();
                        fetchPage();
                    })
            ));
        } catch (Exception error) {
            showLoadError(errorMessage(error));
        }
    }

    private void fetchPage() {
        ArrayList<String> queries = new ArrayList<>();

        queries.add(Query.orderDesc("$createdAt"));
        queries.add(Query.limit(PAGE_SIZE));

        if (!cursor.isEmpty()) {
            queries.add(Query.cursorAfter(cursor));
        }

        try {
            database.listRows(
                    DATABASE_ID,
                    TABLE_ID,
                    queries,
                    new CoroutineCallback<>((result, error) ->
                            runOnUiThread(() -> {
                                if (isFinishing() || isDestroyed()) return;

                                if (error != null || result == null) {
                                    showLoadError(
                                            error == null
                                                    ? "No response from Appwrite."
                                                    : errorMessage(error)
                                    );
                                    return;
                                }

                                for (int i = 0;
                                     i < result.getRows().size();
                                     i++) {

                                    Map<String, Object> data =
                                            result.getRows().get(i).getData();

                                    // Extra ownership check.
                                    // Appwrite row permissions enforce access.
                                    if (!ownerId.equals(
                                            value(data, "userId"))) {
                                        continue;
                                    }

                                    addHistoryCard(
                                            data,
                                            result.getRows().get(i)
                                                    .getCreatedAt()
                                    );

                                    displayedCount++;
                                }

                                int count = result.getRows().size();

                                if (count > 0) {
                                    cursor = result.getRows()
                                            .get(count - 1)
                                            .getId();
                                }

                                loading = false;

                                status.setText(
                                        displayedCount == 0
                                                ? "No saved interviews yet."
                                                : "Tap an interview to review it."
                                );

                                boolean mayHaveMore =
                                        count == PAGE_SIZE;

                                loadButton.setText("Load more");
                                loadButton.setEnabled(true);
                                loadButton.setVisibility(
                                        mayHaveMore ? View.VISIBLE : View.GONE
                                );
                            })
                    )
            );
        } catch (Exception error) {
            showLoadError(errorMessage(error));
        }
    }

    private void addHistoryCard(
            Map<String, Object> data,
            String createdAt
    ) {
        String jobTitle = value(data, "jobTitle");
        String company = value(data, "jobCompany");

        String interviewStatus =
                "completed".equals(value(data, "status"))
                        ? "Completed"
                        : "In progress";

        Button card = new Button(this);
        card.setAllCaps(false);
        card.setTextColor(Color.rgb(16, 35, 79));

        card.setText(
                (jobTitle.isEmpty() ? "Interview" : jobTitle)
                        + (company.isEmpty() ? "" : "\n" + company)
                        + "\n" + interviewStatus
                        + "\n" + createdAt
        );

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.topMargin = dp(10);
        historyContainer.addView(card, params);

        String historyJson = value(data, "historyJson");

        card.setOnClickListener(view ->
                showTranscript(jobTitle, historyJson)
        );
    }

    private void showTranscript(String title, String historyJson) {
        try {
            JSONArray entries = new JSONArray(historyJson);
            StringBuilder transcript = new StringBuilder();

            for (int i = 0; i < entries.length(); i++) {
                JSONObject entry = entries.getJSONObject(i);

                transcript.append(entry.optString("round", "Round"))
                        .append(" — Attempt ")
                        .append(entry.optInt("attempt", 1))
                        .append("\nQuestion ")
                        .append(entry.optInt("questionNumber", i + 1))
                        .append("\n\n")
                        .append(entry.optString("question"))
                        .append("\n\nYour answer:\n")
                        .append(entry.optString("answer"))
                        .append("\n\nScore: ")
                        .append(entry.optInt("score"))
                        .append("/100")
                        .append("\nFeedback:\n")
                        .append(entry.optString("feedback"))
                        .append("\n\n────────────────\n\n");
            }

            if (entries.length() == 0) {
                transcript.append("No evaluated answers saved yet.");
            }

            TextView content = makeText(transcript.toString(), 16);
            content.setTextIsSelectable(true);
            content.setPadding(dp(20), dp(16), dp(20), dp(16));

            ScrollView scroll = new ScrollView(this);
            scroll.setBackgroundColor(Color.WHITE);
            scroll.addView(content);

            new AlertDialog.Builder(this)
                    .setTitle(title.isEmpty() ? "Interview" : title)
                    .setView(scroll)
                    .setPositiveButton("Close", null)
                    .show();

        } catch (Exception error) {
            Toast.makeText(
                    this,
                    "Could not read this interview's saved history.",
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    private void showLoadError(String message) {
        loading = false;
        status.setText("Could not load history: " + message);

        loadButton.setVisibility(View.VISIBLE);
        loadButton.setEnabled(true);
        loadButton.setText("Retry");
    }

    private TextView makeText(String text, int size) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(Color.rgb(16, 35, 79));
        view.setPadding(0, dp(8), 0, dp(8));
        return view;
    }

    private static String value(
            Map<String, Object> data,
            String key
    ) {
        Object value = data.get(key);
        return value == null ? "" : value.toString();
    }

    private static String errorMessage(Throwable error) {
        String message = error.getMessage();
        return message == null ? "Please try again." : message;
    }

    private int dp(int value) {
        return Math.round(
                value * getResources().getDisplayMetrics().density
        );
    }
}
