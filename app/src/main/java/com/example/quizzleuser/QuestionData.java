package com.example.quizzleuser;

import java.util.ArrayList;
import java.util.List;

public class QuestionData {
    public static List<Question> getQuestions() {
        List<Question> questions = new ArrayList<>();

        questions.add(new Question(
                "What is the capital of France?",
                "Berlin", "London", "Paris", "Madrid",
                "C"
        ));

        questions.add(new Question(
                "Which planet is known as the Red Planet?",
                "Venus", "Mars", "Jupiter", "Saturn",
                "B"
        ));

        questions.add(new Question(
                "Who wrote 'Romeo and Juliet'?",
                "Charles Dickens", "William Shakespeare", "Mark Twain", "Jane Austen",
                "B"
        ));

        questions.add(new Question(
                "What is the largest mammal on Earth?",
                "Elephant", "Blue Whale", "Giraffe", "Hippopotamus",
                "B"
        ));

        questions.add(new Question(
                "Which element has the chemical symbol 'O'?",
                "Gold", "Silver", "Oxygen", "Iron",
                "C"
        ));

        questions.add(new Question(
                "How many continents are there on Earth?",
                "5", "6", "7", "8",
                "C"
        ));

        questions.add(new Question(
                "Which is the longest river in the world?",
                "Amazon", "Nile", "Mississippi", "Yangtze",
                "B"
        ));

        questions.add(new Question(
                "What is the boiling point of water in Celsius?",
                "90°C", "100°C", "110°C", "120°C",
                "B"
        ));

        questions.add(new Question(
                "Who painted the Mona Lisa?",
                "Vincent van Gogh", "Pablo Picasso", "Leonardo da Vinci", "Claude Monet",
                "C"
        ));

        questions.add(new Question(
                "Which is the smallest country in the world?",
                "Monaco", "Malta", "Vatican City", "San Marino",
                "C"
        ));

        return questions;
    }
}