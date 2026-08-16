package com.example.quizzleuser;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.quizzleuser.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.HashMap;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private TextView tvUsername, tvStatusTitle, tvStatusMessage, tvLastScore;
    private MaterialCardView profileBox, profileMenu, statusCard;
    private MaterialButton btnStartQuiz, btnRequestReattempt, btnStartQuizAgain, btnViewAnswersHome;
    private ProgressBar mainProgressBar;
    private ImageView ivStatusIcon;

    private static final String QUIZ_ID = "default_quiz";
    private String userEmail = "";
    private String username = "";
    private String latestRequestId = "";
    private String latestRequestStatus = "";
    private long currentLastScore = 0;
    
    private com.google.firebase.firestore.ListenerRegistration statusListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        tvUsername = findViewById(R.id.tvUsername);
        profileBox = findViewById(R.id.profileBox);
        profileMenu = findViewById(R.id.profileMenu);
        btnStartQuiz = findViewById(R.id.btnStartQuiz);
        TextView btnSignOut = findViewById(R.id.btnSignOut);

        // Status UI elements
        statusCard = findViewById(R.id.statusCard);
        ivStatusIcon = findViewById(R.id.ivStatusIcon);
        tvStatusTitle = findViewById(R.id.tvStatusTitle);
        tvStatusMessage = findViewById(R.id.tvStatusMessage);
        tvLastScore = findViewById(R.id.tvLastScore);
        btnRequestReattempt = findViewById(R.id.btnRequestReattempt);
        btnStartQuizAgain = findViewById(R.id.btnStartQuizAgain);
        btnViewAnswersHome = findViewById(R.id.btnViewAnswersHome);
        mainProgressBar = findViewById(R.id.mainProgressBar);

        loadUsername();

        profileBox.setOnClickListener(v -> {
            if (profileMenu.getVisibility() == View.VISIBLE) {
                profileMenu.setVisibility(View.GONE);
            } else {
                profileMenu.setVisibility(View.VISIBLE);
            }
        });

        btnSignOut.setOnClickListener(v -> {
            mAuth.signOut();
            Intent intent = new Intent(MainActivity.this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });

        btnStartQuiz.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, QuizActivity.class);
            startActivity(intent);
        });

        btnStartQuizAgain.setOnClickListener(v -> {
            if ("approved".equals(latestRequestStatus) && !latestRequestId.isEmpty()) {
                startApprovedAttempt();
            }
        });

        btnViewAnswersHome.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ViewAnswersActivity.class);
            startActivity(intent);
        });

        btnRequestReattempt.setOnClickListener(v -> requestReattempt());
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (statusListener != null) {
            statusListener.remove();
            statusListener = null;
        }
    }

    private void startApprovedAttempt() {
        mainProgressBar.setVisibility(View.VISIBLE);
        btnStartQuiz.setEnabled(false);

        String uid = mAuth.getUid();
        if (uid == null) return;

        // Create a consumption record in the USER'S OWN path (avoiding restricted root collection)
        Map<String, Object> consumption = new HashMap<>();
        consumption.put("consumedAt", FieldValue.serverTimestamp());

        db.collection("Users").document(uid).collection("ConsumedApprovals").document(latestRequestId)
                .set(consumption)
                .addOnSuccessListener(aVoid -> {
                    Log.d("MainActivity", "Firestore success: Created consumption record at Users/" + uid + "/ConsumedApprovals/" + latestRequestId);
                    Intent intent = new Intent(MainActivity.this, QuizActivity.class);
                    intent.putExtra("consumedRequestId", latestRequestId);
                    startActivity(intent);
                })
                .addOnFailureListener(e -> {
                    mainProgressBar.setVisibility(View.GONE);
                    btnStartQuiz.setEnabled(true);
                    
                    String path = "Users/" + uid + "/ConsumedApprovals/" + latestRequestId;
                    String errorCode = "UNKNOWN";
                    if (e instanceof com.google.firebase.firestore.FirebaseFirestoreException) {
                        errorCode = ((com.google.firebase.firestore.FirebaseFirestoreException) e).getCode().name();
                    }
                    
                    Log.e("MainActivity", "Firestore error:");
                    Log.e("MainActivity", "  Code = " + errorCode);
                    Log.e("MainActivity", "  Operation = CREATE/SET");
                    Log.e("MainActivity", "  Path = " + path);
                    Log.e("MainActivity", "  Message = " + e.getMessage());
                    
                    Toast.makeText(this, "Firestore Error: " + errorCode + ". Check Logcat for path details.", Toast.LENGTH_LONG).show();
                });
    }

    @Override
    protected void onResume() {
        super.onResume();
        checkQuizStatus();
    }

    private void loadUsername() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null) {
            String uid = currentUser.getUid();
            userEmail = currentUser.getEmail();
            db.collection("Users").document(uid)
                    .get()
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful() && task.getResult() != null) {
                            DocumentSnapshot document = task.getResult();
                            if (document.exists()) {
                                username = document.getString("username");
                                if (username != null && !username.isEmpty()) {
                                    tvUsername.setText(username);
                                } else {
                                    username = "User";
                                    tvUsername.setText(R.string.user_fallback);
                                }
                            } else {
                                username = "User";
                                tvUsername.setText(R.string.user_fallback);
                            }
                        } else {
                            username = "User";
                            tvUsername.setText(R.string.user_fallback);
                        }
                        checkQuizStatus();
                    });
        } else {
            startActivity(new Intent(MainActivity.this, LoginActivity.class));
            finish();
        }
    }

    private void checkQuizStatus() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) return;

        if (statusListener != null) return; // Already listening

        String uid = currentUser.getUid();

        mainProgressBar.setVisibility(View.VISIBLE);
        btnStartQuiz.setVisibility(View.GONE);
        statusCard.setVisibility(View.GONE);

        // Listen for Reattempt Requests in real-time
        statusListener = db.collection("ReattemptRequests")
                .whereEqualTo("userId", uid)
                .whereEqualTo("quizId", QUIZ_ID)
                .orderBy("requestedAt", Query.Direction.DESCENDING)
                .limit(1)
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        Log.e("MainActivity", "Listen failed.", error);
                        mainProgressBar.setVisibility(View.GONE);
                        return;
                    }

                    if (value != null && !value.isEmpty()) {
                        DocumentSnapshot reqDoc = value.getDocuments().get(0);
                        latestRequestId = reqDoc.getId();
                        latestRequestStatus = reqDoc.getString("status");
                        
                        // Fetch base attempt status to get the score
                        db.collection("Users").document(uid).collection("QuizAttempts").document(QUIZ_ID)
                                .get()
                                .addOnCompleteListener(task -> {
                                    mainProgressBar.setVisibility(View.GONE);
                                    if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {
                                        DocumentSnapshot attemptDoc = task.getResult();
                                        currentLastScore = attemptDoc.getLong("lastScore") != null ? attemptDoc.getLong("lastScore") : 0;

                                        if ("pending".equals(latestRequestStatus)) {
                                            showStatusUI("Re-Attempt Request Pending", "Please wait for Admin approval.", currentLastScore, "pending");
                                        } else if ("approved".equals(latestRequestStatus)) {
                                            // Check consumption
                                            db.collection("Users").document(uid).collection("ConsumedApprovals").document(latestRequestId)
                                                    .get()
                                                    .addOnCompleteListener(consumedTask -> {
                                                        if (consumedTask.isSuccessful() && consumedTask.getResult() != null && consumedTask.getResult().exists()) {
                                                            showStatusUI("Quiz Locked", "You have already completed this quiz. Request a new attempt from the Admin to continue.", currentLastScore, "locked");
                                                        } else {
                                                            showStatusUI("Attempt Approved!", "Your new quiz attempt is now available.", currentLastScore, "approved");
                                                        }
                                                    });
                                        } else if ("rejected".equals(latestRequestStatus)) {
                                            showStatusUI("Re-attempt request rejected.", "Your request was not approved by Admin.", currentLastScore, "rejected");
                                        } else {
                                            showStatusUI("Quiz Locked", "You have already completed this quiz. Request a new attempt from the Admin to continue.", currentLastScore, "locked");
                                        }
                                    } else {
                                        // Case where request exists but attempt record doesn't (should not happen normally)
                                        showStatusUI("Quiz Locked", "You have already completed this quiz.", 0, "locked");
                                    }
                                });
                    } else {
                        // No requests found. Check if they ever attempted.
                        db.collection("Users").document(uid).collection("QuizAttempts").document(QUIZ_ID)
                                .get()
                                .addOnCompleteListener(task -> {
                                    mainProgressBar.setVisibility(View.GONE);
                                    if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {
                                        DocumentSnapshot attemptDoc = task.getResult();
                                        currentLastScore = attemptDoc.getLong("lastScore") != null ? attemptDoc.getLong("lastScore") : 0;
                                        showStatusUI("Quiz Locked", "You have already completed this quiz. Request a new attempt from the Admin to continue.", currentLastScore, "locked");
                                    } else {
                                        // Never attempted
                                        latestRequestId = "";
                                        latestRequestStatus = "";
                                        btnStartQuiz.setVisibility(View.VISIBLE);
                                        statusCard.setVisibility(View.GONE);
                                        btnStartQuiz.setText(R.string.start_quiz);
                                    }
                                });
                    }
                });
    }

    private void showStatusUI(String title, String message, long lastScore, String type) {
        statusCard.setVisibility(View.VISIBLE);
        tvStatusTitle.setText(title);
        tvStatusMessage.setText(message);
        tvLastScore.setText("Last Score: " + lastScore + "/100");

        // Set Icon
        if ("approved".equals(type)) {
            ivStatusIcon.setImageResource(R.drawable.ic_person); // Using person as "ready" icon
            tvStatusTitle.setTextColor(ContextCompat.getColor(this, R.color.correct));
        } else if ("pending".equals(type)) {
            ivStatusIcon.setImageResource(R.drawable.ic_pending);
            tvStatusTitle.setTextColor(ContextCompat.getColor(this, R.color.black));
        } else if ("rejected".equals(type)) {
            ivStatusIcon.setImageResource(R.drawable.ic_lock);
            tvStatusTitle.setTextColor(ContextCompat.getColor(this, R.color.wrong));
        } else {
            ivStatusIcon.setImageResource(R.drawable.ic_lock);
            tvStatusTitle.setTextColor(ContextCompat.getColor(this, R.color.black));
        }

        // Button Visibility
        btnStartQuiz.setVisibility(View.GONE);
        btnRequestReattempt.setVisibility("locked".equals(type) || "rejected".equals(type) ? View.VISIBLE : View.GONE);
        btnStartQuizAgain.setVisibility("approved".equals(type) ? View.VISIBLE : View.GONE);
        btnViewAnswersHome.setVisibility(View.VISIBLE);
        
        btnRequestReattempt.setEnabled(!"pending".equals(type));
    }

    private void requestReattempt() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        if ("pending".equals(latestRequestStatus)) {
            Toast.makeText(this, "Request already pending.", Toast.LENGTH_SHORT).show();
            return;
        }

        btnRequestReattempt.setEnabled(false);
        btnRequestReattempt.setText("Sending...");

        Map<String, Object> request = new HashMap<>();
        request.put("userId", user.getUid());
        request.put("username", username);
        request.put("email", userEmail);
        request.put("quizId", QUIZ_ID);
        request.put("status", "pending");
        request.put("requestedAt", FieldValue.serverTimestamp());
        request.put("previousScore", currentLastScore);

        db.collection("ReattemptRequests").add(request)
                .addOnSuccessListener(documentReference -> {
                    btnRequestReattempt.setEnabled(true);
                    btnRequestReattempt.setText("Request New Attempt");
                    Toast.makeText(this, "Request Sent Successfully", Toast.LENGTH_SHORT).show();
                    // Listener will automatically pick up the new pending request
                })
                .addOnFailureListener(e -> {
                    btnRequestReattempt.setEnabled(true);
                    btnRequestReattempt.setText("Request New Attempt");
                    Toast.makeText(this, "Failed to send request: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }
}
