package com.example.pocketmanager.Expenses;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface ExpenseDao {

    @Insert
    long insertExpense(Expense expense);
    // long = Room te renvoie l'id généré

    @Query("SELECT * FROM expense")
    List<Expense> getAllExpenses();

    @Query("SELECT * FROM expense WHERE id = :id")
    Expense getExpenseById(int id);

    @androidx.room.Update
    void updateExpense(Expense expense);

    @androidx.room.Delete
    void deleteExpense(Expense expense);
}