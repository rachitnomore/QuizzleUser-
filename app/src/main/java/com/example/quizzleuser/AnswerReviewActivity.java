package com.example.quizzleuser;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

public class AnswerReviewActivity extends AppCompatActivity {

    private TextView tvScore, tvCorrect, tvWrong, tvSkipped, tvTotal;
    private RecyclerView rvReview;
    private ReviewAdapter adapter;
    private ArrayList<ReviewItem> reviewList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_answer_review);

        tvScore = findViewById(R.id.tvSummaryScore);
        tvCorrect = findViewById(R.id.tvSummaryCorrect);
        tvWrong = findViewById(R.id.tvSummaryWrong);
        tvSkipped = findViewById(R.id.tvSummarySkipped);
        tvTotal = findViewById(R.id.tvSummaryTotal);
        rvReview = findViewById(R.id.rvReview);

        reviewList = (ArrayList<ReviewItem>) getIntent().getSerializableExtra("review_list");
        
        int total = getIntent().getIntExtra("total", 0);
        int correct = getIntent().getIntExtra("correct", 0);
        int wrong = getIntent().getIntExtra("wrong", 0);
        int skipped = getIntent().getIntExtra("skipped", 0);
        int score = getIntent().getIntExtra("score", 0);

        tvScore.setText("Score: " + score + "/100");
        tvCorrect.setText("Correct: " + correct);
        tvWrong.setText("Wrong: " + wrong);
        tvSkipped.setText("Skipped: " + skipped);
        tvTotal.setText("Total: " + total);

        rvReview.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ReviewAdapter(reviewList);
        rvReview.setAdapter(adapter);
    }
}
