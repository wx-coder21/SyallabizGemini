
package com.example.syallabizgemini;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Locale;

public class RecordActivity extends Activity {

    private SavedJobAdapter adapter;

    private EditText searchInput;
    private TextView countText;
    private TextView emptyState;

    private boolean sortByTitle = false;
    private boolean loadingSavedJobs = false;
    private String savedJobsError = null;
    private int savedJobsRequest = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.storage);

        HeaderTest.setup(this);
        BottomNav_test.setup(this);

        searchInput =
                findViewById(R.id.savedSearchInput);

        countText =
                findViewById(R.id.savedJobsCount);

        emptyState =
                findViewById(R.id.savedJobsEmptyState);

        RecyclerView recyclerView =
                findViewById(R.id.savedJobsRecyclerView);

        recyclerView.setLayoutManager(
                new LinearLayoutManager(this)
        );

        adapter = new SavedJobAdapter(
                this,
                this::refreshSavedJobs
        );

        recyclerView.setAdapter(adapter);

        // Search saved jobs
        searchInput.addTextChangedListener(
                new TextWatcher() {

                    @Override
                    public void beforeTextChanged(
                            CharSequence s,
                            int start,
                            int count,
                            int after) {}

                    @Override
                    public void onTextChanged(
                            CharSequence s,
                            int start,
                            int before,
                            int count) {

                        refreshSavedJobs();
                    }

                    @Override
                    public void afterTextChanged(
                            Editable s) {}
                }
        );

        // Sorting menu
        findViewById(R.id.savedFilterButton)
                .setOnClickListener(v -> showSortMenu());

        refreshSavedJobs();
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (adapter != null) {
            loadSavedJobsFromCloud();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();

        // Ignore an unfinished request after leaving this screen.
        savedJobsRequest++;
    }

    private String safe(String text) {
        return text == null ? "" : text;
    }

    private void showSortMenu() {

        String[] options = {
                "Newest first",
                "Job title A-Z"
        };

        new AlertDialog.Builder(this)
                .setTitle("Sort Saved Jobs")
                .setSingleChoiceItems(
                        options,
                        sortByTitle ? 1 : 0,
                        (dialog, index) -> {

                            sortByTitle = index == 1;

                            dialog.dismiss();

                            refreshSavedJobs();
                        }
                )
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void loadSavedJobsFromCloud() {
        final int request = ++savedJobsRequest;

        loadingSavedJobs = true;
        savedJobsError = null;

        // Clear only the temporary list, not the Appwrite rows.
        JobStored.clearSavedJobs(this);
        adapter.setJobs(new ArrayList<>());

        countText.setText("Loading saved jobs...");
        emptyState.setText("Loading your saved jobs...");
        emptyState.setVisibility(View.VISIBLE);
        emptyState.setOnClickListener(null);

        SavedJobCloud.load(this, (jobs, error) -> {
            if (isFinishing() || isDestroyed()
                    || request != savedJobsRequest) {
                return;
            }

            loadingSavedJobs = false;

            if (error != null) {
                savedJobsError = error;

                countText.setText("Could not load saved jobs");
                emptyState.setText(
                        "Could not load saved jobs:\n"
                                + error
                                + "\n\nTap here to retry."
                );
                emptyState.setVisibility(View.VISIBLE);
                emptyState.setOnClickListener(v -> loadSavedJobsFromCloud());
                return;
            }

            // Restore the temporary list using the database results.
            JobStored.clearSavedJobs(this);

            for (JobListing job : jobs) {
                JobStored.savejob(this, job);
            }

            emptyState.setOnClickListener(null);
            refreshSavedJobs();
        });
    }

    private void refreshSavedJobs() {

        if (loadingSavedJobs || savedJobsError != null) {
            return;
        }

        // Read actual saved jobs
        ArrayList<JobListing> saved =
                JobStored.getSavedJobs(this);

        // Sort
        if (sortByTitle) {

            Collections.sort(saved,
                    Comparator.comparing(job ->
                            safe(job.title)
                                    .toLowerCase(Locale.ROOT)
                    )
            );

        } else {

            // Newest jobs first
            Collections.reverse(saved);
        }

        String keyword = searchInput
                .getText()
                .toString()
                .trim()
                .toLowerCase(Locale.ROOT);

        ArrayList<JobListing> filtered =
                new ArrayList<>();

        for (JobListing job : saved) {

            String searchable = (
                    safe(job.title) + " " +
                            safe(job.company) + " " +
                            safe(job.description)
            ).toLowerCase(Locale.ROOT);

            if (keyword.isEmpty()
                    || searchable.contains(keyword)) {

                filtered.add(job);
            }
        }

        // Update visible cards
        adapter.setJobs(filtered);

        countText.setText(
                filtered.size() + " of "
                        + saved.size()
                        + " saved jobs"
        );

        // Empty state
        if (filtered.isEmpty()) {

            emptyState.setVisibility(View.VISIBLE);

            emptyState.setText(
                    saved.isEmpty()
                            ? "No saved jobs yet.\nSave jobs from Job Filtered."
                            : "No matching saved jobs."
            );

        } else {

            emptyState.setVisibility(View.GONE);
        }
    }
}
