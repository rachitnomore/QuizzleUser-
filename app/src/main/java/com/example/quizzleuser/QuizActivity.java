package com.example.quizzleuser;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.constraintlayout.widget.ConstraintLayout;

import com.example.quizzleuser.R;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class QuizActivity extends AppCompatActivity {

    private enum QuestionStatus { UNANSWERED, SKIPPED, CONFIRMED, TIMEOUT }

    private TextView tvQuestionCount, tvQuestion, tvLockedStatus, tvTimer;
    private RadioGroup rgOptions;
    private RadioButton rbOption1, rbOption2, rbOption3, rbOption4;
    private MaterialButton btnConfirm, btnSkip, btnPrevious;
    private ProgressBar progressBar;
    private ConstraintLayout quizContainer;

    private FirebaseFirestore db;
    private List<Question> questionList;
    private ArrayList<ReviewItem> reviewList;
    private QuestionStatus[] questionStatuses;
    private int[] selectedIndices;
    
    private int currentQuestionIndex = 0;
    private int correctAnswers = 0;
    private int skippedAnswers = 0;
    private String consumedRequestId = "";
    
    private android.os.CountDownTimer questionTimer;
    private static final long TIMER_DURATION = 30000; // 30 seconds

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quiz);

        db = FirebaseFirestore.getInstance();
        questionList = new ArrayList<>();
        reviewList = new ArrayList<>();

        consumedRequestId = getIntent().getStringExtra("consumedRequestId");
        if (consumedRequestId == null) consumedRequestId = "";

        initViews();
        loadQuestions();

        btnConfirm.setOnClickListener(v -> confirmAnswer());
        btnSkip.setOnClickListener(v -> skipQuestion());
        btnPrevious.setOnClickListener(v -> previousQuestion());

        rgOptions.setOnCheckedChangeListener((group, checkedId) -> {
            QuestionStatus status = questionStatuses[currentQuestionIndex];
            if (status != QuestionStatus.CONFIRMED) {
                btnConfirm.setEnabled(checkedId != -1);
                if (checkedId != -1) {
                    RadioButton rb = findViewById(checkedId);
                    selectedIndices[currentQuestionIndex] = rgOptions.indexOfChild(rb);
                }
            }
        });
    }

    private void initViews() {
        tvQuestionCount = findViewById(R.id.tvQuestionCount);
        tvQuestion = findViewById(R.id.tvQuestion);
        tvLockedStatus = findViewById(R.id.tvLockedStatus);
        tvTimer = findViewById(R.id.tvTimer);
        rgOptions = findViewById(R.id.rgOptions);
        rbOption1 = findViewById(R.id.rbOption1);
        rbOption2 = findViewById(R.id.rbOption2);
        rbOption3 = findViewById(R.id.rbOption3);
        rbOption4 = findViewById(R.id.rbOption4);
        btnConfirm = findViewById(R.id.btnConfirm);
        btnSkip = findViewById(R.id.btnSkip);
        btnPrevious = findViewById(R.id.btnPrevious);
        progressBar = findViewById(R.id.progressBar);
        quizContainer = findViewById(R.id.quizContainer);
    }

    private void loadQuestions() {
        progressBar.setVisibility(View.VISIBLE);
        quizContainer.setVisibility(View.GONE);

        String projectId = com.google.firebase.FirebaseApp.getInstance().getOptions().getProjectId();
        Log.d("QuizActivity", "Firestore query started for project: " + projectId);

        db.collection("Questions")
                .get()
                .addOnCompleteListener(task -> {
                    progressBar.setVisibility(View.GONE);
                    if (task.isSuccessful() && task.getResult() != null) {
                        int count = task.getResult().size();
                        Log.d("QuizActivity", "Number of documents returned: " + count);

                        if (count == 0) {
                            Log.w("QuizActivity", "No questions found in Firestore.");
                            Toast.makeText(this, "No questions found in Firestore.", Toast.LENGTH_LONG).show();
                            finish();
                            return;
                        }

                        for (QueryDocumentSnapshot document : task.getResult()) {
                            // ... logging ...
                            Question question = document.toObject(Question.class);
                            questionList.add(question);
                        }
                        
                        // Initialize states after loading questions
                        int size = questionList.size();
                        questionStatuses = new QuestionStatus[size];
                        selectedIndices = new int[size];
                        for (int i = 0; i < size; i++) {
                            questionStatuses[i] = QuestionStatus.UNANSWERED;
                            selectedIndices[i] = -1;
                        }

                        quizContainer.setVisibility(View.VISIBLE);
                        showQuestion();
                    } else {
                        // ... error ...
                        Exception e = task.getException();
                        String errorMsg = e != null ? e.getMessage() : "Unknown error";
                        Log.e("QuizActivity", "Firestore Exception: " + errorMsg, e);
                        
                        Toast.makeText(this, "Firestore Error: " + errorMsg, Toast.LENGTH_LONG).show();
                        finish();
                    }
                });
    }

    private void showQuestion() {
        stopTimer();
        rgOptions.clearCheck();
        Question currentQuestion = questionList.get(currentQuestionIndex);
        QuestionStatus status = questionStatuses[currentQuestionIndex];

        tvQuestionCount.setText(getString(R.string.question_count_format, currentQuestionIndex + 1, questionList.size()));
        tvQuestion.setText(currentQuestion.getQuestion());
        rbOption1.setText(currentQuestion.getQuestionA());
        rbOption2.setText(currentQuestion.getQuestionB());
        rbOption3.setText(currentQuestion.getQuestionC());
        rbOption4.setText(currentQuestion.getQuestionD());

        btnPrevious.setVisibility(currentQuestionIndex > 0 ? View.VISIBLE : View.GONE);
        
        if (status == QuestionStatus.CONFIRMED || status == QuestionStatus.TIMEOUT) {
            tvLockedStatus.setVisibility(View.VISIBLE);
            tvLockedStatus.setText(status == QuestionStatus.CONFIRMED ? "🔒 Answer Locked" : "⏳ Time Out & Locked");
            tvTimer.setVisibility(View.GONE);
            enableOptions(false);
            btnConfirm.setEnabled(true);
            btnConfirm.setText(currentQuestionIndex == questionList.size() - 1 ? "Finish" : "Next");
            btnSkip.setVisibility(View.GONE);
            
            int selected = selectedIndices[currentQuestionIndex];
            if (selected != -1) {
                ((RadioButton) rgOptions.getChildAt(selected)).setChecked(true);
            }
        } else {
            tvLockedStatus.setVisibility(View.GONE);
            tvTimer.setVisibility(View.VISIBLE);
            enableOptions(true);
            btnSkip.setVisibility(View.VISIBLE);
            btnConfirm.setText(currentQuestionIndex == questionList.size() - 1 ? "Finish" : "Confirm");
            
            int selected = selectedIndices[currentQuestionIndex];
            if (selected != -1) {
                ((RadioButton) rgOptions.getChildAt(selected)).setChecked(true);
                btnConfirm.setEnabled(true);
            } else {
                btnConfirm.setEnabled(false);
            }
            startTimer();
        }
    }

    private void startTimer() {
        questionTimer = new android.os.CountDownTimer(TIMER_DURATION, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                long seconds = millisUntilFinished / 1000;
                tvTimer.setText(String.format("00:%02d", seconds));
                if (seconds <= 5) {
                    tvTimer.setTextColor(getResources().getColor(R.color.wrong));
                } else {
                    tvTimer.setTextColor(getResources().getColor(R.color.primary));
                }
            }

            @Override
            public void onFinish() {
                tvTimer.setText("00:00");
                handleTimeout();
            }
        }.start();
    }

    private void stopTimer() {
        if (questionTimer != null) {
            questionTimer.cancel();
            questionTimer = null;
        }
    }

    private void handleTimeout() {
        if (questionStatuses[currentQuestionIndex] == QuestionStatus.UNANSWERED || 
            questionStatuses[currentQuestionIndex] == QuestionStatus.SKIPPED) {
            questionStatuses[currentQuestionIndex] = QuestionStatus.TIMEOUT;
            moveToNext();
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        stopTimer();
    }

    private void enableOptions(boolean enable) {
        rbOption1.setEnabled(enable);
        rbOption2.setEnabled(enable);
        rbOption3.setEnabled(enable);
        rbOption4.setEnabled(enable);
    }

    private void confirmAnswer() {
        if (questionStatuses[currentQuestionIndex] != QuestionStatus.CONFIRMED && 
            questionStatuses[currentQuestionIndex] != QuestionStatus.TIMEOUT) {
            int selectedId = rgOptions.getCheckedRadioButtonId();
            if (selectedId != -1) {
                stopTimer();
                RadioButton selectedRadioButton = findViewById(selectedId);
                int selectedIndex = rgOptions.indexOfChild(selectedRadioButton);
                
                questionStatuses[currentQuestionIndex] = QuestionStatus.CONFIRMED;
                selectedIndices[currentQuestionIndex] = selectedIndex;
                
                moveToNext();
            }
        } else {
            moveToNext();
        }
    }

    private void skipQuestion() {
        if (questionStatuses[currentQuestionIndex] != QuestionStatus.CONFIRMED &&
            questionStatuses[currentQuestionIndex] != QuestionStatus.TIMEOUT) {
            stopTimer();
            questionStatuses[currentQuestionIndex] = QuestionStatus.SKIPPED;
            // Note: We don't reset selectedIndices here, keeping user's temporary choice if any
            moveToNext();
        }
    }

    private void previousQuestion() {
        if (currentQuestionIndex > 0) {
            currentQuestionIndex--;
            showQuestion();
        }
    }

    private void moveToNext() {
        if (currentQuestionIndex < questionList.size() - 1) {
            currentQuestionIndex++;
            showQuestion();
        } else {
            // Check if it's the last question and it was confirmed/skipped
            if (questionStatuses[currentQuestionIndex] != QuestionStatus.UNANSWERED) {
                finishQuiz();
            } else {
                // Should stay on last question until user confirms or skips it
                showQuestion();
            }
        }
    }

    private void finishQuiz() {
        correctAnswers = 0;
        skippedAnswers = 0;
        int totalQuestions = questionList.size();
        reviewList.clear();

        for (int i = 0; i < totalQuestions; i++) {
            Question question = questionList.get(i);
            QuestionStatus status = questionStatuses[i];
            int selectedIndex = selectedIndices[i];
            
            String correctAnswer = question.getCorrectAnswer();
            if (correctAnswer == null) correctAnswer = "";
            String normalizedCorrect = correctAnswer.trim().toUpperCase();
            
            String correctOptionText;
            switch (normalizedCorrect) {
                case "A": correctOptionText = question.getQuestionA(); break;
                case "B": correctOptionText = question.getQuestionB(); break;
                case "C": correctOptionText = question.getQuestionC(); break;
                case "D": correctOptionText = question.getQuestionD(); break;
                default: correctOptionText = correctAnswer; break;
            }

            if (status == QuestionStatus.CONFIRMED) {
                RadioButton rb = (RadioButton) rgOptions.getChildAt(selectedIndex);
                String selectedText = rb.getText().toString().trim();
                
                String selectedLetter = "";
                switch (selectedIndex) {
                    case 0: selectedLetter = "A"; break;
                    case 1: selectedLetter = "B"; break;
                    case 2: selectedLetter = "C"; break;
                    case 3: selectedLetter = "D"; break;
                }

                boolean isCorrect = selectedLetter.equalsIgnoreCase(normalizedCorrect) || selectedText.equalsIgnoreCase(normalizedCorrect);
                if (isCorrect) correctAnswers++;
                
                reviewList.add(new ReviewItem(question.getQuestion(), selectedText, correctOptionText, isCorrect, false, false));
            } else if (status == QuestionStatus.TIMEOUT) {
                reviewList.add(new ReviewItem(question.getQuestion(), "Time Out", correctOptionText, false, false, true));
            } else {
                // Includes SKIPPED and UNANSWERED (unanswered only if skip logic allows it)
                skippedAnswers++;
                reviewList.add(new ReviewItem(question.getQuestion(), "Skipped", correctOptionText, false, true, false));
            }
        }

        int finalPercentageScore = 0;
        if (totalQuestions > 0) {
            finalPercentageScore = (int) Math.round(correctAnswers * 100.0 / totalQuestions);
        }
        
        int wrongAnswers = totalQuestions - correctAnswers;

        saveQuizResult(finalPercentageScore, totalQuestions, wrongAnswers);

        Intent intent = new Intent(QuizActivity.this, ResultActivity.class);
        intent.putExtra("total", totalQuestions);
        intent.putExtra("correct", correctAnswers);
        intent.putExtra("wrong", wrongAnswers);
        intent.putExtra("skipped", skippedAnswers);
        intent.putExtra("score", finalPercentageScore);
        intent.putExtra("review_list", reviewList);
        startActivity(intent);
        finish();
    }

    private void saveQuizResult(int score, int total, int wrong) {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) return;

        String quizId = "default_quiz";
        
        // 1. Get current attempt count
        db.collection("Users").document(uid).collection("QuizAttempts").document(quizId)
                .get()
                .addOnCompleteListener(task -> {
                    long currentAttempt = 1;
                    if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {
                        Long count = task.getResult().getLong("attemptCount");
                        if (count != null) currentAttempt = count + 1;
                    }
                    
                    final long attemptNumber = currentAttempt;

                    // 2. Save detailed result
                    Map<String, Object> result = new HashMap<>();
                    result.put("score", score);
                    result.put("correctAnswers", correctAnswers);
                    result.put("wrongAnswers", wrong);
                    result.put("totalQuestions", total);
                    result.put("attemptNumber", attemptNumber);
                    result.put("completedAt", FieldValue.serverTimestamp());
                    
                    // Convert reviewList to a list of maps for Firestore
                    List<Map<String, Object>> reviewData = new ArrayList<>();
                    for (ReviewItem item : reviewList) {
                        Map<String, Object> itemMap = new HashMap<>();
                        itemMap.put("questionText", item.getQuestionText());
                        itemMap.put("userSelectedAnswer", item.getUserSelectedAnswer());
                        itemMap.put("correctAnswer", item.getCorrectAnswer());
                        itemMap.put("isCorrect", item.isCorrect());
                        itemMap.put("isSkipped", item.isSkipped());
                        itemMap.put("isTimeout", item.isTimeout());
                        reviewData.add(itemMap);
                    }
                    result.put("detailedReview", reviewData);
                    
                    if (!consumedRequestId.isEmpty()) {
                        result.put("approvalRequestId", consumedRequestId);
                    }

                    db.collection("Users").document(uid).collection("QuizResults").add(result);

                    // 3. Update summary attempt status
                    Map<String, Object> attempt = new HashMap<>();
                    attempt.put("attemptCount", attemptNumber);
                    attempt.put("status", "completed");
                    attempt.put("lastScore", score);
                    attempt.put("completedAt", FieldValue.serverTimestamp());

                    db.collection("Users").document(uid).collection("QuizAttempts").document(quizId).set(attempt);

                    // ReattemptRequests root collection update REMOVED to avoid PERMISSION_DENIED.
                    // The Admin app will process the 'completed' state by checking QuizResults.
                });
    }
}
