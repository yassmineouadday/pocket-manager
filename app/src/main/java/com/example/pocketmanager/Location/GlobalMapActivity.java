package com.example.pocketmanager.Location;

import android.os.Bundle;
import android.preference.PreferenceManager;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.room.Room;

import com.example.pocketmanager.AppDatabase;
import com.example.pocketmanager.Expenses.Expense;
import com.example.pocketmanager.R;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import androidx.core.content.ContextCompat;
import android.graphics.drawable.Drawable;

import java.util.List;

public class GlobalMapActivity extends AppCompatActivity {

    private MapView map;
    private AppDatabase db;
    private EditText etSearchMap;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Charger la config d'Osmdroid avant le setContentView
        Configuration.getInstance().load(this, PreferenceManager.getDefaultSharedPreferences(this));
        // Important pour qu'OpenStreetMap accepte les requêtes de tuiles
        Configuration.getInstance().setUserAgentValue(getPackageName());

        // CRITIQUE: Configurer le répertoire de cache pour éviter les problèmes de
        // permissions
        Configuration.getInstance().setOsmdroidBasePath(getFilesDir());
        Configuration.getInstance().setOsmdroidTileCache(new java.io.File(getFilesDir(), "osmdroid/tiles"));

        setContentView(R.layout.activity_global_map);

        map = findViewById(R.id.globalMap);
        etSearchMap = findViewById(R.id.etSearchMap);

        if (map == null) {
            Toast.makeText(this, "Erreur : Map non trouvée", Toast.LENGTH_SHORT).show();
            return;
        }

        // Configuration de base de la carte
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(true);
        map.setBuiltInZoomControls(false); // Désactiver les boutons de zoom par défaut
        map.getController().setZoom(13.0);
        map.setExpectedCenter(new GeoPoint(36.8065, 10.1686)); // Centrer sur Tunis par défaut
        map.invalidate(); // Force le rechargement des tuiles

        db = Room.databaseBuilder(getApplicationContext(), AppDatabase.class, "pocket_manager_db")
                .allowMainThreadQueries()
                .fallbackToDestructiveMigration() // Évite les crashs si on change le schéma
                .build();

        displayExpenses("");

        etSearchMap.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                displayExpenses(s.toString().trim().toLowerCase());
            }
        });
    }

    private void displayExpenses(String query) {
        if (map == null)
            return;

        map.getOverlays().clear();
        List<LocationEntity> locations = db.locationDao().getAllLocations();

        if (locations.isEmpty() && query.isEmpty()) {
            Toast.makeText(this, "Aucune dépense avec position enregistrée", Toast.LENGTH_SHORT).show();
        }

        GeoPoint firstPoint = null;

        for (LocationEntity loc : locations) {
            Expense expense = db.expenseDao().getExpenseById(loc.expenseId);
            if (expense == null)
                continue;

            String titre = expense.getTitle().toLowerCase();
            String prix = String.valueOf(expense.getAmount());
            String adresse = (loc.adresse != null) ? loc.adresse.toLowerCase() : "";

            if (query.isEmpty() || titre.contains(query) || prix.contains(query) || adresse.contains(query)) {
                GeoPoint point = new GeoPoint(loc.latitude, loc.longitude);
                if (firstPoint == null)
                    firstPoint = point;

                Marker marker = new Marker(map);
                marker.setPosition(point);
                marker.setTitle(expense.getTitle() + " (" + expense.getAmount() + " DT)");
                marker.setSnippet(loc.adresse != null ? loc.adresse : "Pas d'adresse");
                
                // Définir l'icône du marker avec redimensionnement
                Drawable markerDrawable = ContextCompat.getDrawable(this, R.drawable.ic_map_marker);
                if (markerDrawable != null) {
                    marker.setIcon(markerDrawable);
                }
                
                marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);

                map.getOverlays().add(marker);
            }
        }

        if (firstPoint != null) {
            map.getController().setCenter(firstPoint);
        }

        map.invalidate(); // Forcer le rafraîchissement
    }

    @Override
    public void onResume() {
        super.onResume();
        if (map != null)
            map.onResume();
    }

    @Override
    public void onPause() {
        super.onPause();
        if (map != null)
            map.onPause();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (map != null) {
            map.onDetach();
        }
    }
}