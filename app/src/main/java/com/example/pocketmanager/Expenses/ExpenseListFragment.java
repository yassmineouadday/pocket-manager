package com.example.pocketmanager.Expenses;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.pocketmanager.Expenses.Expense;
import com.example.pocketmanager.Location.GlobalMapActivity;
import com.example.pocketmanager.MainActivity;
import com.example.pocketmanager.R;
import com.example.pocketmanager.Expenses.ExpenseStorage; // Assuming ExpenseStorage is in same package, likely need check.

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;

public class ExpenseListFragment extends Fragment {

    private RecyclerView recyclerView;
    private FloatingActionButton fabAddExpense;
    private FloatingActionButton fabShowMap;
    private ArrayList<Expense> expenses;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.activity_expense_list, container, false);

        recyclerView = view.findViewById(R.id.rvExpenses);
        fabAddExpense = view.findViewById(R.id.fabAddExpense);
        fabShowMap = view.findViewById(R.id.fabShowMap);

        if (recyclerView != null) {
            recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
            expenses = ExpenseStorage.loadExpenses(requireContext());

            // ADAPTER BROKEN AFTER REFACTOR (This legacy fragment uses a different adapter
            // signature)
            // ExpenseAdapter adapter = new ExpenseAdapter(expenses, ...);
            // recyclerView.setAdapter(adapter);
        }

        if (fabAddExpense != null) {
            fabAddExpense.setOnClickListener(v -> {
                requireActivity()
                        .getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragmentContainer, new AddExpenseFragment())
                        .addToBackStack(null)
                        .commit();
            });
        }

        // CORRECTION : Activer le clic sur le bouton carte
        if (fabShowMap != null) {
            fabShowMap.setOnClickListener(v -> {
                Intent intent = new Intent(getContext(), GlobalMapActivity.class);
                startActivity(intent);
            });
        }

        if (requireActivity() instanceof MainActivity) {
            ((MainActivity) requireActivity()).showBack(false);
        }

        return view;
    }
}