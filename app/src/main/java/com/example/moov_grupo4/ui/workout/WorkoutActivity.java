package com.example.moov_grupo4.ui.workout;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;

import com.example.moov_grupo4.R;
import com.example.moov_grupo4.database.DatabaseHelper;
import com.example.moov_grupo4.database.FirebaseHelper;
import com.example.moov_grupo4.databinding.ActivityWorkoutContentBinding;
import com.example.moov_grupo4.ui.core.BaseBottomNavActivity;
import com.example.moov_grupo4.utils.SessionManager;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.firebase.auth.FirebaseAuth;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class WorkoutActivity extends BaseBottomNavActivity implements SensorEventListener {

    private ActivityWorkoutContentBinding b;
    private DatabaseHelper db;
    private SessionManager session;
    private FirebaseHelper fb;

    // Estado do treino
    private boolean running = false;
    private boolean paused = false;
    private long baseMs = 0L;
    private long pauseOffset = 0L;

    // Modo
    private enum Modo { CORRIDA, CAMINHADA, BICICLETA }
    private Modo modoAtual = Modo.CORRIDA;

    // Métricas
    private double totalMeters = 0.0;
    private Location lastLoc = null;

    // Passos
    private SensorManager sensorManager;
    private Sensor stepCounter;
    private Sensor stepDetector; // Detector de passos individual
    private float stepBase = -1f;
    private float stepsSession = 0f;

    // UI Elements
    private TextView txtPassos;
    private CardView cardPassos;

    private static final double PESO_PADRAO_KG = 70.0;

    private final android.os.Handler handler = new android.os.Handler();

    // Update timer mais rápido para respostas mais imediatas
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (running && !paused) {
                long elapsed = SystemClock.elapsedRealtime() - baseMs;
                updateTimeAndDerivedUI((int) (elapsed / 1000));
                pushPointToChart();
                handler.postDelayed(this, 500); // Atualiza a cada 500ms em vez de 1000ms
            }
        }
    };

    // GPS
    private FusedLocationProviderClient locClient;
    private LocationCallback callback;

    // Chart
    private LineChart chart;
    private LineDataSet dsDist;
    private LineDataSet dsVel;
    private int xIndex = 0;
    private static final int MAX_POINTS = 120; // Aumentado para mostrar mais dados

    private final ActivityResultLauncher<String[]> askPerms =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), res -> {
                boolean locOk = Boolean.TRUE.equals(res.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false))
                        || Boolean.TRUE.equals(res.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false));
                boolean actOk = true;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    actOk = Boolean.TRUE.equals(res.getOrDefault(Manifest.permission.ACTIVITY_RECOGNITION, false));
                }
                if (!locOk && modoAtual == Modo.BICICLETA) {
                    Toast.makeText(this, "Permissão de localização necessária para Bicicleta.", Toast.LENGTH_SHORT).show();
                }
                if (!actOk && (modoAtual == Modo.CORRIDA || modoAtual == Modo.CAMINHADA)) {
                    Toast.makeText(this, "Permissão de atividade física é necessária para contar passos.", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected int getContentLayoutRes() {
        return R.layout.activity_workout_content;
    }

    @Override
    protected int getSelectedItemId() {
        return 2;
    }

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);

        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        );

        b = ActivityWorkoutContentBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        db = new DatabaseHelper(this);
        session = new SessionManager(this);
        fb = new FirebaseHelper();

        // Initialize UI elements
        txtPassos = findViewById(R.id.txtPassos);
        chart = findViewById(R.id.chartMetrics);

        // Find the CardView that contains txtPassos
        cardPassos = (CardView) findViewById(R.id.txtPassos).getParent().getParent();

        // Initialize Spinner with workout modes
        setupSpinner();

        // Sensores - usa os dois tipos para maior precisão
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        if (sensorManager != null) {
            stepCounter = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
            stepDetector = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR);
        }

        // GPS
        locClient = LocationServices.getFusedLocationProviderClient(this);
        callback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult r) {
                if (!running || paused || modoAtual != Modo.BICICLETA) return;
                for (Location loc : r.getLocations()) {
                    if (lastLoc != null) {
                        float d = lastLoc.distanceTo(loc);
                        if (d > 0.5f) totalMeters += d;
                    }
                    lastLoc = loc;
                }
                updateTimeAndDerivedUI((int) ((SystemClock.elapsedRealtime() - baseMs) / 1000));
            }
        };

        pedirPermissoes();
        setupChart();

        // Show step counter by default (for Corrida mode)
        updateUIForMode(Modo.CORRIDA);

        // Buttons
        b.btnStart.setOnClickListener(v -> startWorkout());
        b.btnPause.setOnClickListener(v -> togglePause());
        b.btnStop.setOnClickListener(v -> stopWorkout());
    }

    private void setupSpinner() {
        String[] modos = {"Corrida", "Caminhada", "Bicicleta"};

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                modos
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);

        b.spinnerTipo.setAdapter(adapter);
        b.spinnerTipo.setSelection(0);

        b.spinnerTipo.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String selected = parent.getItemAtPosition(position).toString();
                Modo novoModo = getModoFromString(selected);

                if (!running) {
                    modoAtual = novoModo;
                    updateUIForMode(novoModo);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private Modo getModoFromString(String modo) {
        modo = modo.trim().toLowerCase(Locale.getDefault());
        if (modo.contains("bici") || modo.contains("bike") || modo.contains("cicl")) {
            return Modo.BICICLETA;
        } else if (modo.contains("caminh")) {
            return Modo.CAMINHADA;
        }
        return Modo.CORRIDA;
    }

    private void updateUIForMode(Modo modo) {
        if (cardPassos != null) {
            if (modo == Modo.BICICLETA) {
                cardPassos.setVisibility(View.GONE);
            } else {
                cardPassos.setVisibility(View.VISIBLE);
            }
        }
    }

    private void pedirPermissoes() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED) {
                askPerms.launch(new String[]{
                        Manifest.permission.ACTIVITY_RECOGNITION,
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                });
                return;
            }
        }
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                && checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            askPerms.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    private void setupChart() {
        chart.setTouchEnabled(false);
        chart.getDescription().setEnabled(false);
        chart.setNoDataText("Sem dados ainda");
        chart.setExtraOffsets(10, 10, 10, 10);
        chart.setBackgroundColor(Color.WHITE);

        Legend legend = chart.getLegend();
        legend.setEnabled(true);
        legend.setTextColor(Color.BLACK);

        XAxis x = chart.getXAxis();
        x.setPosition(XAxis.XAxisPosition.BOTTOM);
        x.setDrawGridLines(false);
        x.setTextColor(Color.BLACK);

        YAxis left = chart.getAxisLeft();
        left.setDrawGridLines(true);
        left.setGridColor(Color.parseColor("#E0E0E0"));
        left.setTextColor(Color.BLACK);

        chart.getAxisRight().setEnabled(false);

        dsDist = new LineDataSet(new ArrayList<>(), "Distância (km)");
        dsVel = new LineDataSet(new ArrayList<>(), "Velocidade (km/h)");

        dsDist.setColor(Color.parseColor("#FFB300"));
        dsDist.setLineWidth(3f);
        dsDist.setDrawCircles(false);
        dsDist.setMode(LineDataSet.Mode.CUBIC_BEZIER);
        dsDist.setDrawFilled(true);
        dsDist.setFillColor(Color.parseColor("#FFB300"));
        dsDist.setFillAlpha(50);

        dsVel.setColor(Color.parseColor("#1976D2"));
        dsVel.setLineWidth(3f);
        dsVel.setDrawCircles(false);
        dsVel.setMode(LineDataSet.Mode.CUBIC_BEZIER);
        dsVel.setDrawFilled(true);
        dsVel.setFillColor(Color.parseColor("#1976D2"));
        dsVel.setFillAlpha(50);

        LineData data = new LineData(dsDist, dsVel);
        chart.setData(data);
    }

    private void pushPointToChart() {
        if (chart.getData() == null) return;

        int seg = (int) ((SystemClock.elapsedRealtime() - baseMs) / 1000);
        double km = (modoAtual == Modo.BICICLETA)
                ? (totalMeters / 1000.0)
                : stepsToKm(stepsSession, modoAtual);
        double vel = seg > 0 ? (km / (seg / 3600.0)) : 0.0;

        dsDist.addEntry(new Entry(xIndex, (float) km));
        dsVel.addEntry(new Entry(xIndex, (float) vel));
        xIndex++;

        trimData(dsDist);
        trimData(dsVel);

        chart.getData().notifyDataChanged();
        chart.notifyDataSetChanged();
        chart.setVisibleXRangeMaximum(MAX_POINTS);
        chart.moveViewToX(xIndex);
    }

    private void trimData(LineDataSet ds) {
        List<Entry> values = ds.getValues();
        if (values.size() > MAX_POINTS) {
            int toRemove = values.size() - MAX_POINTS;
            for (int i = 0; i < toRemove; i++) values.remove(0);
            for (int i = 0; i < values.size(); i++) values.get(i).setX(i);
            xIndex = values.size();
        }
    }

    private void startWorkout() {
        if (running) return;

        modoAtual = getModoSelecionado();
        running = true;
        paused = false;

        totalMeters = 0;
        stepsSession = 0;
        stepBase = -1f;
        lastLoc = null;
        pauseOffset = 0;
        baseMs = SystemClock.elapsedRealtime();
        xIndex = 0;
        dsDist.clear();
        dsVel.clear();
        chart.invalidate();

        if (modoAtual == Modo.BICICLETA) {
            if (cardPassos != null) cardPassos.setVisibility(View.GONE);
            startLocationUpdates();
        } else {
            if (cardPassos != null) cardPassos.setVisibility(View.VISIBLE);
            registerStepSensor();
        }

        handler.post(tick);
        updateStateText();
    }

    private void togglePause() {
        if (!running) return;

        if (!paused) {
            paused = true;
            pauseOffset = SystemClock.elapsedRealtime() - baseMs;
            stopLocationUpdates();
            unregisterStepSensor();
        } else {
            paused = false;
            baseMs = SystemClock.elapsedRealtime() - pauseOffset;
            if (modoAtual == Modo.BICICLETA) startLocationUpdates();
            else registerStepSensor();
            handler.post(tick);
        }
        updateStateText();
    }

    private void stopWorkout() {
        if (!running) return;

        running = false;
        stopLocationUpdates();
        unregisterStepSensor();
        handler.removeCallbacks(tick);

        long elapsed = paused ? pauseOffset : (SystemClock.elapsedRealtime() - baseMs);
        int durSeg = (int) (elapsed / 1000);

        double km, velKmH, calorias;
        if (modoAtual == Modo.BICICLETA) {
            km = totalMeters / 1000.0;
            velKmH = durSeg > 0 ? (km / (durSeg / 3600.0)) : 0.0;
            calorias = PESO_PADRAO_KG * km;
        } else {
            km = stepsToKm(stepsSession, modoAtual);
            velKmH = durSeg > 0 ? (km / (durSeg / 3600.0)) : 0.0;
            double kcalPorPasso = (modoAtual == Modo.CORRIDA) ? 0.063 : 0.040;
            calorias = stepsSession * kcalPorPasso;
        }

        String tipo = "Corrida";
        if (b.spinnerTipo.getSelectedItem() != null) {
            tipo = b.spinnerTipo.getSelectedItem().toString();
        }

        int uidLocal = session.getUserLocalId();

        db.inserirTreino(uidLocal, tipo, km, durSeg, velKmH, calorias);

        String uidFb = FirebaseAuth.getInstance().getCurrentUser() != null
                ? FirebaseAuth.getInstance().getCurrentUser().getUid()
                : null;
        if (uidFb != null) {
            fb.guardarTreino(uidFb, tipo, km, durSeg, velKmH, calorias, System.currentTimeMillis());

            android.content.Intent intent = new android.content.Intent("UPDATE_DASHBOARD");
            intent.putExtra("lastWorkoutTipo", tipo);
            intent.putExtra("lastWorkoutKm", km);
            intent.putExtra("lastWorkoutCalorias", calorias);
            sendBroadcast(intent);
        }

        totalMeters = 0;
        stepsSession = 0;
        stepBase = -1f;
        lastLoc = null;
        pauseOffset = 0;
        updateTimeAndDerivedUI(0);
        updateStateText();

        Toast.makeText(this, "Treino guardado!", Toast.LENGTH_SHORT).show();
    }

    private void updateTimeAndDerivedUI(int seg) {
        b.txtTempo.setText(String.format(Locale.getDefault(), "%02d:%02d:%02d",
                seg / 3600, (seg % 3600) / 60, seg % 60));

        double km = (modoAtual == Modo.BICICLETA)
                ? (totalMeters / 1000.0)
                : stepsToKm(stepsSession, modoAtual);

        double velKmH = seg > 0 ? (km / (seg / 3600.0)) : 0.0;

        b.txtDistancia.setText(String.format(Locale.getDefault(), "%.2f km", km));
        b.txtVelocidade.setText(String.format(Locale.getDefault(), "%.1f km/h", velKmH));

        if (modoAtual != Modo.BICICLETA && txtPassos != null) {
            txtPassos.setText(String.format(Locale.getDefault(), "%.0f passos", stepsSession));
        }
    }

    private void updateStateText() {
        String estado = !running ? "● Parado" : (paused ? "● Pausado" : "● A gravar");
        b.state.setText(estado);
    }

    private double stepsToKm(float steps, Modo modo) {
        double passoMedioM = (modo == Modo.CORRIDA) ? 0.85 : 0.78;
        return (steps * passoMedioM) / 1000.0;
    }

    private Modo getModoSelecionado() {
        if (b.spinnerTipo.getSelectedItem() == null) {
            return Modo.CORRIDA;
        }

        String sel = b.spinnerTipo.getSelectedItem().toString();
        return getModoFromString(sel);
    }

    private void startLocationUpdates() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                && checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED)
            return;

        LocationRequest req = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000) // 1 segundo
                .setMinUpdateDistanceMeters(0.5f) // Atualiza a cada meio metro
                .build();
        locClient.requestLocationUpdates(req, callback, getMainLooper());
    }

    private void stopLocationUpdates() {
        if (locClient != null && callback != null) {
            locClient.removeLocationUpdates(callback);
        }
    }

    private void registerStepSensor() {
        if (sensorManager != null) {
            // Registra ambos os sensores para maior precisão
            if (stepCounter != null) {
                sensorManager.registerListener(this, stepCounter, SensorManager.SENSOR_DELAY_FASTEST);
            }
            if (stepDetector != null) {
                sensorManager.registerListener(this, stepDetector, SensorManager.SENSOR_DELAY_FASTEST);
            }

            if (stepCounter == null && stepDetector == null) {
                Toast.makeText(this, "Sensor de passos não disponível neste dispositivo", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void unregisterStepSensor() {
        if (sensorManager != null) sensorManager.unregisterListener(this);
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (!running || paused) return;

        // TYPE_STEP_COUNTER: Total acumulado de passos
        if (event.sensor.getType() == Sensor.TYPE_STEP_COUNTER) {
            float totalDeviceSteps = event.values[0];
            if (stepBase < 0) {
                stepBase = totalDeviceSteps;
            }
            stepsSession = totalDeviceSteps - stepBase;

            // Atualiza UI imediatamente
            updateStepUI();
        }

        // TYPE_STEP_DETECTOR: Cada passo individual
        if (event.sensor.getType() == Sensor.TYPE_STEP_DETECTOR) {
            // Se não temos STEP_COUNTER, incrementa manualmente
            if (stepCounter == null) {
                stepsSession++;
                updateStepUI();
            }
        }
    }

    private void updateStepUI() {
        runOnUiThread(() -> {
            if (txtPassos != null && modoAtual != Modo.BICICLETA) {
                txtPassos.setText(String.format(Locale.getDefault(), "%.0f passos", stepsSession));

                // Atualiza também distância e velocidade em tempo real
                int seg = (int) ((SystemClock.elapsedRealtime() - baseMs) / 1000);
                double km = stepsToKm(stepsSession, modoAtual);
                double velKmH = seg > 0 ? (km / (seg / 3600.0)) : 0.0;

                b.txtDistancia.setText(String.format(Locale.getDefault(), "%.2f km", km));
                b.txtVelocidade.setText(String.format(Locale.getDefault(), "%.1f km/h", velKmH));
            }
        });
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (running && !paused) togglePause();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopLocationUpdates();
        unregisterStepSensor();
        handler.removeCallbacks(tick);
    }
}