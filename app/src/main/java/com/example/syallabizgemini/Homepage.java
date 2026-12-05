package com.example.syallabizgemini;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.HorizontalScrollView;
import android.content.Intent;

import android.widget.LinearLayout;
import java.util.ArrayList;

import android.widget.TextView;
import android.util.Log;

import io.appwrite.services.Account;
import io.appwrite.coroutines.CoroutineCallback;

import androidx.lifecycle.ViewTreeLifecycleOwner;

import android.widget.ImageView;

import com.bumptech.glide.Glide;

import io.appwrite.services.Storage;

public class Homepage extends Activity{
    private static final String PHOTO_BUCKET_ID =
            "6b0c2b6200140244c95b";

    private int profileLoadRequest = 0;
    @Override
    protected void onCreate(Bundle savedInstanceState){
        super.onCreate(savedInstanceState);

        //load homepage.xml
        setContentView(R.layout.mainpage);

        //setup header
        HeaderTest.setup(this);

        setCarrerSliderArrows();

        //setup footer
        BottomNav_test.setup(this);
        setupFeatureCards();

        setupCareerJobLinks();

        findViewById(R.id.profileButton).setOnClickListener(view -> {
            Intent intent = new Intent(Homepage.this, ProfileActivity.class);
            startActivity(intent);
        });
    }

    private void setupFeatureCards() {
        findViewById(R.id.homeFeatureJobFilter)
                .setOnClickListener(view ->
                        openFeature(JobRequirementsPreviewActivity.class));

        findViewById(R.id.homeFeatureRoutemap)
                .setOnClickListener(view ->
                        openFeature(RoadmapActivity.class));

        findViewById(R.id.homeFeatureInterviewPractice)
                .setOnClickListener(view ->
                        openFeature(InterviewActivity.class));
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadUserName();
    }

    private void loadUserName() {
        final int request = ++profileLoadRequest;

        TextView greeting = findViewById(R.id.homeGreeting);
        ImageView avatar = findViewById(R.id.profileButton);

        // Clear any previous user's photo while refreshing.
        Glide.with(this).clear(avatar);
        avatar.setImageResource(R.drawable.ic_home_avatar);
        greeting.setText("Hello!");

        Account account =
                new Account(AppwriteClient.getClient(this));

        Storage storage =
                new Storage(AppwriteClient.getClient(this));

        try {
            account.get(new CoroutineCallback<>((user, error) -> {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()
                            || request != profileLoadRequest) {
                        return;
                    }

                    if (error != null || user == null) {
                        Log.e(
                                "Appwrite",
                                "Could not load homepage profile",
                                error
                        );
                        return;
                    }

                    // Display the registered name.
                    String name = user.getName();

                    if (name == null || name.trim().isEmpty()) {
                        greeting.setText("Hello!");
                    } else {
                        greeting.setText("Hello! " + name.trim());
                    }

                    // Read the photo reference saved by ProfileActivity.
                    Object storedPhoto =
                            user.getPrefs().getData().get("photoFileId");

                    String fileId = storedPhoto == null
                            ? ""
                            : storedPhoto.toString().trim();

                    // Keep the default avatar if no photo was uploaded.
                    if (fileId.isEmpty()) return;

                    try {
                        storage.getFileDownload(
                                PHOTO_BUCKET_ID,
                                fileId,
                                new CoroutineCallback<>((bytes, photoError) -> {
                                    runOnUiThread(() -> {
                                        if (isFinishing() || isDestroyed()
                                                || request != profileLoadRequest) {
                                            return;
                                        }

                                        if (photoError != null) {
                                            Log.e(
                                                    "Appwrite",
                                                    "Could not load homepage photo",
                                                    photoError
                                            );
                                            return;
                                        }

                                        if (bytes == null || bytes.length == 0) {
                                            Log.e(
                                                    "Appwrite",
                                                    "Homepage photo was empty"
                                            );
                                            return;
                                        }

                                        Glide.with(Homepage.this)
                                                .load(bytes)
                                                .override(256, 256)
                                                .circleCrop()
                                                .placeholder(
                                                        R.drawable.ic_home_avatar
                                                )
                                                .error(
                                                        R.drawable.ic_home_avatar
                                                )
                                                .into(avatar);
                                    });
                                })
                        );
                    } catch (Exception photoError) {
                        Log.e(
                                "Appwrite",
                                "Could not request homepage photo",
                                photoError
                        );
                    }
                });
            }));
        } catch (Exception error) {
            Log.e(
                    "Appwrite",
                    "Could not request homepage profile",
                    error
            );
        }
    }

    public void openFeature(Class<? extends Activity> target){
        Intent intent = new Intent(this,target);
        intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        startActivity(intent);
    }

    private void setupCareerJobLinks(){
        View learnButton = findViewById(R.id.homeLearnButton);
        if(learnButton != null){
            learnButton.setOnClickListener(v -> openJobListing("Data Analyst"));
        }

        LinearLayout careerContainer = findViewById(R.id.careerSliderContainer);
        String[] careerTitles = {"Software Engineer","Data Analyst","Cybersecurity Analyst","Cloud Engineer","AI Engineer","UI/UX Designer"};

        if(careerContainer == null){
            return;
        }

        for(int i=0;i<careerTitles.length && i < careerContainer.getChildCount();i++){
            View card = careerContainer.getChildAt(i);
            String selectedCareer = careerTitles[i];
            card.setOnClickListener(v -> openJobListing(selectedCareer));
        }
    }

    private void openJobListing(String jobTitle){
        Intent intent = new Intent(Homepage.this,JobResultActivity_test.class);

        //pass selected career as desired job
        ArrayList<String> jobs = new ArrayList<>();
        jobs.add(jobTitle);

        intent.putStringArrayListExtra("user_job_fields",jobs);
        intent.putStringArrayListExtra("user_skills",jobs);
        intent.putStringArrayListExtra("user_education",jobs);
        intent.putStringArrayListExtra("user_certificates",jobs);
        intent.putExtra("user_experience","");

        //open a fresh job listing with the chosen title
        startActivity(intent);
    }

    private void setCarrerSliderArrows(){
        HorizontalScrollView slider = findViewById(R.id.mainpage_horizontal_slider);
        View left = findViewById(R.id.sliderArrowLeft);
        View right = findViewById(R.id.sliderArrowRight);
        Runnable updateArrows = () -> {
            if(slider.getChildAt(0) == null){
                left.setVisibility(View.GONE);
                right.setVisibility(View.GONE);
                return;
            }

            left.setVisibility(slider.canScrollHorizontally(-1) ? View.VISIBLE : View.GONE);
            right.setVisibility(slider.canScrollHorizontally(1) ? View.VISIBLE : View.GONE);

        };

        int distance = Math.round(218 * getResources().getDisplayMetrics().density);
        left.setOnClickListener(v -> slider.smoothScrollBy(-distance,0));
        right.setOnClickListener(v -> slider.smoothScrollBy(distance,0));
        slider.setOnScrollChangeListener((v,scrollX,scrollY,oldX,oldY)->{
            updateArrows.run();
        });

        slider.post(updateArrows);
    }



}
