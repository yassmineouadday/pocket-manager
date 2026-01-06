package com.example.pocketmanager.Expenses;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.room.Room;

import com.example.pocketmanager.AppDatabase;
import com.example.pocketmanager.Expenses.ExchangeRateApi;
import com.example.pocketmanager.Expenses.Expense;
import com.example.pocketmanager.Location.LocationEntity;
import com.example.pocketmanager.R;

import java.io.File;

public class ViewExpenseActivity extends AppCompatActivity {

    public static final String EXTRA_EXPENSE_ID = "expense_id";

    private EditText etTitle, etAmount;
    private ImageView imgReceipt;
    private Spinner spinnerCurrency;
    private Button btnConvert, btnUpdate, btnDelete;
    private TextView tvConverted, tvViewAddress;

    private int expenseId = -1;
    private Expense currentExpense;
    private AppDatabase db;
    private boolean isEditing = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_view_expense);

        etTitle = findViewById(R.id.etViewTitle);
        etAmount = findViewById(R.id.etViewAmount);
        imgReceipt = findViewById(R.id.imgViewReceipt);
        tvViewAddress = findViewById(R.id.tvViewAddress);
        spinnerCurrency = findViewById(R.id.spinnerCurrency);
        btnConvert = findViewById(R.id.btnConvert);
        btnUpdate = findViewById(R.id.btnUpdate);
        btnDelete = findViewById(R.id.btnDelete);
        tvConverted = findViewById(R.id.tvConverted);

        // Database Init
        db = Room.databaseBuilder(getApplicationContext(), AppDatabase.class, "pocket_manager_db")
                .allowMainThreadQueries()
                .build();

        // Get Intent Data
        if (getIntent().hasExtra(EXTRA_EXPENSE_ID)) {
            expenseId = getIntent().getIntExtra(EXTRA_EXPENSE_ID, -1);
            loadData();
        } else {
            Toast.makeText(this, "Erreur : dépense non trouvée", Toast.LENGTH_SHORT).show();
            finish();
        }

        setupSpinner();
        lockEditing();

        btnConvert.setOnClickListener(v -> convertAmount());
        btnUpdate.setOnClickListener(v -> handleUpdate());
        btnDelete.setOnClickListener(v -> deleteExpense());

        // Image Click -> Full Screen (Optional, logic copied from Fragment)
        imgReceipt.setOnClickListener(v -> {
            if (currentExpense != null && currentExpense.getImagePath() != null) {
                // Here we could start a FullImageActivity if we created one, or just ignore for
                // now
                // leaving placeholder for future logic
                Toast.makeText(this, "Agrandissement non supporté dans cette vue pour l'instant", Toast.LENGTH_SHORT)
                        .show();
            }
        });
    }

    private void loadData() {
        currentExpense = db.expenseDao().getExpenseById(expenseId);
        if (currentExpense == null) {
            Toast.makeText(this, "Dépense introuvable", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        etTitle.setText(currentExpense.getTitle());
        etAmount.setText(String.valueOf(currentExpense.getAmount()));

        // Image
        if (currentExpense.getImagePath() != null && !currentExpense.getImagePath().isEmpty()) {
            File imgFile = new File(currentExpense.getImagePath());
            if (imgFile.exists()) {
                imgReceipt.setImageURI(Uri.fromFile(imgFile));
            }
        }

        // Location
        LocationEntity loc = db.locationDao().getLocationForExpense(expenseId);
        if (loc != null && loc.adresse != null) {
            tvViewAddress.setText("Adresse : " + loc.adresse);
        } else {
            tvViewAddress.setText("Adresse : Non enregistrée");
        }
    }

    private void setupSpinner() {
        String[] currencies = { "EUR", "USD" };
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                currencies);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCurrency.setAdapter(adapter);
    }

    private void lockEditing() {
        etTitle.setEnabled(false);
        etAmount.setEnabled(false);
        btnUpdate.setText("Modifier la dépense");
        isEditing = false;
    }

    private void unlockEditing() {
        etTitle.setEnabled(true);
        etAmount.setEnabled(true);
        etTitle.requestFocus();
        btnUpdate.setText("Enregistrer les modifications");
        isEditing = true;
    }

    private void handleUpdate() {
        if (!isEditing) {
            unlockEditing();
        } else {
            updateExpense();
        }
    }

    private void updateExpense() {
        if (currentExpense == null)
            return;

        currentExpense.setTitle(etTitle.getText().toString());
        try {
            currentExpense.setAmount(Double.parseDouble(etAmount.getText().toString()));
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Montant invalide", Toast.LENGTH_SHORT).show();
            return;
        }

        db.expenseDao().updateExpense(currentExpense);
        Toast.makeText(this, "Dépense mise à jour", Toast.LENGTH_SHORT).show();
        lockEditing();

        // Notify result to update list?
        // Ideally we should setup setResult, but simple resume in ListActivity handles
        // reload
    }

    private void deleteExpense() {
        if (currentExpense != null) {
            db.expenseDao().deleteExpense(currentExpense);
            Toast.makeText(this, "Dépense supprimée", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void convertAmount() {
        double amountDT;
        try {
            amountDT = Double.parseDouble(etAmount.getText().toString());
        } catch (NumberFormatException e) {
            return;
        }

        String currency = spinnerCurrency.getSelectedItem().toString();
        double rateDtToEur = 1 / 3.3;

        if (currency.equals("EUR")) {
            tvConverted.setText(String.format("Montant converti : %.2f EUR", amountDT * rateDtToEur));
            return;
        }

        new Thread(() -> {
            try {
                double rate = ExchangeRateApi.getRate("EUR", "USD");
                double result = amountDT * rateDtToEur * rate;
                runOnUiThread(() -> tvConverted.setText(String.format("Montant converti : %.2f USD", result)));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }
}
