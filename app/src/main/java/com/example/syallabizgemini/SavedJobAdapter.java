
package com.example.syallabizgemini;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SavedJobAdapter
        extends RecyclerView.Adapter<SavedJobAdapter.Holder> {

    private final Activity activity;
    private final Runnable onUnsave;

    private final ArrayList<JobListing> jobs =
            new ArrayList<>();

    public SavedJobAdapter(
            Activity activity,
            Runnable onUnsave) {

        this.activity = activity;
        this.onUnsave = onUnsave;
    }

    public void setJobs(List<JobListing> updated) {
        jobs.clear();
        jobs.addAll(updated);
        notifyDataSetChanged();
    }

    static class Holder extends RecyclerView.ViewHolder {

        TextView title;
        TextView company;
        TextView location;
        TextView description;
        TextView route;
        TextView interview;
        TextView unsave;
        TextView source;

        Holder(View card) {
            super(card);

            title = card.findViewById(R.id.cardJobTitle);

            company = card.findViewById(R.id.cardJobCompany);
            location = card.findViewById(R.id.cardJobLocation);

            description =
                    card.findViewById(R.id.cardJobDescription);

            route = card.findViewById(R.id.cardRouteButton);

            interview =
                    card.findViewById(R.id.cardInterviewButton);

            unsave = card.findViewById(R.id.cardSaveButton);

            source =
                    card.findViewById(R.id.cardJobAttribution);
        }
    }

    @Override
    public Holder onCreateViewHolder(
            ViewGroup parent,
            int viewType) {

        // Reuse exactly the same Job Filtered card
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

    @Override
    public void onBindViewHolder(
            Holder holder,
            int position) {

        JobListing job = jobs.get(position);

        // Company and job title and location setting to holder
        holder.title.setText(safe(job.title));
        holder.company.setText(safe(job.company));
        holder.location.setText(safe(job.location));

        // Description
        holder.description.setText(
                safe(job.description).isEmpty()
                        ? "Description not available"
                        : safe(job.description)
        );

        // Expand full description
        holder.description.setOnClickListener(v -> {

            new AlertDialog.Builder(activity)
                    .setTitle(safe(job.title))
                    .setMessage(
                            safe(job.description).isEmpty()
                                    ? "No description available"
                                    : job.description
                    )
                    .setPositiveButton("Close", null)
                    .show();
        });

        // Show source when available
        if (holder.source != null) {

            if (safe(job.attributionText).isEmpty()) {
                holder.source.setVisibility(View.GONE);
            } else {
                holder.source.setVisibility(View.VISIBLE);
                holder.source.setText(job.attributionText);
            }
        }

        // Route Map
        holder.route.setOnClickListener(v -> {

            Intent intent = new Intent(
                    activity,
                    RoadmapActivity.class
            );

            intent.putExtra("job_id", job.id);
            intent.putExtra("job_title", job.title);
            intent.putExtra("job_company", job.company);
            intent.putExtra("job_description", job.description);
            intent.putExtra("job_location", job.location);

            intent.putStringArrayListExtra(
                    "user_job_fields",
                    new ArrayList<>(
                            Collections.singletonList(job.title)
                    )
            );

            intent.putStringArrayListExtra(
                    "user_skills",
                    new ArrayList<>()
            );

            intent.putStringArrayListExtra(
                    "user_education",
                    new ArrayList<>()
            );

            intent.putStringArrayListExtra(
                    "user_certificates",
                    new ArrayList<>()
            );

            intent.putExtra("user_experience", "");

            activity.startActivity(intent);
        });

        // AI Interview
        holder.interview.setOnClickListener(v -> {

            Intent intent = new Intent(
                    activity,
                    InterviewActivity.class
            );

            intent.putExtra("job_id", job.id);
            intent.putExtra("job_title", job.title);
            intent.putExtra("job_company", job.company);
            intent.putExtra("job_description", job.description);
            intent.putExtra("job_location", job.location);

            activity.startActivity(intent);
        });

        // Unsave this particular job.
        holder.unsave.setTag(job);
        holder.unsave.setEnabled(true);
        holder.unsave.setText("Unsave");

        holder.unsave.setBackgroundResource(
                R.drawable.bg_req_pdf_button
        );

        holder.unsave.setOnClickListener(v -> {
            new AlertDialog.Builder(activity)
                    .setTitle("Remove saved job?")
                    .setMessage(
                            "Remove " + safe(job.title)
                                    + " from Saved Jobs?"
                    )
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Unsave", (dialog, which) -> {

                        if (holder.unsave.getTag() == job) {
                            holder.unsave.setEnabled(false);
                            holder.unsave.setText("Removing...");
                        }

                        SavedJobCloud.unsave(activity, job, error -> {
                            if (activity.isFinishing()
                                    || activity.isDestroyed()) {
                                return;
                            }

                            if (error != null) {
                                if (holder.unsave.getTag() == job) {
                                    holder.unsave.setEnabled(true);
                                    holder.unsave.setText("Unsave");
                                }

                                Toast.makeText(
                                        activity,
                                        "Could not remove job: " + error,
                                        Toast.LENGTH_LONG
                                ).show();

                                return;
                            }

                            // Remove from the temporary list only after
                            // Appwrite confirms the deletion.
                            JobStored.unsaveJob(activity, job);

                            int index = jobs.indexOf(job);

                            if (index >= 0) {
                                jobs.remove(index);
                                notifyItemRemoved(index);
                            }

                            if (onUnsave != null) {
                                onUnsave.run();
                            }

                            Toast.makeText(
                                    activity,
                                    "Job removed",
                                    Toast.LENGTH_SHORT
                            ).show();
                        });
                    })
                    .show();
        });

    }

    @Override
    public int getItemCount() {
        return jobs.size();
    }
}
