package com.example.quizzleuser;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class ReviewAdapter extends RecyclerView.Adapter<ReviewAdapter.ViewHolder> {

    private List<ReviewItem> reviewItems;

    public ReviewAdapter(List<ReviewItem> reviewItems) {
        this.reviewItems = reviewItems;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_review, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ReviewItem item = reviewItems.get(position);
        
        holder.tvQuestionNum.setText("Question " + (position + 1));
        holder.tvQuestionText.setText(item.getQuestionText());
        holder.tvUserAnswer.setText(item.getUserSelectedAnswer());
        
        if (item.isTimeout()) {
            holder.tvStatus.setText("⏳ Time Out");
            holder.tvStatus.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), android.R.color.holo_orange_dark));
            holder.layoutCorrectAnswer.setVisibility(View.VISIBLE);
            holder.tvCorrectAnswer.setText(item.getCorrectAnswer());
        } else if (item.isSkipped()) {
            holder.tvStatus.setText("⏭ Skipped");
            holder.tvStatus.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), android.R.color.darker_gray));
            holder.layoutCorrectAnswer.setVisibility(View.VISIBLE);
            holder.tvCorrectAnswer.setText(item.getCorrectAnswer());
        } else if (item.isCorrect()) {
            holder.tvStatus.setText("✅ Correct");
            holder.tvStatus.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.correct));
            holder.layoutCorrectAnswer.setVisibility(View.GONE);
        } else {
            holder.tvStatus.setText("❌ Wrong");
            holder.tvStatus.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.wrong));
            holder.layoutCorrectAnswer.setVisibility(View.VISIBLE);
            holder.tvCorrectAnswer.setText(item.getCorrectAnswer());
        }
    }

    @Override
    public int getItemCount() {
        return reviewItems.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvQuestionNum, tvQuestionText, tvUserAnswer, tvStatus, tvCorrectAnswer;
        LinearLayout layoutCorrectAnswer;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvQuestionNum = itemView.findViewById(R.id.tvReviewQuestionNum);
            tvQuestionText = itemView.findViewById(R.id.tvReviewQuestionText);
            tvUserAnswer = itemView.findViewById(R.id.tvUserAnswer);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvCorrectAnswer = itemView.findViewById(R.id.tvCorrectAnswer);
            layoutCorrectAnswer = itemView.findViewById(R.id.layoutCorrectAnswer);
        }
    }
}
