package com.example.quizzleuser;

import java.io.Serializable;

public class ReviewItem implements Serializable {
    private String questionText;
    private String userSelectedAnswer;
    private String correctAnswer;
    private boolean isCorrect;
    private boolean isSkipped;
    private boolean isTimeout;

    public ReviewItem(String questionText, String userSelectedAnswer, String correctAnswer, boolean isCorrect, boolean isSkipped, boolean isTimeout) {
        this.questionText = questionText;
        this.userSelectedAnswer = userSelectedAnswer;
        this.correctAnswer = correctAnswer;
        this.isCorrect = isCorrect;
        this.isSkipped = isSkipped;
        this.isTimeout = isTimeout;
    }

    public String getQuestionText() {
        return questionText;
    }

    public String getUserSelectedAnswer() {
        return userSelectedAnswer;
    }

    public String getCorrectAnswer() {
        return correctAnswer;
    }

    public boolean isCorrect() {
        return isCorrect;
    }

    public boolean isSkipped() {
        return isSkipped;
    }

    public boolean isTimeout() {
        return isTimeout;
    }
}
