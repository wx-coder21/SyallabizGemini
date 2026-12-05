package com.example.syallabizgemini;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.firebase.ai.FirebaseAI;
import com.google.firebase.ai.GenerativeModel;
import com.google.firebase.ai.java.GenerativeModelFutures;
import com.google.firebase.ai.type.Content;
import com.google.firebase.ai.type.GenerateContentResponse;
import com.google.firebase.ai.type.GenerationConfig;
import com.google.firebase.ai.type.GenerativeBackend;

import org.json.JSONObject;

import java.util.Locale;

public class AdaptivePracticeActivity extends Activity {
    private static final int Max_level = 6;
    private static final int Max_questions = 12;

    private static final String[] levelNames = {"Beginner","Foundation","Tricky Concepts","Practical Application","industrial Scenario","Expert Challenge"};

    private TextView questionView;
    private TextView levelView;
    private TextView countView;
    private TextView statusView;
    private TextView feedbackView;
    private TextView sectionTitleView;

    private EditText answerInput;
    private Button nextButton;
    private int level = 1;
    private int nextLevel = 1;
    private int questionNumber =1;
    private int highestLevel = 1;

    private int correctCount = 0;
    private String currentQuestion = "";
    private String preparedNextQuestion = "";
    private String feedbacktext = "";

    private boolean busy = false;
    private boolean feedbackReady = false;
    private boolean completed = false;

    @Override
    protected void onCreate(Bundle savedInstanceState){
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_practice);
        HeaderTest.setup(this);
        BottomNav_test.setup(this);

        questionView = findViewById(R.id.practiceQuestion);
        levelView = findViewById(R.id.practiceLevel);
        countView = findViewById(R.id.practiceCount);
        statusView = findViewById(R.id.practiceStatus);
        feedbackView = findViewById(R.id.practiceFeedback);
        sectionTitleView = findViewById(R.id.practiceSectionTitle);
        answerInput = findViewById(R.id.practiceAnswer);
        nextButton = findViewById(R.id.practiceNext);
        Button backButton = findViewById(R.id.practicePrevious);
        backButton.setText("Back");
        backButton.setOnClickListener(v -> finish());

        findViewById(R.id.practiceBack).setOnClickListener(v -> finish());

        sectionTitleView.setText(getExtra("section_title"));

        nextButton.setOnClickListener(v -> {
            if(busy){
                return;
            }

            if(feedbackReady){
                if(completed){
                    showSummary();
                }else{
                    moveToNextQuestion();
                }
            }else if(currentQuestion.isEmpty()){
                generateFirstQuestion();
            }else{
                evaluateAnswer();
            }
        });

        if(savedInstanceState != null && savedInstanceState.containsKey("currentQuestion")){
            currentQuestion = savedInstanceState.getString("currentQuestion","");
            preparedNextQuestion = savedInstanceState.getString("preparedNextQuestion","");
            feedbacktext = savedInstanceState.getString("feedbacktext","");
            level = savedInstanceState.getInt("level",1);
            nextLevel = savedInstanceState.getInt("nextLevel",1);
            questionNumber = savedInstanceState.getInt("questionNumber",1);
            highestLevel = savedInstanceState.getInt("highestLevel",1);
            correctCount = savedInstanceState.getInt("correctCount",0);
            feedbackReady = savedInstanceState.getBoolean("feedbackReady");
            completed = savedInstanceState.getBoolean("completed");

            if(!currentQuestion.isEmpty()){
                if(feedbackReady){
                    showFeedback();
                }else{
                    showQuestion();
                    answerInput.setText(savedInstanceState.getString("answer",""));

                }
                return;
            }
        }

        if(getExtra("section_title").isEmpty()){
            questionView.setText("Please select a section from Routemap");

            nextButton.setEnabled(false);
            answerInput.setEnabled(false);
            return;
        }
        generateFirstQuestion();
    }


    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);

        out.putString("currentQuestion", currentQuestion);
        out.putString(
                "preparedNextQuestion", preparedNextQuestion
        );
        out.putString("feedbacktext", feedbacktext);
        out.putString(
                "answer", answerInput.getText().toString()
        );

        out.putInt("level", level);
        out.putInt("nextLevel", nextLevel);
        out.putInt("questionNumber", questionNumber);
        out.putInt("highestLevel", highestLevel);
        out.putInt("correctCount", correctCount);

        out.putBoolean("feedbackReady", feedbackReady);
        out.putBoolean("completed", completed);
    }


    private String getExtra(String key){
        String value = getIntent().getStringExtra(key);
        return value == null ? "" : value.trim();
    }

    private String levelDescription(int targetLevel){
        switch(targetLevel){
            case 1: return "Basic concept,terminology and definition only.";
            case 2: return "Mechanisms,cause-and-effect,and comparison.";
            case 3: return "Subtle misconceptions,tricky edge cases, exceptions,and hidden assumptions.";
            case 4: return "implementation,debbuging,configuration and practical problem solving";
            case 5: return "Realistic workplace or production problems with concrete constraints";
            default: return "Difficult industrial problems required deep reasoning, architectural judgement, performance, security, reliability, or maintainability trade-offs";
        }
    }

    private String learningContext(){
        return "Target Job: "+getExtra("job_title") + "\n"
                + "Skill Type: "+getExtra("skill_type") + "\n"
                +"Section: "+getExtra("section_title") + "\n"
                +"Learning Objective: "+getExtra("learning_objective") + "\n"
                +"practice Task: "+getExtra("practice_task")+"\n";
    }

    private interface JsonCallback{
        void onResult(JSONObject json) throws Exception;
    }

    private void requestGemini(String prompt,JsonCallback callback){
        try{
            GenerationConfig.Builder config = new GenerationConfig.Builder();
            config.responseMimeType = "application/json";

            GenerativeModel ai = FirebaseAI.getInstance(GenerativeBackend.googleAI()).generativeModel("gemini-3.5-flash-lite",config.build());
            GenerativeModelFutures model = GenerativeModelFutures.from(ai);
            Content content = new Content.Builder().addText(prompt).build();

            Futures.addCallback(model.generateContent(content), new FutureCallback<GenerateContentResponse>() {
                @Override
                public void onSuccess(GenerateContentResponse result) {
                    if(isFinishing() || isDestroyed()){
                        return;
                    }

                    try{
                        String text = result.getText();

                        if(text == null || text.trim().isEmpty()){
                            throw  new Exception("Empty response");
                        }
                        JSONObject json = new JSONObject(text);
                        callback.onResult(json);
                    }catch (Exception e){
                        handleError(e);
                    }
                }

                @Override
                public void onFailure(Throwable error) {
                    if(isFinishing() || isDestroyed()){
                        return;
                    }
                    handleError(error);
                }
            },command -> runOnUiThread(command));
        }catch (Exception e){
            handleError(e);
        }
    }

    private void generateFirstQuestion(){
        busy = true;
        questionView.setText("Generating Question...");
        statusView.setText("Connect to Gemini...");
        answerInput.setEnabled(false);
        nextButton.setEnabled(false);

        String prompt = "You are an expert educational instructor. Generate one learning practive question. This is not interview question" + learningContext() + "\n"
                +"Difficulty: Level 1 - Beginner\n"+levelDescription(1) + "\n\n"
                +"The question must be related to this section. Donot include the answer.\n"
                +"Return only a JSON object with a question field. \n"
                +"Example : {\"question\":\"What is encapsulation?\"}";
        requestGemini(prompt,json -> {
            String question = json.getString("question").trim();
            if(question.isEmpty()){
                throw new Exception("No question generated");
            }
            currentQuestion = question;
            busy = false;
            showQuestion();
        });

    }

    private void showQuestion(){
        feedbackReady = false;
        questionView.setText(currentQuestion);
        levelView.setText("Level "+level+" - "+levelNames[level - 1]);
        countView.setText(questionNumber + " / "+Max_questions);
        feedbackView.setVisibility(android.view.View.GONE);
        answerInput.setText("");
        answerInput.setEnabled(true);

        nextButton.setText("Submit Answer");
        nextButton.setEnabled(true);

        statusView.setText("Please answer for the question.");
    }

    private void evaluateAnswer(){
        String userAnswer = answerInput.getText().toString().trim();

        if(userAnswer.isEmpty()){
            answerInput.setError("Please enter your name");
            return;
        }
        busy = true;
        nextButton.setEnabled(false);
        answerInput.setEnabled(false);
        statusView.setText("Evaluating Answer...");

        String prompt = "You are an adaptive learning instructor.\nEvaluate the student's answer accurately.\n\n"
                +learningContext() + "\n" + "Current Level:" + level+"\n"
                +"Question: "+currentQuestion+"\n"+
                "Student Answer: "+ userAnswer + "\n\n"
                +"Evaluate as correct, partial or incorrect.\n"
                +"Accept valid alternative explanations.\n"
                +"provide feedback and a reference answer.\n\n"
                +"Next question difficulty: \n"+
                "If correct, increase level by 1, max 6\n"
                +"if partial, keep same level.\n"
                +"if incorrect, decrease level by 1, minimum is 1.\n\n"
                +"Generate one new question for next level"
                +"Focus on the same learning section.\n"
                +"avoid repeating the current question.\n"
                +"Level description:\n"+
                "1: "+levelDescription(1)+"\n"+
                "2: "+levelDescription(2)+"\n"+
                "3: "+levelDescription(3)+"\n"+
                "4: "+levelDescription(4)+"\n"+
                "5: "+levelDescription(5)+"\n"+
                "6: "+levelDescription(6)+"\n\n"+
                "Return only JSON with string fields:\n"
                +"verdict,feedback,reference_answer,next_question.";

        requestGemini(prompt,json->{
            String verdict = json.getString("verdict").trim().toLowerCase(Locale.ROOT);
            String feedback = json.getString("feedback");
            String reference = json.getString("reference_answer");
            String next = json.getString("next_question");

            if(!(verdict.equals("correct") || verdict.equals("partial") || verdict.equals("incorrect"))){
                throw new Exception("Incomplete feedback");
            }

            if(verdict.equals("correct")){
                nextLevel = Math.min(Max_level,level + 1);
            }else if(verdict.equals("incorrect")){
                nextLevel = Math.max(1,level-1);
            }else{
                nextLevel = level;
            }

            completed = questionNumber >= Max_questions || (level == Max_level && verdict.equals("correct"));

            if(!completed && next.trim().isEmpty()){
                throw new Exception("Next question not appear...");
            }

            if (verdict.equals("correct")) {
                correctCount++;
            }

            preparedNextQuestion = next;
            feedbacktext = "Assesment: "+verdict+"\n\n"+
                            "Feedback:\n"+feedback+"\n\n"+ "Reference Answer:\n"+reference+"\n\n"
                            +"Next Level: "+nextLevel;
            feedbackReady = true;
            busy = false;
            showFeedback();
        });
    }

    private void showFeedback(){
        feedbackView.setText(feedbacktext);
        feedbackView.setVisibility(android.view.View.VISIBLE);
        answerInput.setEnabled(false);

        nextButton.setEnabled(true);
        nextButton.setText(completed ? "Finish Practice" : "Next Question");
        statusView.setText("Review your feedback.");
    }

    private void moveToNextQuestion(){
        if(preparedNextQuestion.isEmpty()){
            return;
        }
        level = nextLevel;
        highestLevel = Math.max(highestLevel,level);
        currentQuestion = preparedNextQuestion;
        preparedNextQuestion = "";
        questionNumber++;
        showQuestion();
    }


    private void showSummary() {
        if (busy) return;

        int answered = questionNumber;

        // Keep your existing passing rule: at least 70% correct.
        boolean passed =
                answered > 0 && correctCount * 100 >= answered * 70;

        if (!passed) {
            showPracticeSummary("Section not passed. Try again.");
            return;
        }

        String roadmapId = getExtra("roadmap_row_id");
        String expectedOwner = getExtra("roadmap_owner_id");
        String sectionId = getExtra("section_id");

        if (roadmapId.isEmpty()
                || expectedOwner.isEmpty()
                || sectionId.isEmpty()) {
            showPracticeSummary(
                    "Section passed, but progress could not be saved. "
                            + "Reopen this practice from the updated roadmap screen."
            );
            return;
        }

        busy = true;
        nextButton.setEnabled(false);
        statusView.setText("Saving your progress...");

        RoadmapCloud.connect(this, (cloud, error) -> {
            if (isFinishing() || isDestroyed()) return;

            if (error != null) {
                progressSaveFailed(error);
                return;
            }

            if (!expectedOwner.equals(cloud.getUserId())) {
                progressSaveFailed(
                        "The account changed. Reopen the roadmap "
                                + "using the original account."
                );
                return;
            }

            cloud.markPassed(
                    roadmapId,
                    sectionId,
                    (saved, saveError) -> {
                        if (isFinishing() || isDestroyed()) return;

                        if (saveError != null) {
                            progressSaveFailed(saveError);
                            return;
                        }

                        busy = false;
                        nextButton.setEnabled(true);
                        nextButton.setText("Finish Practice");
                        statusView.setText("Progress saved.");

                        showPracticeSummary(
                                "Section passed. Progress saved to your account."
                        );
                    }
            );
        });
    }

    private void progressSaveFailed(String error) {
        busy = false;
        nextButton.setEnabled(true);
        nextButton.setText("Retry Saving Progress");

        statusView.setText(
                "You passed, but progress was not saved: " + error
        );
    }

    private void showPracticeSummary(String result) {
        new AlertDialog.Builder(this)
                .setTitle("Practice Completed")
                .setMessage(
                        "Answered: " + questionNumber
                                + "\nCorrect: " + correctCount
                                + "\nHighest Level: "
                                + highestLevel + " / " + Max_level
                                + "\n\n" + result
                )
                .setPositiveButton(
                        "Back to Roadmap",
                        (dialog, which) -> finish()
                )
                .setNegativeButton("Stay", null)
                .show();
    }


    private void handleError(Throwable error){
        busy = false;
        statusView.setText("Request failed. Please retry");

        if(currentQuestion.isEmpty()){
            questionView.setText("Unable to generate question.");
            nextButton.setText("Retry Generation");
        }else{
            answerInput.setEnabled(true);
            nextButton.setText("Retry Assessment");
        }
        nextButton.setEnabled(true);
    }

}
