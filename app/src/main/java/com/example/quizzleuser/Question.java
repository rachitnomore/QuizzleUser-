package com.example.quizzleuser;

public class Question {
    private String question;
    private String questionA;
    private String questionB;
    private String questionC;
    private String questionD;
    private String correctAnswer;

    // Required no-argument constructor for Firestore
    public Question() {
    }

    public Question(String question, String questionA, String questionB, String questionC, String questionD, String correctAnswer) {
        this.question = question;
        this.questionA = questionA;
        this.questionB = questionB;
        this.questionC = questionC;
        this.questionD = questionD;
        this.correctAnswer = correctAnswer;
    }

    public String getQuestion() {
        return question;
    }

    public String getQuestionA() {
        return questionA;
    }

    public String getQuestionB() {
        return questionB;
    }

    public String getQuestionC() {
        return questionC;
    }

    public String getQuestionD() {
        return questionD;
    }

    public String getCorrectAnswer() {
        return correctAnswer;
    }

    public void setQuestion(String question) {
        this.question = question;
    }

    public void setQuestionA(String questionA) {
        this.questionA = questionA;
    }

    public void setQuestionB(String questionB) {
        this.questionB = questionB;
    }

    public void setQuestionC(String questionC) {
        this.questionC = questionC;
    }

    public void setQuestionD(String questionD) {
        this.questionD = questionD;
    }

    public void setCorrectAnswer(String correctAnswer) {
        this.correctAnswer = correctAnswer;
    }
}