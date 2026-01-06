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
}