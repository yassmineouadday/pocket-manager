package com.example.recyclersleam.controller;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.recyclersleam.Adapter.ExpenseAdapter;
import com.example.recyclersleam.Entity.Expense;
import com.example.recyclersleam.Location.LocationStats;
import com.example.recyclersleam.R;
import com.example.recyclersleam.Util.MyDataBase;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.List;
import java.util.Locale;

public class ExpenseListActivity extends AppCompatActivity {

    private RecyclerView rvExpenses;
    private FloatingActionButton fabAddExpense;
    private FloatingActionButton fabShowMap;
    private MyDataBase db;
    private int userId;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_expense_list);

        // Get User ID from Intent
        userId = getIntent().getIntExtra("userId", -1);

        rvExpenses = findViewById(R.id.rvExpenses);
        fabAddExpense = findViewById(R.id.fabAddExpense);
        fabShowMap = findViewById(R.id.fabShowMap);

        db = MyDataBase.getAppDataBase(this);

        rvExpenses.setLayoutManager(new LinearLayoutManager(this));

        loadExpenses();

        // Ouvrir l'écran d'ajout
        fabAddExpense.setOnClickListener(v -> {
            Intent intent = new Intent(ExpenseListActivity.this, AddExpenseActivity.class);
            intent.putExtra("userId", userId);
            startActivity(intent);
        });

        // OUVRIR LA CARTE GLOBALE
        fabShowMap.setOnClickListener(v -> {
            Intent intent = new Intent(ExpenseListActivity.this, GlobalMapActivity.class);
            intent.putExtra("userId", userId);
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadExpenses();
    }

    private void loadExpenses() {
        new Thread(() -> {
            // 1. Load Expenses List (Filtered by User)
            List<Expense> expenses;
            if (userId != -1) {
                expenses = db.ExpenseDao().getAllExpensesByUser(userId);
            } else {
                expenses = db.ExpenseDao().getAllExpenses(); // Fallback if no user
            }

            runOnUiThread(() -> {
                ExpenseAdapter adapter = new ExpenseAdapter(expenses, db.LocationDao());
                rvExpenses.setAdapter(adapter);
            });
        }).start();
    }
}
