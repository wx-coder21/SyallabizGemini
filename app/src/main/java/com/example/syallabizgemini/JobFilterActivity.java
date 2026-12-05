package com.example.syallabizgemini;

import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.LinearLayoutManager;
import android.graphics.Color;
import android.content.res.ColorStateList;
import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import android.widget.TextView;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;

import com.google.common.util.concurrent.FutureCallback;
import com.google.firebase.FirebaseApp;
import com.google.firebase.ai.FirebaseAI;
import com.google.firebase.ai.GenerativeModel;
import com.google.firebase.ai.java.GenerativeModelFutures;
import com.google.firebase.ai.type.Content;
import com.google.firebase.ai.type.GenerationConfig;
import com.google.firebase.ai.type.GenerativeBackend;
import com.google.firebase.ai.type.GenerateContentResponse;
import com.google.common.util.concurrent.Futures;
import com.google.firebase.appcheck.FirebaseAppCheck;


import com.google.firebase.FirebaseApp;
import com.google.firebase.appcheck.FirebaseAppCheck;
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Locale;


public class JobFilterActivity extends Activity {

    private JobAdapter jobAdapter;
    private Uri resumePdfUri;
    private TextView resumeAnalysisText;
    private static final int PICK_RESUME = 1001;

    //limit pdf size
    private static final int MAX_PDF_BYTES = 10 * 1024 * 1024;
    private boolean crossMajorMode = false;
    private boolean requestRunning = false;
    private String sessionApiKey = "";
    private String normalCacheKey = null;
    private String crossCacheKey = null;
    private final ArrayList<JobListing> normalResults = new ArrayList<>();
    private final ArrayList<JobListing> crossResults = new ArrayList<>();

    @Override
    protected void onResume() {
        super.onResume();
        Log.d("SYALABIZ_TEST", "STEP 3: Activity resumed");
    }

    @Override
    protected void onDestroy() {
        Log.d("SYALABIZ_TEST", "STEP 4: Activity destroyed");
        super.onDestroy();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState){
        super.onCreate(savedInstanceState);
        sessionApiKey = BuildConfig.HEADCOUNT_API_KEY.trim();

        Log.d("SYALABIZ_TEST", "STEP 1: JobFilterActivity started");

        FirebaseApp.initializeApp(this);

        FirebaseAppCheck appCheck = FirebaseAppCheck.getInstance();

        appCheck.installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
        );

        Log.d("APP_CHECK_TEST", "Debug Provider installed");

        appCheck.getAppCheckToken(true)
                .addOnSuccessListener(token -> {
                    Log.d("APP_CHECK_TEST", "Token request successful");
                })
                .addOnFailureListener(error -> {
                    Log.e("APP_CHECK_TEST", "Token request failed", error);
                });

        setContentView(R.layout.activity_job_filter);
        BottomNav_test.setup(this);

        findViewById(R.id.openRequirementPreviewButton).setOnClickListener(v -> {
            Intent intent = new Intent(JobFilterActivity.this, JobRequirementsPreviewActivity.class);
            startActivity(intent);
        });


        Log.d("SYALABIZ_TEST", "STEP 2: Layout loaded successfully");

        RecyclerView jobRecyclerView = findViewById(R.id.jobRecyclerView);
        jobRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        jobRecyclerView.setNestedScrollingEnabled(false);
        jobAdapter = new JobAdapter(this);
        jobRecyclerView.setAdapter(jobAdapter);
        Button filterButton = findViewById(R.id.filterButton);
        Button crossButton = findViewById(R.id.crossMajorButton);
        Button normalButton = findViewById(R.id.notCrossMajorButton);
        crossMajorMode = false;
        updateMajorButtonColors();
        crossButton.setOnClickListener(v -> {
            if(requestRunning){
                return;
            }
            crossMajorMode = true;
            updateMajorButtonColors();
            jobAdapter.setJobs(new ArrayList<>());
            searchSelectedMode(false);
        });

        normalButton.setOnClickListener(v -> {
            if(requestRunning){
                return;
            }

            crossMajorMode = false;
            updateMajorButtonColors();
            jobAdapter.setJobs(new ArrayList<>());
            searchSelectedMode(false);
        });

        filterButton.setOnClickListener(v -> {
            searchSelectedMode(true);
        });

        resumeAnalysisText = findViewById(R.id.resumeAnalysisText);

        findViewById(R.id.uploadPdfButton).setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.setType("application/pdf");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(intent, PICK_RESUME);
        });

        findViewById(R.id.analyzeResumeButton).setOnClickListener(v -> {
            if(resumePdfUri == null){
                resumeAnalysisText.setText("Please upload one resume in PDF format first!");
                return;
            }
            analyzeResume(resumePdfUri);
        });
        JobTagHelper.bind(this);
    }



    private void updateMajorButtonColors(){
        Button crossButton = findViewById(R.id.crossMajorButton);
        Button normalButton = findViewById(R.id.notCrossMajorButton);
        int activeColor = Color.parseColor("#8734D9");
        int inactiveColor = Color.parseColor("#493269");
        crossButton.setBackgroundTintList(ColorStateList.valueOf(crossMajorMode ? activeColor : inactiveColor));
        normalButton.setBackgroundTintList(ColorStateList.valueOf(crossMajorMode ? inactiveColor : activeColor ));
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data) {
        super.onActivityResult(requestCode,resultCode,data);

        if(requestCode == PICK_RESUME && resultCode == RESULT_OK && data != null && data.getData() != null){
            resumePdfUri = data.getData();
            resumeAnalysisText.setText(
                    "Pdf selected, click for analyze resume"
            );
        }
    }

    private boolean containAnyTag(String text, ArrayList<String> tags){
        if(text == null){
            return false;
        }
        String source = text.toLowerCase(Locale.ROOT);
        for(String tag: tags){
            if(tag == null || tag.trim().isEmpty()){
                continue;
            }
            String keyword = tag.trim().toLowerCase(Locale.ROOT);
            if(source.contains(keyword)){
                return true;
            }
        }
        return false;
    }

    // Fetch jobs only when this mode has no valid cached results, or the user presses Filter.
    private void searchSelectedMode(boolean forceRefresh) {
        if (requestRunning) {
            return;
        }
        final boolean requestedCross = crossMajorMode;
        ArrayList<String> jobFields = JobTagHelper.getTags(this, R.id.jobFieldTags);
        ArrayList<String> skills = JobTagHelper.getTags(this, R.id.skillTags);
        ArrayList<String> education = JobTagHelper.getTags(this, R.id.educationTags);
        ArrayList<String> certificates = JobTagHelper.getTags(this, R.id.certificateTags);
        if (jobFields.isEmpty()) {
            Toast.makeText(this, "Please add a Job Field", Toast.LENGTH_SHORT).show();
            return;
        }
        if (requestedCross && skills.isEmpty() && certificates.isEmpty()) {
            Toast.makeText(this, "Add a Skill or Certificate for Cross Major", Toast.LENGTH_LONG).show();
            return;
        }
        final String cacheKey = requestedCross ? jobFields.toString() + "|" + skills.toString() + "|" + certificates.toString() : jobFields.toString();
        if (!forceRefresh) {
            if (requestedCross && cacheKey.equals(crossCacheKey)) {
                jobAdapter.setJobs(crossResults);
                return;
            }
            if (!requestedCross && cacheKey.equals(normalCacheKey)) {
                jobAdapter.setJobs(normalResults);
                return;
            }
        }
        if (sessionApiKey.isEmpty()) {
            EditText keyInput = new EditText(this);
            keyInput.setSingleLine(true);
            keyInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            new AlertDialog.Builder(this).setTitle("Headcount API Key").setView(keyInput).setPositiveButton("Search", (dialog, which) -> {
                        String key = keyInput.getText().toString().trim();
                        if (key.isEmpty()) {
                            Toast.makeText(this, "API Key required", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        sessionApiKey = key;
                        executeJobSearch(requestedCross, jobFields, skills, education, certificates, cacheKey);
                    }).setNegativeButton("Cancel", null).show();
        } else {
            executeJobSearch(requestedCross, jobFields, skills, education, certificates, cacheKey);
        }
    }

    private void executeJobSearch(boolean requestedCross, ArrayList<String> jobFields, ArrayList<String> skills, ArrayList<String> education, ArrayList<String> certificates, String cacheKey) {
        if (requestRunning){
            return;
        }
        requestRunning = true;
        Button filterButton = findViewById(R.id.filterButton);
        String originalButtonText = filterButton.getText().toString();
        filterButton.setEnabled(false);
        filterButton.setText("Searching...");
        HeadcountAPI.search(this, sessionApiKey, jobFields, skills, education, certificates, requestedCross, new HeadcountAPI.Callback() {
                    @Override
                    public void onSuccess(JSONObject response) {
                        requestRunning = false;
                        filterButton.setEnabled(true);
                        filterButton.setText(originalButtonText);

                        ArrayList<JobListing> realJobs = HeadcountAPI.parseJobs(response);
                        int displayedCount;

                        if (requestedCross) {
                            crossResults.clear();
                            ArrayList<String> transferableTags = new ArrayList<>(skills);
                            transferableTags.addAll(certificates);
                            for (JobListing job : realJobs) {
                                boolean originalField = containAnyTag(job.title, jobFields);
                                boolean relatedSkill = containAnyTag(job.title + " " + job.description, transferableTags);
                                if (!originalField && relatedSkill) {
                                    crossResults.add(job);
                                }
                            }
                            crossCacheKey = cacheKey;
                            displayedCount = crossResults.size();
                            if (crossMajorMode) {
                                jobAdapter.setJobs(crossResults);
                            }
                        } else {
                            normalResults.clear();
                            normalResults.addAll(realJobs);
                            normalCacheKey = cacheKey;
                            displayedCount = normalResults.size();
                            if (!crossMajorMode) {
                                jobAdapter.setJobs(normalResults);
                            }
                        }
                        Log.d("JOB_FILTER", "Mode=" + (requestedCross ? "Cross Major" : "Not Cross Major") + " | Returned=" + realJobs.size() + " | Displayed=" + displayedCount);
                        if (displayedCount == 0 && requestedCross) {
                            Toast.makeText(JobFilterActivity.this, "No weakly-related jobs in this batch. Try broader Skills.", Toast.LENGTH_LONG).show();
                        } else {
                            Toast.makeText(JobFilterActivity.this, displayedCount + " jobs displayed", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onError(String message) {
                        requestRunning = false;
                        filterButton.setEnabled(true);
                        filterButton.setText(originalButtonText);

                        if (message != null && message.contains("401")) {
                            sessionApiKey = "";
                        }

                        Log.e("HEADCOUNT", "Search failed: " + message);
                        Toast.makeText(JobFilterActivity.this, "Search failed: " + message, Toast.LENGTH_LONG).show();
                    }
                }
        );
    }

    private void filterDisplayedJobButton(){
        View filterIcon = findViewById(R.id.resultFilterButton);
        ArrayList<JobListing> originalJobs = crossMajorMode ? crossResults : normalResults;
        if(originalJobs.isEmpty()){
            Toast.makeText(this,"Please search for jobs first!",Toast.LENGTH_SHORT).show();
            return;
        }
    }

    private void autoFillTags(JSONArray values,int inputId,int buttonId,int tagsId){
        if(values == null){
            return;
        }
        EditText input = findViewById(inputId);
        Button addButton = findViewById(buttonId);
        ArrayList<String> existingTags = JobTagHelper.getTags(this,tagsId);

        for(int i=0;i< values.length();i++){
            String value = values.optString(i,"").trim();

            if(value.isEmpty()){
                continue;
            }
            boolean exist = false;
            for(String existing: existingTags){
                exist = true;
                break;
            }
            if(exist){
                continue;
            }
            input.setText(value);
            addButton.performClick();
            existingTags.add(value);
        }
    }

    public void analyzeResume(Uri pdfUri){
        resumeAnalysisText.setText("Analyzing resume....");

        new Thread(() -> {
            try{
                byte[] pdfBytes;
                try (InputStream input = getContentResolver().openInputStream(pdfUri)){
                    if(input == null){
                        throw new IOException("Can't open PDF");
                    }
                    ByteArrayOutputStream output = new ByteArrayOutputStream();
                    byte[] buffer = new byte[8192];
                    int count;
                    while ((count = input.read(buffer)) != -1){
                        if(output.size() + count > MAX_PDF_BYTES){
                            throw new IOException("PDF exceed limit of 10MB");
                        }
                        output.write(buffer,0,count);
                    }
                    pdfBytes = output.toByteArray();
                }

                GenerationConfig.Builder config = new GenerationConfig.Builder();
                config.responseMimeType = "application/json";
                GenerativeModel ai = FirebaseAI.getInstance(GenerativeBackend.googleAI()).generativeModel("gemini-3.8-flash",config.build());
                GenerativeModelFutures model = GenerativeModelFutures.from(ai);
                Content prompt = new Content.Builder().addInlineData(pdfBytes,"application/pdf").addText(
                        "Analyze this resume and return only a JSON object."
                        +"Use exactly these key: "
                        +"job_fields,skills,education,certificates,experience. "
                        +"The first four values must be arrays of strings."
                        +"Experience must be short string"
                        +"For job_fields,include only job titles explicitly"
                        +"mentioned in the resume, not guessed desired jobs"
                        +"Extract only facts supported by the PDF. "
                        +"Use empty arrays or an empty string when missing"
                        +"Dont invent qualifications or include contact details."
                ).build();
                Futures.addCallback(model.generateContent(prompt), new FutureCallback<GenerateContentResponse>() {
                            @Override
                            public void onSuccess(GenerateContentResponse result) {
                                try{
                                    String text = result.getText();
                                    if(text == null || text.trim().isEmpty()){
                                        resumeAnalysisText.setText("No information found");
                                        return;
                                    }
                                    JSONObject json = new JSONObject(text);
                                    autoFillTags(json.optJSONArray("job_fields"),R.id.jobFieldInput,R.id.addJobFieldButton,R.id.jobFieldTags);
                                    autoFillTags(json.optJSONArray("job_skills"),R.id.skillInput,R.id.addSkillButton,R.id.skillTags);
                                    autoFillTags(json.optJSONArray("education"),R.id.educationInput,R.id.addEducationButton,R.id.educationTags);
                                    autoFillTags(json.optJSONArray("certificates"),R.id.certificateInput,R.id.addCertificateButton,R.id.certificateTags);

                                    EditText experience = findViewById(R.id.experienceInput);
                                    String experienceText = json.optString("experience","").trim();

                                    if(!experienceText.isEmpty()){
                                        experience.setText(experienceText);
                                    }

                                    resumeAnalysisText.setText("Resume analyzed success, requirements auto-filled!");
                                }catch (Exception e){
                                    resumeAnalysisText.setText("Failed to analyze resume result: "+e.getMessage());
                                }

                            }

                            @Override
                            public void onFailure(Throwable error) {
                                resumeAnalysisText.setText("Resume analysis failed: "+ error.getMessage());
                            }
                        }, command -> runOnUiThread(command)
                );
            }catch (Exception e){
                runOnUiThread(() ->
                        resumeAnalysisText.setText(
                                "Cannot Extract PDF: "+e.getMessage()
                        )
                );
            }
        }).start();
    }
}