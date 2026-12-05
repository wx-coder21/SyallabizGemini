
package com.example.syallabizgemini;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.flexbox.FlexboxLayout;
import com.google.android.flexbox.FlexWrap;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Locale;

public class JobResultActivity_test extends Activity {

    //store whether joblist is navigated current or not
    private static boolean hasOpenedJobList = false;

    private ArrayList<String> skills;
    private ArrayList<String> jobFields;
    private ArrayList<String> education;
    private ArrayList<String> certificates;

    private String experience = "";
    private String apiKey = "";

    private boolean crossMajor = false;
    private boolean searching = false;
    private boolean normalLoaded = false;
    private boolean crossLoaded = false;

    public static boolean hasOpenedJobList(){
        return hasOpenedJobList;
    }

    private final ArrayList<JobListing> normalResults = new ArrayList<>();

    private final ArrayList<JobListing> crossResults = new ArrayList<>();

    private JobFilteredAdapter_test adapter;
    private TextView status;
    private TextView selectedJob;

    @Override
    protected void onResume() {
        super.onResume();
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    @Override
    protected void onDestroy(){
        if(isFinishing()){
            hasOpenedJobList = false;
        }
        super.onDestroy();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.job_filtered_test);

        //mark job list as navigated after press filter job
        hasOpenedJobList = true;
        BottomNav_test.setup(this);

        // Receive requirements
        skills = readList("user_skills");
        jobFields = readList("user_job_fields");
        education = readList("user_education");
        certificates = readList("user_certificates");

        String incoming = getIntent().getStringExtra("user_experience");

        experience = incoming == null ? "" : incoming;

        apiKey = BuildConfig.HEADCOUNT_API_KEY.trim();

        status = findViewById(R.id.jobFilteredStatus);
        selectedJob = findViewById(R.id.jobFilteredSelectedJob);

        selectedJob.setText(
                TextUtils.join(", ", jobFields)
        );

        // RecyclerView setup
        RecyclerView list =
                findViewById(R.id.jobFilteredRecyclerView);

        list.setLayoutManager(
                new LinearLayoutManager(this)
        );

        adapter = new JobFilteredAdapter_test(
                this,
                skills,
                jobFields,
                education,
                certificates,
                experience
        );

        list.setAdapter(adapter);

        showSkillTags();

        // Back
        findViewById(R.id.jobFilteredBack).setOnClickListener(v -> {
            String[] menu = {
                    "Edit Requirements",
                    "Saved Jobs",
                    "Home"
            };

            new AlertDialog.Builder(this)
                    .setTitle("Syallabiz")
                    .setItems(menu, (dialog, index) -> {

                        if (index == 0) {

                            hasOpenedJobList = false;
                            finish();

                        } else if (index == 1) {

                            startActivity(new android.content.Intent(
                                    this, RecordActivity.class
                            ));

                        } else {

                            startActivity(new android.content.Intent(
                                    this, Homepage.class
                            ));
                        }
                    })
                    .show();
        });

        // Saved Jobs
        findViewById(R.id.jobFilteredSavedSelector)
                .setOnClickListener(v -> chooseSavedJob());

        // Filter menu
        findViewById(R.id.jobFilteredFilterIcon)
                .setOnClickListener(v -> showFilterOptions());

        // Search automatically when opening page
        search(false);
    }

    private ArrayList<String> readList(String key) {
        ArrayList<String> result =
                getIntent().getStringArrayListExtra(key);

        return result == null
                ? new ArrayList<>()
                : result;
    }

    private int dp(int n) {
        return Math.round(
                n * getResources()
                        .getDisplayMetrics().density
        );
    }


    private void showSkillTags() {

        FlexboxLayout container =
                findViewById(R.id.jobFilteredSkillTags);

        container.removeAllViews();

        ArrayList<String> values = new ArrayList<>();

        for (String entry : skills) {

            if (entry == null) continue;

            for (String part : entry.split("[,，;；\\n]")) {

                String skill = part.trim();

                if (!skill.isEmpty()) {
                    values.add(skill);
                }
            }
        }

        TextView text = new TextView(this);

        text.setText(
                values.isEmpty()
                        ? "No skills entered"
                        : TextUtils.join(", ", values)
        );

        text.setTextSize(16);
        text.setTypeface(
                null, android.graphics.Typeface.BOLD
        );
        text.setTextColor(0xFF10234F);

        container.addView(text);
    }


    private void showFilterOptions() {
        String[] options = {
                "Normal Jobs",
                "Cross Major",
                "Search Again",
                "Retry AI Skills"
        };

        new AlertDialog.Builder(this)
                .setTitle("Filter Options")
                .setItems(options, (dialog, index) -> {
                    if (searching) return;

                    if (index == 0) {
                        crossMajor = false;
                    }

                    if (index == 1) {
                        crossMajor = true;
                    }

                    if (index == 3) {

                        display(
                                crossMajor ? crossResults : normalResults
                        );

                        return;
                    }

                    search(index == 2);
                })
                .show();
    }

    private void chooseSavedJob() {
        if (searching) return;

        ArrayList<JobListing> saved = JobStored.getSavedJobs(this);

        if (saved.isEmpty()) {
            new AlertDialog.Builder(this).setTitle("Saved Jobs").setMessage("No saved jobs yet. Save a job first.").setPositiveButton("OK", null).show();
            return;
        }

        String[] options = new String[saved.size()];

        for (int i = 0; i < saved.size(); i++) {
            options[i] = saved.get(i).title
                    + " · " + saved.get(i).company;
        }

        new AlertDialog.Builder(this)
                .setTitle("Choose a Saved Job")
                .setItems(options, (dialog, index) -> {
                    JobListing chosen = saved.get(index);

                    jobFields.clear();
                    jobFields.add(chosen.title);

                    selectedJob.setText(chosen.title);

                    adapter.setJobFields(jobFields);

                    // Reset search cache
                    normalLoaded = false;
                    crossLoaded = false;
                    crossMajor = false;

                    search(false);
                })
                .show();
    }

    private boolean containsAny(
            String text,
            ArrayList<String> keywords) {

        String source = text == null ? "" : text.toLowerCase(Locale.ROOT);

        for (String word : keywords) {
            if (word != null && !word.trim().isEmpty() && source.contains(word.trim().toLowerCase(Locale.ROOT))) {
                return true;
            }
        }

        return false;
    }


    private int aiDisplayVersion = 0;

    private void display(ArrayList<JobListing> jobs) {

        final int version = ++aiDisplayVersion;

        // Immediately display real Headcount jobs
        adapter.setJobs(jobs);

        String mode = crossMajor
                ? "Cross Major"
                : "Normal";

        String summary = mode + " · " + jobs.size() + " jobs found";

        status.setText(summary);

        if (jobs.isEmpty()) {
            return;
        }

        // Analyze selected jobs only, not every card
        JobSkillAI.analyze(
                this,
                jobs,
                (analyzedCount, success) -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    // Ignore an outdated search result
                    if (version != aiDisplayVersion) {
                        return;
                    }

                    // Refresh RecyclerView to display AI tags
                    adapter.notifyDataSetChanged();

                    if (success) {

                        status.setText(
                                summary + " · AI reviewed " + analyzedCount + " jobs"
                        );

                    } else {

                        status.setText(
                                summary + " · Some AI skill tags unavailable"
                        );
                    }
                }
        );
    }


    // Fallback when API Key is missing
    private void askForApiKey() {
        EditText input = new EditText(this);

        input.setSingleLine(true);
        input.setInputType(
                InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_VARIATION_PASSWORD
        );

        new AlertDialog.Builder(this)
                .setTitle("Headcount API Key")
                .setMessage("No API Key was found in this build.")
                .setView(input)
                .setPositiveButton("Search", (dialog, which) -> {
                    apiKey = input.getText()
                            .toString().trim();

                    search(true);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void search(boolean refresh) {

        if (searching) return;

        if (jobFields.isEmpty()) {
            status.setText(
                    "Please enter a Desired Job on the previous page."
            );
            return;
        }

        if (crossMajor
                && skills.isEmpty()
                && certificates.isEmpty()) {

            adapter.setJobs(new ArrayList<>());

            status.setText(
                    "Cross Major needs at least one Skill or Certificate."
            );
            return;
        }

        // Cached Normal results
        if (!refresh && !crossMajor && normalLoaded) {
            display(normalResults);
            return;
        }

        // Cached Cross Major results
        if (!refresh && crossMajor && crossLoaded) {
            display(crossResults);
            return;
        }

        if (apiKey.isEmpty()) {
            status.setText("API Key missing");
            askForApiKey();
            return;
        }

        searching = true;

        final boolean requestCross = crossMajor;

        status.setText(
                requestCross
                        ? "Searching Cross Major jobs..."
                        : "Searching jobs..."
        );

        adapter.setJobs(new ArrayList<>());

        HeadcountAPI.search(
                this,
                apiKey,
                jobFields,
                skills,
                education,
                certificates,
                requestCross,

                new HeadcountAPI.Callback() {

                    @Override
                    public void onSuccess(JSONObject response) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        searching = false;

                        ArrayList<JobListing> returned =
                                HeadcountAPI.parseJobs(response);

                        if (requestCross) {
                            crossResults.clear();

                            ArrayList<String> transferable =
                                    new ArrayList<>(skills);

                            transferable.addAll(certificates);

                            for (JobListing job : returned) {

                                boolean targetTitle = containsAny(
                                        job.title,
                                        jobFields
                                );

                                boolean usesSkill = containsAny(
                                        job.title + " " + job.description,
                                        transferable
                                );

                                if (!targetTitle && usesSkill) {
                                    crossResults.add(job);
                                }
                            }

                            crossLoaded = true;
                            display(crossResults);

                        } else {
                            normalResults.clear();
                            normalResults.addAll(returned);

                            normalLoaded = true;
                            display(normalResults);
                        }
                    }

                    @Override
                    public void onError(String message) {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        searching = false;

                        status.setText(
                                "Search failed: " + message
                        );

                        if (message != null
                                && message.contains("401")) {
                            apiKey = "";
                        }
                    }
                }
        );
    }
}
