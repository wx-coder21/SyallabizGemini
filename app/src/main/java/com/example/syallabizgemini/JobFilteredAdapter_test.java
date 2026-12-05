
package com.example.syallabizgemini;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import com.google.android.flexbox.FlexboxLayout;
import com.google.android.flexbox.FlexWrap;
import java.util.Locale;

import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class JobFilteredAdapter_test extends RecyclerView.Adapter<JobFilteredAdapter_test.Holder> {

    private final Activity activity;

    private final ArrayList<JobListing> jobs =
            new ArrayList<>();

    private final ArrayList<String> skills;
    private final ArrayList<String> jobFields;
    private final ArrayList<String> education;
    private final ArrayList<String> certificates;

    private final String experience;

    public JobFilteredAdapter_test(
            Activity activity,
            ArrayList<String> skills,
            ArrayList<String> jobFields,
            ArrayList<String> education,
            ArrayList<String> certificates,
            String experience) {

        this.activity = activity;
        this.skills = new ArrayList<>(skills);
        this.jobFields = new ArrayList<>(jobFields);
        this.education = new ArrayList<>(education);
        this.certificates = new ArrayList<>(certificates);
        this.experience = experience == null ? "" : experience;
    }

    public void setJobFields(ArrayList<String> updated) {
        jobFields.clear();
        jobFields.addAll(updated);
    }

    public void setJobs(List<JobListing> updated) {
        jobs.clear();
        jobs.addAll(updated);
        notifyDataSetChanged();
    }

    static class Holder extends RecyclerView.ViewHolder {

        final TextView title;

        final TextView company;
        final TextView location;
        final TextView learningHint;
        final FlexboxLayout skillTags;
        final TextView description;
        final TextView source;
        final TextView route;
        final TextView interview;
        final TextView save;

        Holder(View card) {
            super(card);

            title = card.findViewById(R.id.cardJobTitle);
            company = card.findViewById(R.id.cardJobCompany);
            location = card.findViewById(R.id.cardJobLocation);
            learningHint = card.findViewById(R.id.cardLearningHint);
            skillTags = card.findViewById(R.id.cardKnownSkills);
            description = card.findViewById(R.id.cardJobDescription);
            source = card.findViewById(R.id.cardJobAttribution);
            route = card.findViewById(R.id.cardRouteButton);
            interview = card.findViewById(R.id.cardInterviewButton);
            save = card.findViewById(R.id.cardSaveButton);
        }
    }

    @Override
    public Holder onCreateViewHolder(
            ViewGroup parent,
            int viewType) {

        View card = LayoutInflater.from(
                parent.getContext()
        ).inflate(
                R.layout.item_jobfiltered_test,
                parent,
                false
        );

        return new Holder(card);
    }

    private String safe(String text) {
        return text == null ? "" : text.trim();
    }

    private void openUrl(String url) {
        String value = safe(url);

        if (!value.startsWith("https://") && !value.startsWith("http://")) {
            return;
        }

        try {
            activity.startActivity(new Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse(value)
            ));
        } catch (Exception e) {
            Toast.makeText(
                    activity,
                    "Cannot open source link",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }


    private int dp(int value) {
        return Math.round(
                value * activity.getResources()
                        .getDisplayMetrics().density
        );
    }

    private String normalize(String text) {

        return safe(text)
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]", "");
    }

    private boolean userHasSkill(String skillName) {

        String target = normalize(skillName);

        for (String entered : skills) {

            if (entered == null) continue;

            String[] parts =
                    entered.split("[,，;；\\n]");

            for (String part : parts) {

                if (normalize(part).equals(target)) {
                    return true;
                }
            }
        }

        return false;
    }

    //show tag when gemini return matched tags
    private void showAiSkillTags(
            Holder holder, JobListing job) {

        // Clear old tags due to RecyclerView reuse
        holder.skillTags.removeAllViews();
        holder.learningHint.setVisibility(View.GONE);

        // No AI skills: hide the whole area
        if (job.aiRequiredSkills.isEmpty()) {

            holder.skillTags.setVisibility(View.GONE);
            return;
        }

        holder.skillTags.setVisibility(View.VISIBLE);
        holder.skillTags.setFlexWrap(FlexWrap.WRAP);

        int missing = 0;

        for (String skill : job.aiRequiredSkills) {

            boolean owned = userHasSkill(skill) || JobSkillProgress.isCompleted(activity, job, skill);

            if (!owned) {
                missing++;
            }

            TextView chip = new TextView(activity);

            chip.setText(skill);
            chip.setTextSize(12);
            chip.setPadding(
                    dp(12), dp(7), dp(12), dp(7)
            );

            if (owned) {

                chip.setTextColor(0xFF0759BE);
                chip.setBackgroundResource(
                        R.drawable.bg_tag_blue_soft
                );

            } else {

                chip.setTextColor(0xFF666E7C);
                chip.setBackgroundResource(
                        R.drawable.bg_tag_grey_soft
                );
            }

            FlexboxLayout.LayoutParams params =
                    new FlexboxLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                    );

            params.setMargins(0, 0, dp(7), dp(7));

            holder.skillTags.addView(chip, params);
        }

        if (missing > 0) {

            holder.learningHint.setVisibility(View.VISIBLE);

            holder.learningHint.setText("Complete the corresponding Roadmap " + "training to develop missing skills."
            );
        }
    }

    @Override
    public void onBindViewHolder(Holder holder, int position) {
        JobListing job = jobs.get(position);

        holder.title.setText(safe(job.title)+" . "+safe(job.title));

        holder.company.setText(
                safe(job.company).isEmpty()
                        ? "Company not specified"
                        : safe(job.company)
        );

        holder.location.setText(
                safe(job.location).isEmpty() ? "Location not specified" : safe(job.location)
        );


        holder.description.setText(
                safe(job.description).isEmpty()
                        ? "Description not available"
                        : safe(job.description)
        );
        showAiSkillTags(holder, job);

        // Full description when clicked
        holder.description.setOnClickListener(v -> {
            new AlertDialog.Builder(activity)
                    .setTitle(safe(job.title))
                    .setMessage(
                            safe(job.description).isEmpty()
                                    ? "No description available"
                                    : safe(job.description)
                    )
                    .setPositiveButton("Close", null)
                    .show();
        });

        // Source attribution when required
        if (!safe(job.attributionText).isEmpty()) {
            holder.source.setVisibility(View.VISIBLE);
            holder.source.setText(
                    "Source: " + job.attributionText
            );
            holder.source.setOnClickListener(
                    v -> openUrl(job.attributionUrl)
            );
        } else {
            holder.source.setVisibility(View.GONE);
            holder.source.setOnClickListener(null);
        }

        // Save Job
        holder.save.setText(JobStored.isJobSaved(activity, job) ? "Saved" : "Save Job");

        // Reset the button when this holder is bound to a job.
        holder.save.setTag(job);
        holder.save.setEnabled(true);

        holder.save.setOnClickListener(v -> {
            holder.save.setEnabled(false);
            holder.save.setText("Saving...");

            SavedJobCloud.save(activity, job, (newlySaved, error) -> {
                if (activity.isFinishing() || activity.isDestroyed()) {
                    return;
                }

                // RecyclerView may have reused this button for another job.
                boolean stillShowingThisJob = holder.save.getTag() == job;

                if (error != null) {
                    if (stillShowingThisJob) {
                        holder.save.setEnabled(true);
                        holder.save.setText("Save Job");
                    }

                    Toast.makeText(
                            activity,
                            "Could not save: " + error,
                            Toast.LENGTH_LONG
                    ).show();

                    return;
                }

                // Keep the existing screen's temporary list updated.
                JobStored.savejob(activity, job);

                if (stillShowingThisJob) {
                    holder.save.setEnabled(true);
                    holder.save.setText("Saved");
                }

                Toast.makeText(
                        activity,
                        newlySaved ? "Job saved to your account" : "Already saved",
                        Toast.LENGTH_SHORT
                ).show();
            });
        });

        // Interview
        holder.interview.setOnClickListener(v -> {Intent intent = new Intent(activity, InterviewActivity.class);
            intent.putExtra("job_id", job.id);
            intent.putExtra("job_title", job.title);
            intent.putExtra("job_company", job.company);
            intent.putExtra("job_description", job.description);
            intent.putExtra("job_location", job.location);
            activity.startActivity(intent);
        });

        // Routemap
        holder.route.setOnClickListener(v -> {

            Intent intent = new Intent(activity, RoadmapActivity.class);

            intent.putStringArrayListExtra(
                    "job_required_skills",
                    new ArrayList<>(job.aiRequiredSkills)
            );

            intent.putExtra("job_id", job.id);
            intent.putExtra("job_title", job.title);
            intent.putExtra("job_company", job.company);
            intent.putExtra("job_description", job.description);
            intent.putExtra("job_location", job.location);
            intent.putExtra("job_apply_url", job.applyUrl);

            intent.putExtra("job_source_url", job.sourceUrl);
            intent.putExtra("job_attribution_text", job.attributionText);
            intent.putExtra("job_attribution_url", job.attributionUrl);

            intent.putStringArrayListExtra(
                    "user_skills",
                    new ArrayList<>(skills)
            );

            intent.putStringArrayListExtra(
                    "user_job_fields",
                    new ArrayList<>(jobFields)
            );

            intent.putStringArrayListExtra(
                    "user_education",
                    new ArrayList<>(education)
            );

            intent.putStringArrayListExtra(
                    "user_certificates",
                    new ArrayList<>(certificates)
            );

            intent.putExtra(
                    "user_experience",
                    experience
            );

            activity.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return jobs.size();
    }
}
