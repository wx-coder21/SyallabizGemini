package com.example.syallabizgemini;

import android.content.Context;
import android.content.Intent;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Locale;

public final class JobSkillProgress {

    private JobSkillProgress() {}

    private static String normalize(String value) {

        if (value == null) return "";

        return value.toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]", "");
    }

    public static boolean isCompleted(
            Context context,
            JobListing job,
            String requiredSkill) {

        Intent identity = new Intent();

        identity.putExtra("job_id", job.id);
        identity.putExtra("job_title", job.title);
        identity.putExtra("job_company", job.company);

        String jobKey =
                RoadmapCache.keyFor(identity);

        JSONObject roadmap =
                RoadmapCache.getRoadmap(context, jobKey);

        if (roadmap == null) return false;

        JSONArray types =
                roadmap.optJSONArray("skill_types");

        if (types == null) return false;

        for (int i = 0; i < types.length(); i++) {

            JSONObject type =
                    types.optJSONObject(i);

            if (type == null) continue;

            JSONArray skills =
                    type.optJSONArray("skills");

            if (skills == null) continue;

            for (int j = 0; j < skills.length(); j++) {

                JSONObject skill =
                        skills.optJSONObject(j);

                if (skill == null) continue;

                String skillName =
                        skill.optString("name", "");

                if (!normalize(requiredSkill)
                        .equals(normalize(skillName))) {
                    continue;
                }

                JSONArray sections =
                        skill.optJSONArray("sections");

                if (sections == null
                        || sections.length() == 0) {
                    continue;
                }

                boolean allPassed = true;

                for (int k = 0; k < sections.length(); k++) {

                    String sectionId =
                            i + "_" + j + "_" + k;

                    if (!RoadmapCache.getProgress(
                            context, jobKey, sectionId)) {

                        allPassed = false;
                        break;
                    }
                }

                if (allPassed) {
                    return true;
                }
            }
        }

        return false;
    }
}
