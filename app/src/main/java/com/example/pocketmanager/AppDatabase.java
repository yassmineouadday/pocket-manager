package com.example.pocketmanager;

import androidx.room.Database;
import androidx.room.RoomDatabase;

import com.example.pocketmanager.Expenses.Expense;
import com.example.pocketmanager.Expenses.ExpenseDao;
import com.example.pocketmanager.Location.LocationEntity;
import com.example.pocketmanager.Location.LocationDao;

@Database(entities = { Expense.class, LocationEntity.class }, version = 2, // Passage en version 2 car le schéma a
                                                                           // changé
        exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {
    public abstract ExpenseDao expenseDao();

    public abstract LocationDao locationDao();
}
