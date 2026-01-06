package com.example.pocketmanager.Expenses;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.provider.MediaStore;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.room.Room;

import com.example.pocketmanager.AppDatabase;
import com.example.pocketmanager.Expenses.Expense;
import com.example.pocketmanager.Location.GeocodingApi;
import com.example.pocketmanager.Location.GeocodingResponse;
import com.example.pocketmanager.Location.LocationEntity;
import com.example.pocketmanager.R;

import org.osmdroid.config.Configuration;
import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.views.overlay.Marker;

public class AddExpenseActivity extends AppCompatActivity {

    private static final int LOCATION_REQUEST_CODE = 100;
    private static final int CAMERA_REQUEST_CODE = 101;
    private GeocodingApi geocodingApi;

    private EditText etTitle;
    private EditText etAmount;
    private Button btnGetLocation;
    private Button btnSaveExpense;
    private Button btnPhoto;
    private ImageView imgReceipt;
    private TextView tvLatitude;
    private TextView tvLongitude;
    private TextView tvAddress;

    private MapView map;
    private Marker marker;
    private LocationManager locationManager;
    private AppDatabase db;
    
    private Bitmap receiptBitmap;
    private String imagePath = "";

    private boolean isGpsCaptured = false;

    private ActivityResultLauncher<Intent> cameraLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Bundle extras = result.getData().getExtras();
                    if (extras != null) {
                        receiptBitmap = (Bitmap) extras.get("data");
                        imgReceipt.setImageBitmap(receiptBitmap);
                        imagePath = saveImage(receiptBitmap);
                        Toast.makeText(this, "Photo capturée !", Toast.LENGTH_SHORT).show();
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Configuration.getInstance().load(this, PreferenceManager.getDefaultSharedPreferences(this));
        // Important pour qu'OpenStreetMap accepte les requêtes de tuiles
        Configuration.getInstance().setUserAgentValue(getPackageName());

        // CRITIQUE: Configurer le répertoire de cache pour éviter les problèmes de
        // permissions
        Configuration.getInstance().setOsmdroidBasePath(getFilesDir());
        Configuration.getInstance().setOsmdroidTileCache(new java.io.File(getFilesDir(), "osmdroid/tiles"));

        setContentView(R.layout.activity_add_expense);

        etTitle = findViewById(R.id.etTitle);
        etAmount = findViewById(R.id.etAmount);
        btnGetLocation = findViewById(R.id.btnGetLocation);
        btnSaveExpense = findViewById(R.id.btnSaveExpense);
        btnPhoto = findViewById(R.id.btnPhoto);
        imgReceipt = findViewById(R.id.imgReceipt);
        tvLatitude = findViewById(R.id.tvLatitude);
        tvLongitude = findViewById(R.id.tvLongitude);
        tvAddress = findViewById(R.id.tvAddress);

        map = findViewById(R.id.map);
        // Configuration de base de la carte
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(true);
        map.getController().setZoom(15.0);
        map.invalidate(); // Force le rechargement des tuiles

        marker = new Marker(map);
        marker.setTitle("Lieu de la dépense");
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        map.getOverlays().add(marker);

        MapEventsOverlay mapEventsOverlay = new MapEventsOverlay(new MapEventsReceiver() {
            @Override
            public boolean singleTapConfirmedHelper(GeoPoint p) {
                return false;
            }

            @Override
            public boolean longPressHelper(GeoPoint p) {
                if (isGpsCaptured) {
                    updateLocationAndAddress(p);
                } else {
                    Toast.makeText(AddExpenseActivity.this, "Position GPS d'abord !", Toast.LENGTH_SHORT).show();
                }
                return true;
            }
        });
        map.getOverlays().add(mapEventsOverlay);

        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl("https://nominatim.openstreetmap.org/")
                .addConverterFactory(GsonConverterFactory.create())
                .build();
        geocodingApi = retrofit.create(GeocodingApi.class);

        // Même configuration que les autres écrans : si le schéma change, on recrée la
        // DB
        db = Room.databaseBuilder(getApplicationContext(), AppDatabase.class, "pocket_manager_db")
                .allowMainThreadQueries()
                .fallbackToDestructiveMigration()
                .build();

        btnGetLocation.setOnClickListener(view -> checkPermissionAndRequestLocation());
        btnSaveExpense.setOnClickListener(view -> saveExpenseWithLocation());
        btnPhoto.setOnClickListener(view -> checkCameraPermissionAndOpenCamera());
    }

    private void checkPermissionAndRequestLocation() {
        if (ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[] { Manifest.permission.ACCESS_FINE_LOCATION }, LOCATION_REQUEST_CODE);
        } else {
            requestGpsLocation();
        }
    }

    private void requestGpsLocation() {
        if (ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED)
            return;
        if (!locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            Toast.makeText(this, "Activez le GPS", Toast.LENGTH_SHORT).show();
            return;
        }
        tvAddress.setText("Recherche GPS...");
        locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 2000, 0, new LocationListener() {
            @Override
            public void onLocationChanged(@NonNull Location location) {
                isGpsCaptured = true;
                GeoPoint point = new GeoPoint(location.getLatitude(), location.getLongitude());
                map.getController().animateTo(point);
                map.getController().setZoom(18.0);
                updateLocationAndAddress(point);
                locationManager.removeUpdates(this);
            }

            @Override
            public void onStatusChanged(String provider, int status, Bundle extras) {
            }

            @Override
            public void onProviderEnabled(@NonNull String provider) {
            }

            @Override
            public void onProviderDisabled(@NonNull String provider) {
            }
        });
    }

    private void updateLocationAndAddress(GeoPoint point) {
        tvLatitude.setText("Latitude : " + point.getLatitude());
        tvLongitude.setText("Longitude : " + point.getLongitude());
        marker.setPosition(point);
        map.invalidate();

        tvAddress.setText("Recherche de l'adresse...");

        // On demande l'adresse en Français et Arabe ensemble
        geocodingApi.reverseGeocode(point.getLatitude(), point.getLongitude(), "json", "PocketManager/1.0", "fr,ar")
                .enqueue(new Callback<GeocodingResponse>() {
                    @Override
                    public void onResponse(Call<GeocodingResponse> call, Response<GeocodingResponse> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            String finalAddr = response.body().displayName;
                            tvAddress.setText("Adresse : " + finalAddr);
                        } else {
                            tvAddress.setText("Adresse : Introuvable");
                        }
                    }

                    @Override
                    public void onFailure(Call<GeocodingResponse> call, Throwable t) {
                        tvAddress.setText("Erreur réseau : " + t.getMessage());
                    }
                });
    }

    private void saveExpenseWithLocation() {
        String inputTitle = etTitle.getText().toString().trim();
        String inputAmount = etAmount.getText().toString().trim();

        if (inputTitle.isEmpty() || inputAmount.isEmpty()) {
            Toast.makeText(this, "Saisir titre et montant", Toast.LENGTH_SHORT).show();
            return;
        }

        double montant;
        try {
            montant = Double.parseDouble(inputAmount);
        } catch (Exception e) {
            return;
        }

        Expense expense = new Expense();
        expense.userId = 1;
        expense.setTitle(inputTitle); // Utilisation des Setters du collègue
        expense.setAmount(montant);
        expense.date = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        
        // Sauvegarder le chemin de l'image si elle existe
        if (!imagePath.isEmpty()) {
            expense.setImagePath(imagePath);
        }

        long expenseId = db.expenseDao().insertExpense(expense);

        if (marker.getPosition() != null && isGpsCaptured) {
            LocationEntity locEntity = new LocationEntity();
            locEntity.expenseId = (int) expenseId;
            locEntity.latitude = marker.getPosition().getLatitude();
            locEntity.longitude = marker.getPosition().getLongitude();
            locEntity.adresse = tvAddress.getText().toString().replace("Adresse :", "").trim();
            db.locationDao().insertLocation(locEntity);
        }

        Toast.makeText(this, "Dépense enregistrée !", Toast.LENGTH_SHORT).show();
        finish();
    }

    @Override
    public void onResume() {
        super.onResume();
        map.onResume();
    }

    @Override
    public void onPause() {
        super.onPause();
        map.onPause();
    }

    private void checkCameraPermissionAndOpenCamera() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, CAMERA_REQUEST_CODE);
        } else {
            openCamera();
        }
    }

    private void openCamera() {
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        cameraLauncher.launch(intent);
    }

    private String saveImage(Bitmap bitmap) {
        try {
            File file = new File(getCacheDir(), "receipt_" + System.currentTimeMillis() + ".jpg");
            FileOutputStream fos = new FileOutputStream(file);
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos);
            fos.close();
            return file.getAbsolutePath();
        } catch (Exception e) {
            Toast.makeText(this, "Erreur sauvegarde image", Toast.LENGTH_SHORT).show();
            return "";
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openCamera();
            } else {
                Toast.makeText(this, "Permission caméra refusée", Toast.LENGTH_SHORT).show();
            }
        }
        if (requestCode == LOCATION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                requestGpsLocation();
            } else {
                Toast.makeText(this, "Permission localisation refusée", Toast.LENGTH_SHORT).show();
            }
        }
    }
}