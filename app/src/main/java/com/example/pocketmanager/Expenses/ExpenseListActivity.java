package com.example.pocketmanager.Expenses;

import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.room.Room;

import com.example.pocketmanager.AppDatabase;
import com.example.pocketmanager.Expenses.AddExpenseActivity;
import com.example.pocketmanager.Location.GlobalMapActivity;
import com.example.pocketmanager.R;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;

import android.widget.TextView;
import com.example.pocketmanager.Location.LocationStats;
import java.util.Locale;

public class ExpenseListActivity extends AppCompatActivity {

    private RecyclerView rvExpenses;
    private FloatingActionButton fabAddExpense;
    private FloatingActionButton fabShowMap;
    private TextView tvTotalAmount;
    private TextView tvTransactionCount;
    private TextView tvTopLocations;
    private AppDatabase db;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_expense_list);

        rvExpenses = findViewById(R.id.rvExpenses);
        fabAddExpense = findViewById(R.id.fabAddExpense);
        fabShowMap = findViewById(R.id.fabShowMap);
        tvTotalAmount = findViewById(R.id.tvTotalAmount);
        tvTransactionCount = findViewById(R.id.tvTransactionCount);
        tvTopLocations = findViewById(R.id.tvTopLocations);

        db = Room.databaseBuilder(
                getApplicationContext(),
                AppDatabase.class,
                "pocket_manager_db").allowMainThreadQueries()
                .fallbackToDestructiveMigration() // CORRECTION : Permet de passer de v1 à v2 en effaçant les données
                .build();

        rvExpenses.setLayoutManager(new LinearLayoutManager(this));

        loadExpenses();

        // Ouvrir l'écran d'ajout
        fabAddExpense.setOnClickListener(v -> {
            Intent intent = new Intent(ExpenseListActivity.this, AddExpenseActivity.class);
            startActivity(intent);
        });

        // OUVRIR LA CARTE GLOBALE (Ta tâche)
        fabShowMap.setOnClickListener(v -> {
            Intent intent = new Intent(ExpenseListActivity.this, GlobalMapActivity.class);
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadExpenses();
    }

    private void loadExpenses() {
        // 1. Load Expenses List
        List<Expense> expenses = db.expenseDao().getAllExpenses();
        ExpenseAdapter adapter = new ExpenseAdapter(expenses, db.locationDao());
        rvExpenses.setAdapter(adapter);

        // 2. Calculate Global Stats
        double totalAmount = 0;
        for (Expense e : expenses) {
            totalAmount += e.getAmount();
        }
        int count = expenses.size();

        tvTotalAmount.setText(String.format(Locale.getDefault(), "%.2f DT", totalAmount));
        tvTransactionCount.setText(String.valueOf(count));

        // 3. Load Location Stats
        List<LocationStats> topLocations = db.locationDao().getTopSpendingLocations();
        if (topLocations != null && !topLocations.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            for (LocationStats stat : topLocations) {
                if (stat.address != null && !stat.address.isEmpty()) {
                    sb.append("📍 ").append(stat.address)
                            .append(": ").append(String.format(Locale.getDefault(), "%.1f DT", stat.totalAmount))
                            .append("\n");
                }
            }
            tvTopLocations.setText(sb.toString().trim());
        } else {
            tvTopLocations.setText("No location data recorded yet.");
        }
    }
}