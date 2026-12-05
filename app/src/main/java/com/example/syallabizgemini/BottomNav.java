package com.example.syallabizgemini;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.ViewGroup;
import android.widget.TextView;
import android.view.ViewGroup;
import android.widget.ImageView;

import org.w3c.dom.Text;

public class BottomNav {
    private static void bottomHighlight(View view, boolean isActive){

        if(isActive){
            view.setBackgroundResource(R.drawable.bg_bottom_nav_selected);
        }else{
            view.setBackgroundResource(0);
        }

        if(view instanceof  TextView){
            TextView text = (TextView) view;
            text.setTextColor(Color.WHITE);
            text.setTypeface(null, isActive ? Typeface.BOLD : Typeface.NORMAL);
            text.setCompoundDrawableTintList(android.content.res.ColorStateList.valueOf(Color.WHITE));
        }

        if(view instanceof ViewGroup){
            ViewGroup group = (ViewGroup) view;
            for(int i=0;i < group.getChildCount(); i++){
                View child = group.getChildAt(i);
                if(child instanceof ImageView){
                    ImageView icon = (ImageView) child;
                    icon.setColorFilter(Color.WHITE);
                }

                if(child instanceof TextView){
                    TextView text = (TextView)  child;
                    text.setTextColor(Color.WHITE);
                    text.setTypeface(null,isActive ? Typeface.BOLD : Typeface.NORMAL);
                }

            }
        }
    }
    public static void setup(Activity activity){
        View jobs = activity.findViewById(R.id.jobFilterBottom);
        View roadmap = activity.findViewById(R.id.routeMapBottom);
        View aiInterview = activity.findViewById(R.id.aiInterviewBottom);
        View savedBottom = activity.findViewById(R.id.recordBottom);

        if(jobs == null || roadmap == null || aiInterview == null || savedBottom == null){
            return;
        }

        bottomHighlight(jobs,activity instanceof  JobFilterActivity);
        bottomHighlight(roadmap,activity instanceof  RoadmapActivity || activity instanceof  AdaptivePracticeActivity);
        bottomHighlight(aiInterview,activity instanceof  InterviewActivity);
        bottomHighlight(savedBottom,activity instanceof RecordActivity);

        jobs.setOnClickListener(v -> {
            if(activity instanceof  JobFilterActivity){
                return;
            }


            Intent intent = new Intent(activity,JobFilterActivity.class);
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
    }
}
