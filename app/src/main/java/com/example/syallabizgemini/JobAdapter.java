
package com.example.syallabizgemini;

import com.google.android.flexbox.FlexboxLayout;
import com.google.android.flexbox.FlexWrap;
import java.util.regex.Pattern;
import java.util.LinkedHashMap;
import java.util.Locale;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.view.ViewGroupKt;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

public class JobAdapter extends RecyclerView.Adapter<JobAdapter.Holder> {
    private final Activity activity;

    private final ArrayList<JobListing> jobs = new ArrayList<>();

    public JobAdapter(Activity activity) {
        this.activity = activity;
    }

    public void setJobs(List<JobListing> newJobs) {
        jobs.clear();
        jobs.addAll(newJobs);
        notifyDataSetChanged();
    }

    private int dp(int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }

    private TextView createText(LinearLayout root, int size, int color) {
        TextView view = new TextView(activity);
        view.setTextSize(size);
        view.setTextColor(color);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(9);
        root.addView(view, params);
        return view;
    }

    public static class Holder extends RecyclerView.ViewHolder {

        Button saveButton;
        TextView title;
        TextView company;
        TextView location;
        TextView description;
        TextView attribution;
        Button fullButton;
        Button applyButton;
        Button roadmapButton;

        LinearLayout skillSection;

        public Holder(View itemView, TextView title, TextView company, TextView location, TextView description, TextView attribution, Button fullButton, Button applyButton, Button roadmapButton,LinearLayout skillSection) {
            super(itemView);
            this.title = title;
            this.company = company;
            this.location = location;
            this.description = description;
            this.attribution = attribution;
            this.fullButton = fullButton;
            this.applyButton = applyButton;
            this.roadmapButton = roadmapButton;
            this.skillSection = skillSection;
        }
    }

    @Override
    public Holder onCreateViewHolder(ViewGroup parent, int viewType) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.rgb(32, 37, 70));
        background.setCornerRadius(dp(16));
        background.setStroke(dp(1), Color.rgb(115, 83, 172));
        card.setBackground(background);
        RecyclerView.LayoutParams cardParams = new RecyclerView.LayoutParams(-1, -2);
        cardParams.bottomMargin = dp(12);
        card.setLayoutParams(cardParams);
        TextView title = createText(card, 19, Color.WHITE);
        title.setTypeface(null, Typeface.BOLD);
        TextView company = createText(card, 15, Color.WHITE);
        TextView location = createText(card, 13, Color.LTGRAY);
        TextView description = createText(card, 13, Color.LTGRAY);
        LinearLayout skillSection = new LinearLayout(activity);
        skillSection.setOrientation(LinearLayout.VERTICAL);
        skillSection.setVisibility(View.GONE);
        card.addView(skillSection);
        description.setMaxLines(4);
        TextView attribution = createText(card, 12, Color.rgb(189, 157, 255));
        LinearLayout actions = new LinearLayout(activity);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        card.addView(actions);
        Button fullButton = new Button(activity);
        fullButton.setText("Description");
        fullButton.setAllCaps(false);
        Button applyButton = new Button(activity);
        applyButton.setText("AI Interview");
        applyButton.setAllCaps(false);
        applyButton.setBackgroundTintList(ColorStateList.valueOf(Color.rgb(142, 63, 223)));
        LinearLayout.LayoutParams left = new LinearLayout.LayoutParams(0, dp(48), 1);
        left.rightMargin = dp(8);
        actions.addView(fullButton, left);
        actions.addView(applyButton, new LinearLayout.LayoutParams(0, dp(48), 1));
        Button roadmapButton = new Button(activity);
        roadmapButton.setText("Send to Roadmap");
        roadmapButton.setAllCaps(false);
        roadmapButton.setTextColor(Color.WHITE);
        roadmapButton.setBackgroundTintList(ColorStateList.valueOf(Color.rgb(110,62,180)));
        LinearLayout.LayoutParams roadmapParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,dp(48));
        roadmapParams.topMargin = dp(8);
        card.addView(roadmapButton,roadmapParams);
        Button saveButton = new Button(activity);
        saveButton.setText("Save Job");
        saveButton.setAllCaps(false);
        saveButton.setTextColor(Color.WHITE);
        saveButton.setBackgroundTintList(ColorStateList.valueOf(Color.rgb(73,50,105)));
        LinearLayout.LayoutParams saveParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,dp(48));
        saveParams.topMargin = dp(8);
        card.addView(saveButton,saveParams);
        Holder holder = new Holder(card,title,company,location,description,attribution,fullButton,applyButton,roadmapButton,skillSection);
        holder.saveButton = saveButton;
        return holder;
    }

    private void showOwnedSkills(LinearLayout section, JobListing job){
        section.removeAllViews();
        if(!(activity instanceof JobFilterActivity)){
            section.setVisibility(View.GONE);
            return;
        }
        ArrayList<String> userSkills = JobTagHelper.getTags(activity,R.id.skillTags);
        String jobText = (job.title == null ? "" : job.title)+" "+(job.description==null?"":job.description);
        FlexboxLayout chips = new FlexboxLayout(activity);
        chips.setFlexWrap(FlexWrap.WRAP);

        for(String skill : userSkills){
            if(skill == null || skill.trim().isEmpty()){
                continue;
            }
            String pattern = "(?<![\\p{L}\\p{N}])"+Pattern.quote(skill.trim())+"(?![\\p{L}\\p{N}])";
            boolean mentioned = Pattern.compile(pattern,Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(jobText).find();
            if(!mentioned){
                continue;
            }
            TextView chip = new TextView(activity);
            chip.setText("✓ "+skill);
            chip.setTextColor(Color.WHITE);
            chip.setTextSize(14);
            chip.setPadding(dp(12),dp(7),dp(12),dp(7));
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(Color.rgb(32,93,70));
            bg.setCornerRadius(dp(14));
            chip.setBackground(bg);
            FlexboxLayout.LayoutParams params = new FlexboxLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,ViewGroup.LayoutParams.WRAP_CONTENT);
            params.setMargins( 0,0,dp(8),dp(8));
            chips.addView(chip,params);
        }

        if(chips.getChildCount() == 0){
            section.setVisibility(View.GONE);
            return;
        }
        TextView title = new TextView(activity);
        title.setText("Already Have Skills: ");
        title.setTextColor(Color.WHITE);
        title.setTextSize(13);
        title.setTypeface(null,Typeface.BOLD);
        title.setPadding(0,dp(8),0,dp(8));
        section.addView(title);
        section.addView(chips);
        section.setVisibility((View.VISIBLE));
    }

    @Override
    public void onBindViewHolder(Holder holder, int position) {
        JobListing job = jobs.get(position);
        holder.saveButton.setText(JobStored.isJobSaved(activity,job) ? "Saved":"Save Job");
        holder.saveButton.setOnClickListener(v -> {
            boolean added = JobStored.isJobSaved(activity,job);
            boolean savedNow = JobStored.isJobSaved(activity,job);
            holder.saveButton.setText(savedNow ? "Saved" : "Save Job");
            String message = added ? "Job saved successfully":savedNow?"This job is already saved" : "Unable to save job";
            Toast.makeText(activity,message,Toast.LENGTH_SHORT).show();
        });
        holder.title.setText(job.title);
        holder.company.setText(job.company);
        holder.location.setText(job.location);
        holder.description.setText(job.description.isEmpty() ? "Description not available" : job.description);
        showOwnedSkills(holder.skillSection,job);
        holder.fullButton.setOnClickListener(v -> {
            new AlertDialog.Builder(activity).setTitle(job.title).setMessage(job.description.isEmpty() ? "No description available" : job.description).setPositiveButton("Close", null).show();
        });

        holder.applyButton.setEnabled(true);
        holder.applyButton.setText("AI Interview");
        holder.applyButton.setOnClickListener(v -> {
            Intent intent = new Intent(activity, InterviewActivity.class);

            intent.putExtra("job_id",job.id);
            intent.putExtra("job_title",job.title);
            intent.putExtra("job_company",job.company);
            intent.putExtra("job_description",job.description);
            intent.putExtra("job_location",job.location);
            activity.startActivity(intent);
        });
        holder.roadmapButton.setOnClickListener(v -> {
            Intent intent = new Intent(activity,RoadmapActivity.class);
            intent.putExtra("job_id",job.id);
            intent.putExtra("job_title",job.title);
            intent.putExtra("job_company",job.company);
            intent.putExtra("job_description",job.description);
            intent.putExtra("job_location",job.location);
            intent.putExtra("job_apply_url",job.applyUrl);
            if(activity instanceof JobFilterActivity){
                intent.putStringArrayListExtra("user_skills",JobTagHelper.getTags(activity,R.id.skillTags));
                intent.putStringArrayListExtra("user_education",JobTagHelper.getTags(activity,R.id.educationTags));
                intent.putStringArrayListExtra("user_certificates",JobTagHelper.getTags(activity,R.id.certificateTags));
                intent.putStringArrayListExtra("user_job_fields",JobTagHelper.getTags(activity,R.id.jobFieldTags));
                EditText experienceInput = activity.findViewById(R.id.experienceInput);
                intent.putExtra("user_experience",experienceInput.getText().toString());
            }
            activity.startActivity(intent);
        });

        if (job.attributionText != null && !job.attributionText.isEmpty()) {
            holder.attribution.setVisibility(View.VISIBLE);
            holder.attribution.setText("Source: " + job.attributionText);
            holder.attribution.setOnClickListener(v -> openLink(job.attributionUrl));
        } else {
            holder.attribution.setVisibility(View.GONE);
            holder.attribution.setOnClickListener(null);
        }
    }

    private void openLink(String link) {
        if (link == null){
            return;
        }
        Uri uri = Uri.parse(link);
        String scheme = uri.getScheme();
        if (!"https".equalsIgnoreCase(scheme) && !"http".equalsIgnoreCase(scheme)) {
            return;
        }
        try {
            activity.startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (Exception e) {
            Toast.makeText(activity, "Cannot open link", Toast.LENGTH_SHORT).show();
        }
    }
    @Override
    public int getItemCount() {
        return jobs.size();
    }
}
