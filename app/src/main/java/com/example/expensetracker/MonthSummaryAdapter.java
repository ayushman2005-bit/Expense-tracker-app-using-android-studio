package com.example.expensetracker;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.Locale;

public class MonthSummaryAdapter extends RecyclerView.Adapter<MonthSummaryAdapter.ViewHolder> {

    private final List<MonthSummary> summaryList;
    private final OnMonthClickListener listener;

    public interface OnMonthClickListener {
        void onMonthClick(MonthSummary summary);
    }

    public MonthSummaryAdapter(List<MonthSummary> summaryList, OnMonthClickListener listener) {
        this.summaryList = summaryList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_month_summary, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        MonthSummary summary = summaryList.get(position);
        holder.tvMonth.setText(summary.getLabel());
        holder.tvTotal.setText(String.format(Locale.getDefault(), "\u20B9%.2f", summary.getTotal()));
        String itemLabel = summary.getItemCount() == 1
                ? "1 item"
                : summary.getItemCount() + " items";
        holder.tvCount.setText(itemLabel);
        holder.itemView.setOnClickListener(v -> listener.onMonthClick(summary));
    }

    @Override
    public int getItemCount() {
        return summaryList.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {

        TextView tvMonth, tvTotal, tvCount;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMonth = itemView.findViewById(R.id.tvMonth);
            tvTotal = itemView.findViewById(R.id.tvMonthTotal);
            tvCount = itemView.findViewById(R.id.tvMonthCount);
        }
    }
}
