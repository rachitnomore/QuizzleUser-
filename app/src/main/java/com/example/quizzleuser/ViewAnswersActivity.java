package com.example.quizzleuser;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ViewAnswersActivity extends AppCompatActivity {

    private TextView tvScore, tvCorrect, tvWrong, tvSkipped;
    private RecyclerView rvReview;
    private ProgressBar progressBar;
    private TextView tvEmpty;
    
    private FirebaseFirestore db;
    private String uid;
    private List<ReviewItem> reviewList;
    private ReviewAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_view_answers);

        db = FirebaseFirestore.getInstance();
        uid = FirebaseAuth.getInstance().getUid();
        reviewList = new ArrayList<>();

        initViews();
        fetchLatestResult();
    }

    private void initViews() {
        tvScore = findViewById(R.id.tvSummaryScore);
        tvCorrect = findViewById(R.id.tvSummaryCorrect);
        tvWrong = findViewById(R.id.tvSummaryWrong);
        tvSkipped = findViewById(R.id.tvSummarySkipped);
        rvReview = findViewById(R.id.rvViewAnswers);
        progressBar = findViewById(R.id.progressBar);
        tvEmpty = findViewById(R.id.tvEmpty);

        rvReview.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ReviewAdapter(reviewList);
        rvReview.setAdapter(adapter);
    }

    private void fetchLatestResult() {
        if (uid == null) return;

        progressBar.setVisibility(View.VISIBLE);
        tvEmpty.setVisibility(View.GONE);

        db.collection("Users").document(uid).collection("QuizResults")
                .orderBy("completedAt", Query.Direction.DESCENDING)
                .limit(1)
                .get()
                .addOnCompleteListener(task -> {
                    progressBar.setVisibility(View.GONE);
                    if (task.isSuccessful() && task.getResult() != null && !task.getResult().isEmpty()) {
                        DocumentSnapshot doc = task.getResult().getDocuments().get(0);
                        displayResult(doc);
                    } else {
                        tvEmpty.setVisibility(View.VISIBLE);
                        if (!task.isSuccessful()) {
                            Log.e("ViewAnswers", "Fetch failed", task.getException());
                            Toast.makeText(this, "Error loading answers.", Toast.LENGTH_SHORT).show();
                        }
                    }
                });
    }

    private void displayResult(DocumentSnapshot doc) {
        Long score = doc.getLong("score");
        Long correct = doc.getLong("correctAnswers");
        Long wrong = doc.getLong("wrongAnswers");
        
        // Sum of skips or calculate if not present (historical data might not have it)
        Long skipped = doc.getLong("skipped");
        if (skipped == null) skipped = 0L;

        tvScore.setText("Score: " + (score != null ? score : "--") + "/100");
        tvCorrect.setText("Correct: " + (correct != null ? correct : "--"));
        tvWrong.setText("Wrong: " + (wrong != null ? wrong : "--"));
        tvSkipped.setText("Skipped: " + skipped);

        List<Map<String, Object>> detailedReview = (List<Map<String, Object>>) doc.get("detailedReview");
        if (detailedReview != null) {
            reviewList.clear();
            for (Map<String, Object> itemMap : detailedReview) {
                String text = (String) itemMap.get("questionText");
                String userAns = (String) itemMap.get("userSelectedAnswer");
                String correctAns = (String) itemMap.get("correctAnswer");
                Boolean isCorrect = (Boolean) itemMap.get("isCorrect");
                Boolean isSkipped = (Boolean) itemMap.get("isSkipped");
                Boolean isTimeout = (Boolean) itemMap.get("isTimeout");
                
                reviewList.add(new ReviewItem(
                        text != null ? text : "",
                        userAns != null ? userAns : "",
                        correctAns != null ? correctAns : "",
                        isCorrect != null && isCorrect,
                        isSkipped != null && isSkipped,
                        isTimeout != null && isTimeout
                ));
            }
            adapter.notifyDataSetChanged();
        } else {
            tvEmpty.setText("Detailed answer review not available for this attempt.");
            tvEmpty.setVisibility(View.VISIBLE);
        }
    }
}
