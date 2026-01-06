package com.example.pocketmanager.Location;

import androidx.room.ColumnInfo;
import com.example.pocketmanager.Expenses.Expense;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.PrimaryKey;

import static androidx.room.ForeignKey.CASCADE;

@Entity(tableName = "location", foreignKeys = @ForeignKey(entity = Expense.class, parentColumns = "id", childColumns = "expense_id", onDelete = CASCADE // Si
                                                                                                                                                        // la
                                                                                                                                                        // dépense
                                                                                                                                                        // est
                                                                                                                                                        // supprimée,
                                                                                                                                                        // la
                                                                                                                                                        // position
                                                                                                                                                        // l'est
                                                                                                                                                        // aussi
))
public class LocationEntity {

    @PrimaryKey(autoGenerate = true)
    public int id;

    @ColumnInfo(name = "expense_id", index = true)
    public int expenseId;

    public double latitude;
    public double longitude;
    public String adresse;
}