package com.example.syallabizgemini;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.flexbox.FlexboxLayout;

import java.util.ArrayList;

public final class JobTagHelper {

    private JobTagHelper() {}

    public static void bind(Activity activity) {
        bindRow(activity, R.id.skillInput, R.id.addSkillButton, R.id.skillTags);
        bindRow(activity, R.id.jobFieldInput, R.id.addJobFieldButton, R.id.jobFieldTags);
        bindRow(activity, R.id.educationInput, R.id.addEducationButton, R.id.educationTags);
        bindRow(activity, R.id.certificateInput, R.id.addCertificateButton, R.id.certificateTags);
    }

    private static void bindRow(Activity activity, int inputId, int buttonId, int tagsId) {
        EditText input = activity.findViewById(inputId);
        FlexboxLayout tags = activity.findViewById(tagsId);
        activity.findViewById(buttonId).setOnClickListener(v -> addTag(activity, input, tags));
    }

    private static void addTag(Activity activity, EditText input, FlexboxLayout container) {
        String value = input.getText().toString().trim();
        if (value.isEmpty()) {
            input.setError("Please enter a value");
            return;
        }

        for (int i = 0; i < container.getChildCount(); i++) {
            Object existing = container.getChildAt(i).getTag();
            if (existing instanceof String && value.equalsIgnoreCase((String) existing)) {
                Toast.makeText(activity, "Already added", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        LinearLayout tag = new LinearLayout(activity);
        tag.setOrientation(LinearLayout.HORIZONTAL);
        tag.setGravity(Gravity.CENTER_VERTICAL);
        tag.setTag(value);

        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.parseColor("#493475"));
        background.setCornerRadius(dp(activity, 10));
        background.setStroke(dp(activity, 1), Color.parseColor("#9771E0"));
        tag.setBackground(background);

        TextView name = new TextView(activity);
        name.setText(value);
        name.setTextColor(Color.WHITE);
        name.setTextSize(12);
        name.setPadding(dp(activity, 10), dp(activity, 6), dp(activity, 3), dp(activity, 6));
        tag.addView(name);

        TextView remove = new TextView(activity);
        remove.setText("×");
        remove.setTextColor(Color.WHITE);
        remove.setTextSize(18);
        remove.setGravity(Gravity.CENTER);
        remove.setPadding(dp(activity, 8), dp(activity, 5), dp(activity, 10), dp(activity, 5));
        remove.setContentDescription("Remove " + value);
        remove.setOnClickListener(v -> {
            container.removeView(tag);
            if (container.getChildCount() == 0) {
                container.setVisibility(View.GONE);
            }
        });
        tag.addView(remove);

        FlexboxLayout.LayoutParams params = new FlexboxLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, 0, dp(activity, 7), dp(activity, 7));
        container.addView(tag, params);
        container.setVisibility(View.VISIBLE);
        input.setText("");
    }

    //for passing api key by tag
    public static ArrayList<String> getTags(Activity activity, int tagsId) {
        FlexboxLayout container = activity.findViewById(tagsId);
        ArrayList<String> result = new ArrayList<>();
        for (int i = 0; i < container.getChildCount(); i++) {
            Object value = container.getChildAt(i).getTag();
            if (value instanceof String) {
                result.add((String) value);
            }
        }
        return result;
    }

    private static int dp(Activity activity, int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }
}