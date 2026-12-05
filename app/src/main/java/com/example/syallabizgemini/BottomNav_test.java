package com.example.syallabizgemini;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.content.res.ColorStateList;
import android.widget.ImageButton;

import android.os.Build;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class BottomNav_test extends Activity{


    private static void bottomHighlight(
            View view, boolean isActive) {

        if (!(view instanceof ImageButton)) {
            return;
        }

        ImageButton button = (ImageButton) view;

        int color = isActive
                ? Color.parseColor("#0759BE")
                : Color.parseColor("#405373");

        button.setSelected(isActive);

        button.setImageTintList(
                ColorStateList.valueOf(color)
        );

        button.setBackgroundResource(
                android.R.color.transparent
        );

        if (button.getParent() instanceof ViewGroup) {

            ViewGroup parent = (ViewGroup) button.getParent();

            parent.setBackgroundResource(
                    isActive ? R.drawable.bg_bottom_nav_selected : android.R.color.transparent
            );

            for (int i = 0; i < parent.getChildCount(); i++) {

                View child = parent.getChildAt(i);

                if (child instanceof TextView) {

                    TextView label = (TextView) child;

                    label.setTextColor(color);

                    label.setTypeface(
                            null, isActive ? Typeface.BOLD : Typeface.NORMAL
                    );
                }
            }
        }
    }



    private static void protectFooter(Activity activity) {

        View footer = activity.findViewById(R.id.footerRoot);

        View contentRoot =
                activity.findViewById(android.R.id.content);

        if (footer == null || contentRoot == null) {
            return;
        }

        // Remember the original XML padding
        final int originalLeft = footer.getPaddingLeft();
        final int originalTop = footer.getPaddingTop();
        final int originalRight = footer.getPaddingRight();
        final int originalBottom = footer.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(
                contentRoot,
                (view, insets) -> {

                    // Check if Android keyboard is open
                    boolean keyboardVisible =
                            insets.isVisible(
                                    WindowInsetsCompat.Type.ime()
                            );

                    boolean hideForTyping =
                            activity instanceof AdaptivePracticeActivity
                                    || activity instanceof InterviewActivity;

                    footer.setVisibility(hideForTyping && keyboardVisible ? View.GONE : View.VISIBLE);

                    // Height of Android system navigation bar
                    int systemBottom = 0;

                    // Android 15+ enforces edge-to-edge
                    // for this project's target SDK.
                    if (Build.VERSION.SDK_INT >= 35) {

                        systemBottom = insets.getInsets(
                                WindowInsetsCompat.Type
                                        .navigationBars()
                        ).bottom;
                    }

                    // Move Footer safely above system navigation
                    footer.setPadding(originalLeft, originalTop, originalRight, originalBottom + systemBottom);

                    // Preserve insets for other views
                    return insets;
                }
        );

        // Ask Android to calculate the correct insets
        contentRoot.post(
                () -> ViewCompat.requestApplyInsets(contentRoot)
        );
    }


    public static void setup(Activity activity){
        protectFooter(activity);
        View homepage = activity.findViewById(R.id.homeBottom_test);
        View jobs = activity.findViewById(R.id.jobFilterBottom_test);
        View roadmap = activity.findViewById(R.id.routeMapBottom_test);
        View aiInterview = activity.findViewById(R.id.aiInterviewBottom_test);
        View savedBottom = activity.findViewById(R.id.recordBottom_test);

        if(homepage == null || jobs == null || roadmap == null || aiInterview == null || savedBottom == null){
            return;
        }
        bottomHighlight(homepage,activity instanceof Homepage);
        bottomHighlight(jobs,activity instanceof  JobRequirementsPreviewActivity || activity instanceof JobResultActivity_test);
        bottomHighlight(roadmap,activity instanceof  RoadmapActivity || activity instanceof  AdaptivePracticeActivity);
        bottomHighlight(aiInterview,activity instanceof  InterviewActivity);
        bottomHighlight(savedBottom,activity instanceof RecordActivity);

        homepage.setOnClickListener(v -> {
            if(activity instanceof Homepage){
                return;
            }


            Intent intent = new Intent(activity,Homepage.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            activity.startActivity(intent);

        });

        jobs.setOnClickListener(v -> {

            //current in joblist
            if(activity instanceof  JobRequirementsPreviewActivity){
                return;
            }

            boolean hasResults = JobResultActivity_test.hasOpenedJobList();

            if(!hasResults && activity instanceof JobRequirementsPreviewActivity){
                return;
            }
            Intent intent;
            if(hasResults){

                intent = new Intent(activity,JobRequirementsPreviewActivity.class);
            }else{
                intent = new Intent(activity, JobRequirementsPreviewActivity.class);
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            activity.startActivity(intent);
        });

        roadmap.setOnClickListener(v -> {
            if(activity instanceof  RoadmapActivity){
                return;
            }

            Intent intent = new Intent(activity,RoadmapActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            activity.startActivity(intent);
        });

        aiInterview.setOnClickListener(v -> {
            if(activity instanceof  InterviewActivity){
                return;
            }

            Intent intent = new Intent(activity,InterviewActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            activity.startActivity(intent);
        });

        savedBottom.setOnClickListener(v -> {
            if(activity instanceof RecordActivity){
                return;
            }

            Intent intent = new Intent(activity,RecordActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            activity.startActivity(intent);
        });

        activity.findViewById(R.id.homeNavItem).setOnClickListener(v -> homepage.performClick());

        activity.findViewById(R.id.jobFilterNavItem).setOnClickListener(v -> jobs.performClick());

        activity.findViewById(R.id.roadmapNavItem).setOnClickListener(v -> roadmap.performClick());

        activity.findViewById(R.id.interviewNavItem).setOnClickListener(v -> aiInterview.performClick());

        activity.findViewById(R.id.savedNavItem).setOnClickListener(v -> savedBottom.performClick());
    }
}
