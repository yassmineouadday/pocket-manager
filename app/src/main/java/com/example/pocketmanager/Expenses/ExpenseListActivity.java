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

public class ExpenseListActivity extends AppCompatActivity {

    private RecyclerView rvExpenses;
    private FloatingActionButton fabAddExpense;
    private FloatingActionButton fabShowMap;
    private AppDatabase db;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_expense_list);

        rvExpenses = findViewById(R.id.rvExpenses);
        fabAddExpense = findViewById(R.id.fabAddExpense);
        fabShowMap = findViewById(R.id.fabShowMap);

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
        List<Expense> expenses = db.expenseDao().getAllExpenses();
        ExpenseAdapter adapter = new ExpenseAdapter(expenses, db.locationDao());
        rvExpenses.setAdapter(adapter);
    }
}