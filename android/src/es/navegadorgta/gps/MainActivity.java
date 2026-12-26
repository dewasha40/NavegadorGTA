package es.navegadorgta.gps;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.ScrollView;
import android.app.AlertDialog;
import android.location.Address;
import android.location.Geocoder;
import java.util.List;
import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends Activity {
  private final Handler handler = new Handler(Looper.getMainLooper());
  private TextView status, details;
  private EditText destination;
  private Spinner travelMode;
  @Override public void onCreate(Bundle b) {
    super.onCreate(b);
    LinearLayout page = new LinearLayout(this);
    page.setOrientation(LinearLayout.VERTICAL);
    page.setPadding(42, 48, 42, 36);
    TextView title = new TextView(this);
    title.setText("GPS para PopkaMaps"); title.setTextSize(26); page.addView(title);
    TextView intro = new TextView(this);
    intro.setText("Descarga Asturias una vez con internet. Después el mapa y las rutas se calculan en el móvil, incluso sin cobertura. La búsqueda por nombre puede necesitar internet; sin conexión usa latitud, longitud.");
    intro.setTextSize(16); intro.setPadding(0, 20, 0, 20); page.addView(intro);
    status = new TextView(this); status.setTextSize(18); status.setText("Sin conectar"); page.addView(status);
    details = new TextView(this); details.setTextSize(16); details.setPadding(0, 18, 0, 18); page.addView(details);
    TextView offline = new TextView(this); offline.setTextSize(16); page.addView(offline);
    Button download = new Button(this); download.setText("Descargar Asturias sin conexión"); page.addView(download);
    offline.setText(OfflinePackage.ready(this) ? "Asturias descargada" : "Mapa y rutas aún no descargados (aprox. 220 MB)");
    download.setOnClickListener(v -> {
      download.setEnabled(false); offline.setText("Iniciando descarga. Mantén la aplicación abierta.");
      new Thread(() -> {
        try {
          OfflinePackage.download(getApplicationContext(), message -> runOnUiThread(() -> offline.setText(message)));
        } catch (Exception e) {
          runOnUiThread(() -> offline.setText("Descarga incompleta: " + e.getMessage() + ". Pulsa para reintentar."));
        } finally { runOnUiThread(() -> download.setEnabled(true)); }
      }, "descargar-asturias").start();
    });
    Button connect = new Button(this); connect.setText("Conectar con la pantalla"); page.addView(connect);
    Button stop = new Button(this); stop.setText("Detener GPS y desconectar"); page.addView(stop);
    destination = new EditText(this);
    destination.setSingleLine(true); destination.setHint("Destino, por ejemplo una dirección");
    page.addView(destination);
    travelMode = new Spinner(this);
    travelMode.setAdapter(new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item,
        new String[]{"Coche", "Bicicleta", "A pie"}));
    page.addView(travelMode);
    Button search = new Button(this); search.setText("Buscar destino y calcular ruta"); page.addView(search);
    Button clear = new Button(this); clear.setText("Cancelar ruta"); page.addView(clear);
    TextView note = new TextView(this);
    note.setText("Datos © colaboradores de OpenStreetMap; mapa de Geofabrik y rutas de BRouter. Comprueba las indicaciones y la señalización real.");
    note.setPadding(0, 20, 0, 0); page.addView(note);
    connect.setOnClickListener(v -> begin());
    search.setOnClickListener(v -> searchDestination(search));
    clear.setOnClickListener(v -> { GpsService s = GpsService.instance; if (s != null) s.cancelRoute(); });
    stop.setOnClickListener(v -> {
      startService(new Intent(this, GpsService.class).setAction(GpsService.STOP));
      status.setText("Desconectado");
    });
    ScrollView scroll = new ScrollView(this); scroll.addView(page); setContentView(scroll);
  }
  private void searchDestination(Button button) {
    final GpsService s = GpsService.instance;
    final String query = destination.getText().toString().trim();
    if (s == null || !s.connected || s.lastLocation == null) { destination.setError("Conecta la pantalla y espera el GPS"); return; }
    if (query.isEmpty()) { destination.setError("Escribe un destino"); return; }
    final String mode = travelMode.getSelectedItemPosition() == 1 ? "bike" :
        travelMode.getSelectedItemPosition() == 2 ? "foot" : "car";
    button.setEnabled(false); s.routeStatus = "Buscando destino…";
    new Thread(() -> {
      try {
        String[] parts = query.split(",");
        if (parts.length == 2) {
          try {
            double lat = Double.parseDouble(parts[0].trim()), lon = Double.parseDouble(parts[1].trim());
            if (lat >= -90 && lat <= 90 && lon >= -180 && lon <= 180) {
              runOnUiThread(() -> { button.setEnabled(true); s.setDestination(lat, lon, query, mode); });
              return;
            }
          } catch (NumberFormatException ignored) {}
        }
        if (!Geocoder.isPresent()) throw new java.io.IOException("No hay buscador de direcciones. Puedes introducir latitud, longitud.");
        // Ask the provider for Asturias to avoid a street with the same name in
        // another province. Coordinate input above remains entirely offline.
        List<Address> matches = new Geocoder(this, new Locale("es", "ES"))
            .getFromLocationName(query + ", Asturias, España", 5, 42.8, -7.3, 44.0, -4.3);
        ArrayList<Address> valid = new ArrayList<>();
        if (matches != null) for (Address a : matches) if (a.hasLatitude() && a.hasLongitude()) valid.add(a);
        runOnUiThread(() -> {
          button.setEnabled(true);
          if (isFinishing()) return;
          if (valid.isEmpty()) { s.routeStatus = "No se encontró el destino. Añade el municipio o introduce coordenadas."; return; }
          String[] labels = new String[valid.size()];
          for (int i=0; i<valid.size(); i++) labels[i] = valid.get(i).getAddressLine(0);
          new AlertDialog.Builder(this).setTitle("Elige el destino").setItems(labels, (dialog, index) -> {
            Address chosen = valid.get(index);
            s.setDestination(chosen.getLatitude(), chosen.getLongitude(), labels[index], mode);
          }).setNegativeButton("Cancelar", null).show();
        });
      } catch (Exception e) {
        runOnUiThread(() -> { button.setEnabled(true); s.routeStatus = "No se pudo buscar. Comprueba Internet o introduce latitud, longitud."; });
      }
    }, "buscar-destino").start();
  }
  private boolean permissions() {
    ArrayList<String> missing = new ArrayList<>();
    if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED)
      missing.add(Manifest.permission.ACCESS_COARSE_LOCATION);
    if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED)
      missing.add(Manifest.permission.ACCESS_FINE_LOCATION);
    if (Build.VERSION.SDK_INT >= 31) {
      if (checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED)
        missing.add(Manifest.permission.BLUETOOTH_SCAN);
      if (checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED)
        missing.add(Manifest.permission.BLUETOOTH_CONNECT);
    }
    if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
      missing.add(Manifest.permission.POST_NOTIFICATIONS);
    if (!missing.isEmpty()) { requestPermissions(missing.toArray(new String[0]), 100); return false; }
    return true;
  }
  @Override public void onRequestPermissionsResult(int code, String[] p, int[] r) {
    super.onRequestPermissionsResult(code, p, r);
    if (code != 100) return;
    boolean essential = checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    if (Build.VERSION.SDK_INT >= 31)
      essential &= checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
                && checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;
    if (essential) startGps(); else status.setText("Concede ubicación precisa y Bluetooth para conectar.");
  }
  private void begin() { if (permissions()) startGps(); }
  private void startGps() {
    Intent i = new Intent(this, GpsService.class);
    if (Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
  }
  private final Runnable refresh = new Runnable() {
    @Override public void run() {
      GpsService service = GpsService.instance;
      if (service != null) {
        status.setText(service.status);
        String signal = service.rssi == Integer.MIN_VALUE ? "Sin datos" :
          (service.rssi >= -60 ? "Buena" : service.rssi >= -80 ? "Media" : "Débil") + " (" + service.rssi + " dBm)";
        String battery = service.battery < 0 ? "No disponible" : service.battery + "%" +
          ((service.batteryFlags & 2) != 0 ? " · cargando" : (service.batteryFlags & 1) != 0 ? " · USB" : "");
        android.location.Location location = service.lastLocation;
        boolean fresh = location != null && SystemClock.elapsedRealtimeNanos() - location.getElapsedRealtimeNanos() < 15000000000L;
        String gps = location == null ? "Esperando ubicación" : !fresh ? "Sin ubicación reciente" :
          String.format(Locale.getDefault(), "Precisión %.0f m · %s", location.getAccuracy(),
              location.hasSpeed() ? String.format(Locale.getDefault(), "%.1f km/h", location.getSpeed() * 3.6) : "velocidad sin datos");
        boolean recent = service.lastConfirmed > 0 && SystemClock.elapsedRealtime() - service.lastConfirmed < 10000;
        details.setText("Placa: " + (service.connected ? "Conectada" : "Desconectada")
            + "\nSeñal Bluetooth: " + signal + "\nBatería de la placa: " + battery
            + "\nGPS: " + gps + "\nEnvío confirmado: " + (recent ? "Sí" : "Esperando")
            + "\nMapa: " + service.mapStatus + "\nRuta: " + service.routeStatus);
      } else {
        status.setText("Desconectado");
        details.setText("Placa: Desconectada\nSeñal Bluetooth: Sin datos\nBatería de la placa: No disponible");
      }
      handler.postDelayed(this, 1000);
    }
  };
  @Override protected void onResume() { super.onResume(); handler.post(refresh); }
  @Override protected void onPause() { handler.removeCallbacks(refresh); super.onPause(); }
}
