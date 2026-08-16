package com.example.quizzleuser;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.quizzleuser.R;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;

public class ResultActivity extends AppCompatActivity {

    private TextView tvFinalScore, tvCorrectAnswers, tvWrongAnswers, tvSkippedAnswers, tvPerformanceMessage;
    private MaterialButton btnRestart, btnViewAnswers;
    private ArrayList<ReviewItem> reviewList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_result);

        initViews();
        displayResults();

        reviewList = (ArrayList<ReviewItem>) getIntent().getSerializableExtra("review_list");

        btnRestart.setOnClickListener(v -> {
            Intent intent = new Intent(ResultActivity.this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });

        btnViewAnswers.setOnClickListener(v -> {
            if (reviewList != null) {
                Intent intent = new Intent(ResultActivity.this, AnswerReviewActivity.class);
                intent.putExtra("review_list", reviewList);
                // Also pass summary info
                intent.putExtra("total", getIntent().getIntExtra("total", 0));
                intent.putExtra("correct", getIntent().getIntExtra("correct", 0));
                intent.putExtra("wrong", getIntent().getIntExtra("wrong", 0));
                intent.putExtra("skipped", getIntent().getIntExtra("skipped", 0));
                intent.putExtra("score", getIntent().getIntExtra("score", 0));
                startActivity(intent);
            }
        });
    }

    private void initViews() {
        tvFinalScore = findViewById(R.id.tvFinalScore);
        tvCorrectAnswers = findViewById(R.id.tvCorrectAnswers);
        tvWrongAnswers = findViewById(R.id.tvWrongAnswers);
        tvSkippedAnswers = findViewById(R.id.tvSkippedAnswers);
        tvPerformanceMessage = findViewById(R.id.tvPerformanceMessage);
        btnRestart = findViewById(R.id.btnRestart);
        btnViewAnswers = findViewById(R.id.btnViewAnswers);
    }

    private void displayResults() {
        int correct = getIntent().getIntExtra("correct", 0);
        int wrong = getIntent().getIntExtra("wrong", 0);
        int skipped = getIntent().getIntExtra("skipped", 0);
        int score = getIntent().getIntExtra("score", 0);

        tvFinalScore.setText(getString(R.string.score_format, score));
        tvCorrectAnswers.setText(String.valueOf(correct));
        tvWrongAnswers.setText(String.valueOf(wrong));
        tvSkippedAnswers.setText(String.valueOf(skipped));
        
        tvPerformanceMessage.setText(getPerformanceMessage(score));
    }

    private String getPerformanceMessage(int score) {
        if (score >= 90) return getString(R.string.perf_excellent);
        if (score >= 75) return getString(R.string.perf_great);
        if (score >= 50) return getString(R.string.perf_good);
        return getString(R.string.perf_keep_practicing);
    }
}
