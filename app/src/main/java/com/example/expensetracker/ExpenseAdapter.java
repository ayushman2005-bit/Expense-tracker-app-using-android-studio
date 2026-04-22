package com.example.expensetracker;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ExpenseAdapter extends RecyclerView.Adapter<ExpenseAdapter.ViewHolder> {

    List<Expense> expenseList;
    Context context;
    OnExpenseDeleted listener;
    DateFormat dateFormat;

    public interface OnExpenseDeleted {
        void onDelete(Expense deletedExpense);
    }

    public ExpenseAdapter(Context context, List<Expense> expenseList, OnExpenseDeleted listener) {
        this.context = context;
        this.expenseList = expenseList;
        this.listener = listener;
        this.dateFormat = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_expense, parent, false);

        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {

        Expense expense = expenseList.get(position);

        holder.tvTitle.setText(expense.getTitle());
        holder.tvAmount.setText(String.format(Locale.getDefault(), "\u20B9%.2f", expense.getAmount()));

        boolean showDate = position == 0
                || expense.getDateMillis() != expenseList.get(position - 1).getDateMillis();
        if (showDate) {
            holder.tvDate.setVisibility(View.VISIBLE);
            holder.tvDate.setText(dateFormat.format(new Date(expense.getDateMillis())));
        } else {
            holder.tvDate.setVisibility(View.GONE);
        }

        holder.itemView.setOnLongClickListener(v -> {

            new MaterialAlertDialogBuilder(context)
                    .setTitle("Delete Expense")
                    .setMessage("Are you sure you want to delete?")
                    .setPositiveButton("Yes", (dialog, which) -> {

                        int adapterPosition = holder.getBindingAdapterPosition();
                        if (adapterPosition == RecyclerView.NO_POSITION) {
                            return;
                        }
                        Expense deletedExpense = expenseList.get(adapterPosition);
                        expenseList.remove(adapterPosition);
                        notifyDataSetChanged();
                        listener.onDelete(deletedExpense);

                    })
                    .setNegativeButton("No", null)
                    .show();

            return true;
        });
    }

    @Override
    public int getItemCount() {
        return expenseList.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {

        TextView tvTitle, tvAmount, tvDate;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);

            tvDate = itemView.findViewById(R.id.tvDate);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvAmount = itemView.findViewById(R.id.tvAmount);
        }
    }
}
