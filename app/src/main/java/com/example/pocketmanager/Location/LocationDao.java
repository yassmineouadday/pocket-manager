package com.example.pocketmanager.Location;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface LocationDao {

    @Insert
    void insertLocation(LocationEntity location); // ← utilise LocationEntity

    @Query("SELECT * FROM location WHERE expense_id = :expenseId")
    LocationEntity getLocationForExpense(int expenseId);

    @Query("SELECT * FROM location")
    List<LocationEntity> getAllLocations();

    // Statistiques par lieu (Top 3)
    @Query("SELECT l.adresse as address, SUM(e.amount) as totalAmount " +
            "FROM location l " +
            "JOIN expense e ON l.expense_id = e.id " +
            "WHERE l.adresse IS NOT NULL AND l.adresse != '' " +
            "GROUP BY l.adresse " +
            "ORDER BY totalAmount DESC " +
            "LIMIT 3")
    List<LocationStats> getTopSpendingLocations();
}