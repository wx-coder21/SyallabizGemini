package com.example.syallabizgemini;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.transition.TransitionManager;
import android.view.View;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import java.util.ArrayList;

import android.app.AlertDialog;
import android.net.Uri;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

public class JobRequirementsPreviewActivity extends Activity {

    private static final ArrayList<ArrayList<String>> values = new ArrayList<>();
    private static final EditText[] stepInputs = new EditText[4];

    private static final String[] inputDrafts = new String[4];


    private static final int PICK_PDF_RESUME = 1801;

    // Store the Tag containers for each step
    private final HorizontalScrollView[] stepTagScrolls =
            new HorizontalScrollView[4];

    private final LinearLayout[] stepTagContainers =
            new LinearLayout[4];

    // PDF AutoFill button
    private TextView pdfAutoFillButton;
    private CharSequence originalPdfButtonText;

    private boolean pdfAnalyzing = false;


    @Override
    protected void onResume() {
        super.onResume();

        View footer = findViewById(R.id.footerRoot);
        View root = findViewById(android.R.id.content);

        if (footer != null) {
            footer.setVisibility(View.VISIBLE);
        }

        if (root != null) {
            root.post(() -> {

                // Close any keyboard carried over
                // from the previous Activity.
                WindowInsetsControllerCompat controller =
                        ViewCompat.getWindowInsetsController(root);

                if (controller != null) {
                    controller.hide(
                            WindowInsetsCompat.Type.ime()
                    );
                }
                // Refresh footer/system bar positioning
                ViewCompat.requestApplyInsets(root);
            });
        }
    }


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_job_requirements_preview);
        BottomNav_test.setup(this);
        LinearLayout container = findViewById(R.id.previewRequirementsContainer);

        String[] titles = {"Step 1: Insert Skills", "Step 2: Insert Desire Job", "Step 3: Insert Cert", "Step 4: Insert Experience"};
        String[] hints = {"e.g. Java, Python, SQL", "e.g. Software Engineer", "e.g. AWS Certificate", "e.g. Android Internship"};
        int[] iconResources = {R.drawable.req_skills, R.drawable.req_job, R.drawable.req_cert, R.drawable.req_experience};
        int[] decorResources = {
                R.drawable.req_skill_decor,
                R.drawable.req_job_decor,
                R.drawable.req_cert_decor,
                R.drawable.req_experience_decor
        };

        if(values.size() != 4){
            values.clear();
            for(int i=0;i<4;i++){
                values.add(new ArrayList<>());
            }
        }
        for(int i=0;i<titles.length;i++){
            insertStep(container,i,titles[i],hints[i],iconResources[i],decorResources[i]);
        }

        findViewById(R.id.previewFilterButton).setOnClickListener(v -> openJobFiltered());
        // Connect PDF AutoFill button
        pdfAutoFillButton = findViewById(R.id.previewPdfAutofill);

        originalPdfButtonText = pdfAutoFillButton.getText();

        pdfAutoFillButton.setOnClickListener(v -> openPdfPicker());


    }

    //create each card for input requirement step
    private void insertStep(LinearLayout container, int stepIndex, String title,
                            String hint, int iconRes, int decorRes) {
        View card = getLayoutInflater().inflate(R.layout.item_requirement_step, container, false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(13);
        container.addView(card, lp);

        //extract out ui and text view component from item_requirement_step.xml
        View header = card.findViewById(R.id.previewStepHeader);
        LinearLayout body = card.findViewById(R.id.previewStepBody);
        TextView titleView = card.findViewById(R.id.previewStepTitle);
        ImageView leftIcon = card.findViewById(R.id.previewStepIllustration);
        ImageView rightDecor = card.findViewById(R.id.previewStepDecoration);
        ImageView arrow = card.findViewById(R.id.previewStepArrow);
        EditText input = card.findViewById(R.id.previewStepInput);
        stepInputs[stepIndex] = input;
        TextView append = card.findViewById(R.id.previewStepAppend);



        HorizontalScrollView tagScroll = card.findViewById(R.id.previewStepTagsScroll);

        LinearLayout tags = card.findViewById(R.id.previewStepTags);

        // Remember where each step's stickers are displayed
        stepTagScrolls[stepIndex] = tagScroll;
        stepTagContainers[stepIndex] = tags;

        titleView.setText(title);

        leftIcon.setImageResource(iconRes);
        rightDecor.setImageResource(decorRes);
        input.setHint(hint);
        //end extract


        //Prevents Android's default state-restoration mechanism from automatically overwriting the EditText content
        input.setSaveEnabled(false);
        input.setText(inputDrafts[stepIndex] == null ? "" : inputDrafts[stepIndex]);


        for(String savedTag : values.get(stepIndex)){

            //convert each input  as tag
            addTag(stepIndex,savedTag,tagScroll,tags);
        }

        setExpanded(body, rightDecor, arrow, true);
        card.setMinimumHeight(dp(112));
        header.setOnClickListener(v -> {
            boolean expand = body.getVisibility() != View.VISIBLE;
            TransitionManager.beginDelayedTransition(container);
            LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) card.getLayoutParams();

            if (expand) {
                params.height = LinearLayout.LayoutParams.WRAP_CONTENT;
                card.setMinimumHeight(dp(112));
            } else {
                int expandedHeight = card.getHeight();
                int collapsedHeight = Math.max(
                        dp(56), (expandedHeight + 1) / 2
                );
                card.setMinimumHeight(0);
                params.height = collapsedHeight;
            }

            card.setLayoutParams(params);

            setExpanded(body, rightDecor, arrow, expand);
        });


        append.setOnClickListener(v -> {
            String text = input.getText().toString().trim();
            if (text.isEmpty()) {
                input.setError("Enter a value first");
                return;
            }
            values.get(stepIndex).add(text);
            addTag(stepIndex, text, tagScroll, tags);
            input.setText("");
        });
    }



    // 1. Open PDF picker
    private void openPdfPicker() {
        if (pdfAnalyzing) return;

        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("application/pdf");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        startActivityForResult(intent, PICK_PDF_RESUME);
    }

    // 2. Receive selected PDF
    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode != PICK_PDF_RESUME
                || resultCode != RESULT_OK
                || data == null
                || data.getData() == null) {
            return;
        }

        Uri pdfUri = data.getData();

        new AlertDialog.Builder(this)
                .setTitle("Analyze resume with AI?")
                .setMessage(
                        "The selected PDF will be sent to " +
                                "Firebase AI Logic / Gemini to extract " +
                                "skills, certificates, experience and " +
                                "suggested job titles.\n\n" +
                                "Please review all tags after analysis."
                )
                .setNegativeButton("Cancel", null)
                .setPositiveButton(
                        "Analyze PDF",
                        (dialog, which) -> analyzePdfResume(pdfUri)
                )
                .show();
    }

    // 3. Analyze PDF using the shared class
    private void analyzePdfResume(Uri pdfUri) {
        if (pdfAnalyzing) return;

        setPdfBusy(true);

        ResumePdfAnalyzer.analyze(
                getApplicationContext(),
                pdfUri,
                true,
                new ResumePdfAnalyzer.Callback() {

                    @Override
                    public void onSuccess(JSONObject data) {
                        if (isFinishing() || isDestroyed()) return;

                        try {
                            int added = 0;

                            added += addPdfTags(
                                    0, data.optJSONArray("skills"));

                            added += addPdfTags(
                                    1, data.optJSONArray("job_fields"));

                            added += addPdfTags(
                                    2, data.optJSONArray("certificates"));

                            added += addPdfTags(
                                    3, data.optJSONArray("experience"));

                            setPdfBusy(false);

                            if (added == 0) {
                                Toast.makeText(
                                        JobRequirementsPreviewActivity.this,
                                        "No new tags found in this PDF",
                                        Toast.LENGTH_LONG
                                ).show();
                                return;
                            }

                            new AlertDialog.Builder(
                                    JobRequirementsPreviewActivity.this)
                                    .setTitle("PDF Analysis Complete")
                                    .setMessage(
                                            added + " tags added.\n\n" +
                                                    "Please review the tags " +
                                                    "before filtering jobs."
                                    )
                                    .setPositiveButton("OK", null)
                                    .show();

                        } catch (Exception e) {
                            showPdfError(e.getMessage());
                        }
                    }

                    @Override
                    public void onError(Throwable error) {
                        if (isFinishing() || isDestroyed()) return;

                        Log.e(
                                "PDF_AUTOFILL",
                                "Gemini PDF analysis failed",
                                error
                        );

                        showPdfError(
                                error == null
                                        ? "Unknown error"
                                        : error.getMessage()
                        );
                    }
                }
        );
    }

    // 4. Convert Gemini JSON into your existing stickers
    private int addPdfTags(int stepIndex, JSONArray items) {
        if (items == null) return 0;

        int added = 0;

        for (int i = 0; i < items.length() && i < 12; i++) {

            String value = items.optString(i, "").trim().replaceAll("\\s+", " ");

            if (value.isEmpty() || value.length() > 100) {
                continue;
            }

            boolean exists = false;

            for (String previous : collectStep(stepIndex)) {
                if (previous.equalsIgnoreCase(value)) {
                    exists = true;
                    break;
                }
            }

            if (exists) continue;

            // Save the new sticker
            values.get(stepIndex).add(value);

            // Display it using your existing addTag() method
            addTag(
                    stepIndex,
                    value,
                    stepTagScrolls[stepIndex],
                    stepTagContainers[stepIndex]
            );

            added++;
        }

        return added;
    }

    // 5. Loading state
    private void setPdfBusy(boolean busy) {
        pdfAnalyzing = busy;

        pdfAutoFillButton.setEnabled(!busy);

        pdfAutoFillButton.setText(
                busy ? "Analyzing PDF..." : originalPdfButtonText
        );
    }

    // 6. Display analysis errors
    private void showPdfError(String message) {
        setPdfBusy(false);

        new AlertDialog.Builder(this)
                .setTitle("PDF AutoFill Failed")
                .setMessage(
                        message == null
                                ? "Unknown error"
                                : message
                )
                .setPositiveButton("OK", null)
                .show();
    }



    //collect each step input for generate tag
    private ArrayList<String> collectStep(int index) {

        ArrayList<String> answer = new ArrayList<>(values.get(index));

        String pending = stepInputs[index]
                .getText().toString().trim();

        // Include text not yet appended
        if (!pending.isEmpty()) {

            boolean exists = false;

            for (String v : answer) {
                if (v.equalsIgnoreCase(pending)) {
                    exists = true;
                    break;
                }
            }

            if (!exists) {
                answer.add(pending);
            }
        }

        return answer;
    }


    //after user press job filter button, run this
    private void openJobFiltered() {

        ArrayList<String> skills = collectStep(0);
        ArrayList<String> jobs = collectStep(1);
        ArrayList<String> certs = collectStep(2);
        ArrayList<String> experiences = collectStep(3);

        if (jobs.isEmpty()) {
            stepInputs[1].setError("Enter Desired Job");
            Toast.makeText(this, "Desired Job is required", Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(this, JobResultActivity_test.class);

        intent.putStringArrayListExtra("user_skills", skills);

        intent.putStringArrayListExtra("user_job_fields", jobs);

        intent.putStringArrayListExtra("user_education", new ArrayList<>());

        intent.putStringArrayListExtra("user_certificates", certs);

        intent.putExtra("user_experience", android.text.TextUtils.join(", ", experiences));

        startActivity(intent);
    }

    private void setExpanded(LinearLayout body, ImageView decoration, ImageView arrow,
                             boolean expand) {
        body.setVisibility(expand ? View.VISIBLE : View.GONE);
        decoration.setVisibility(expand ? View.GONE : View.VISIBLE);
        arrow.setRotation(expand ? 180f : 0f);
        arrow.setContentDescription(expand ? "Collapse step" : "Expand step");
    }

    //converted input text into tag
    private void addTag(int stepIndex, String value,
                        HorizontalScrollView scroll, LinearLayout container) {
        TextView chip = new TextView(this);
        chip.setText(value + "  ×");
        chip.setTextColor(0xFF254770);
        chip.setTextSize(12);
        chip.setPadding(dp(11), dp(6), dp(11), dp(6));
        chip.setBackgroundResource(R.drawable.bg_req_input);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(dp(7));
        container.addView(chip, lp);
        scroll.setVisibility(View.VISIBLE);
        scroll.post(() -> scroll.fullScroll(View.FOCUS_RIGHT));

        chip.setOnClickListener(v -> {
            values.get(stepIndex).remove(value);
            container.removeView(chip);
            if (container.getChildCount() == 0){
                scroll.setVisibility(View.GONE);
            }
        });
    }

    private int dp(int number) {
        return Math.round(number * getResources().getDisplayMetrics().density);
    }
}