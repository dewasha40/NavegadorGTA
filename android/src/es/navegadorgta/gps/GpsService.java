package es.navegadorgta.gps;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanFilter;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.ParcelUuid;
import android.os.SystemClock;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Collections;
import java.util.UUID;

public class GpsService extends Service implements LocationListener {
  static final UUID SERVICE = UUID.fromString("65aa0011-6f5f-4a1f-8ae4-f9cc981b33d1");
  static final UUID POSITION = UUID.fromString("65aa0002-6f5f-4a1f-8ae4-f9cc981b33d1");
  static final UUID BATTERY = UUID.fromString("65aa0003-6f5f-4a1f-8ae4-f9cc981b33d1");
  static final UUID MAP = UUID.fromString("65aa0004-6f5f-4a1f-8ae4-f9cc981b33d1");
  static final UUID ROUTE = UUID.fromString("65aa0005-6f5f-4a1f-8ae4-f9cc981b33d1");
  static final String STOP = "es.navegadorgta.gps.STOP";
  static volatile GpsService instance;
  volatile String status = "Preparando conexión…";
  volatile int battery = -1, batteryFlags = 0, rssi = Integer.MIN_VALUE;
  volatile Location lastLocation;
  volatile long lastConfirmed;
  volatile boolean connected;
  volatile String mapStatus = "Esperando ubicación";
  volatile String routeStatus = "Sin destino";
  private final Handler main = new Handler(Looper.getMainLooper());
  private BluetoothAdapter adapter;
  private LocationManager locationManager;
  private BluetoothGatt gatt;
  private BluetoothGattCharacteristic position, batteryChar, mapChar, routeChar;
  private boolean active, scanning, pending;
  private long scanGeneration;
  private String pendingKind = "";
  private long operationId, nextRssi, nextBattery, positionVersion, sentVersion;
  private Location latest;
  private boolean mapFetching;
  private long nextMapAttempt;
  private StreetTiles.Result transfer;
  private Location mapCenter;
  private int mapSequence, mapStage, mapOffset;
  private volatile RoutePlanner.Route route;
  private double targetLat, targetLon;
  private String targetName, travelMode = "car";
  private boolean routeFetching;
  private int routeGeneration, mapRevision, transferRevision, offRouteCount;
  private long nextRouteAttempt, nextGuidance;
  private long lastRouteRequest;
  private int guidanceCode, guidanceMetres;
  private long guidanceVersion, sentGuidanceVersion;

  @Override public IBinder onBind(Intent intent) { return null; }
  @Override public void onCreate() {
    super.onCreate();
    instance = this;
    BluetoothManager bm = (BluetoothManager)getSystemService(BLUETOOTH_SERVICE);
    adapter = bm == null ? null : bm.getAdapter();
    locationManager = (LocationManager)getSystemService(LOCATION_SERVICE);
    if (Build.VERSION.SDK_INT >= 26) {
      NotificationChannel c = new NotificationChannel("gps_servicio", "Navegación GPS", NotificationManager.IMPORTANCE_LOW);
      c.setDescription("Mantiene la posición activa mientras utilizas la pantalla.");
      getSystemService(NotificationManager.class).createNotificationChannel(c);
    }
  }
  private Notification notification(String text) {
    Intent open = new Intent(this, MainActivity.class);
    PendingIntent content = PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    Intent stop = new Intent(this, GpsService.class).setAction(STOP);
    PendingIntent stopIntent = PendingIntent.getService(this, 1, stop, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    return new Notification.Builder(this, "gps_servicio")
        .setContentTitle("GPS para PopkaMaps").setContentText(text)
        .setSmallIcon(android.R.drawable.ic_menu_mylocation).setContentIntent(content)
        .setOngoing(true).setOnlyAlertOnce(true)
        .addAction(new Notification.Action.Builder(null, "Desconectar", stopIntent).build()).build();
  }
  private void setStatus(String message) {
    status = message;
    getSystemService(NotificationManager.class).notify(1, notification(message));
  }
  @Override public int onStartCommand(Intent intent, int flags, int startId) {
    if (intent != null && STOP.equals(intent.getAction())) { stopSelf(); return START_NOT_STICKY; }
    if (active) {
      if (!connected && gatt != null && position != null) ready();
      else if (!connected && gatt == null) scan();
      return START_NOT_STICKY;
    }
    try {
      Notification n = notification(status);
      if (Build.VERSION.SDK_INT >= 29) startForeground(1, n,
          ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION | ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE);
      else startForeground(1, n);
      active = true;
      scan();
      main.post(pulse);
    } catch (RuntimeException e) {
      status = "No se pudo iniciar: revisa los permisos de ubicación y Bluetooth.";
      stopSelf();
    }
    return START_NOT_STICKY;
  }
  private final Runnable pulse = new Runnable() {
    @Override public void run() {
      if (!active) return;
      if (latest != null && SystemClock.elapsedRealtimeNanos() - latest.getElapsedRealtimeNanos() < 30000000000L)
        maybeFetchMap(latest);
      pump();
      main.postDelayed(this, 1000);
    }
  };
  private void scan() {
    if (!active || scanning || adapter == null) return;
    try {
      if (!adapter.isEnabled() || adapter.getBluetoothLeScanner() == null) {
        setStatus("Activa el Bluetooth del móvil."); retryLater(); return;
      }
      scanning = true; setStatus("Buscando la placa…");
      final long generation = ++scanGeneration;
      ScanFilter filter = new ScanFilter.Builder().setServiceUuid(new ParcelUuid(SERVICE)).build();
      adapter.getBluetoothLeScanner().startScan(Collections.singletonList(filter),
          new ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(), scanner);
      main.postDelayed(() -> {
        if (active && scanning && generation == scanGeneration) {
          stopScan(); setStatus("Placa no encontrada. Buscando de nuevo…"); retryLater();
        }
      }, 20000);
    } catch (SecurityException | IllegalStateException e) {
      scanning = false; setStatus("No se pudo buscar: revisa Bluetooth y sus permisos."); retryLater();
    }
  }
  private void retryLater() {
    main.postDelayed(() -> { if (active && !connected && !scanning && gatt == null) scan(); }, 10000);
  }
  private final ScanCallback scanner = new ScanCallback() {
    @Override public void onScanResult(int type, ScanResult result) {
      main.post(() -> {
        if (!active || !scanning || gatt != null) return;
        stopScan(); setStatus("Conectando…"); rssi = result.getRssi();
        try { gatt = result.getDevice().connectGatt(GpsService.this, false, callbacks, BluetoothDevice.TRANSPORT_LE); }
        catch (SecurityException e) { setStatus("Falta permiso Bluetooth."); }
      });
    }
    @Override public void onScanFailed(int code) {
      main.post(() -> { scanning = false; setStatus("Falló la búsqueda Bluetooth (" + code + ")."); retryLater(); });
    }
  };
  private void stopScan() {
    if (!scanning) return;
    scanning = false;
    scanGeneration++;
    try { if (adapter != null && adapter.getBluetoothLeScanner() != null) adapter.getBluetoothLeScanner().stopScan(scanner); }
    catch (SecurityException ignored) {}
  }
  private final BluetoothGattCallback callbacks = new BluetoothGattCallback() {
    @Override public void onConnectionStateChange(BluetoothGatt g, int code, int state) {
      main.post(() -> {
        if (g != gatt) { try { g.close(); } catch (SecurityException ignored) {} return; }
        if (code == BluetoothGatt.GATT_SUCCESS && state == BluetoothProfile.STATE_CONNECTED) {
          setStatus("Comprobando la placa…");
          try { if (!g.discoverServices()) failConnection("No se pudieron consultar los servicios."); }
          catch (SecurityException e) { failConnection("Falta permiso Bluetooth."); }
        } else {
          closeGatt();
          stopLocation();
          if (active) {
            setStatus("Desconectado. Buscando de nuevo…");
            main.postDelayed(() -> { if (active && gatt == null) scan(); }, 3000);
          }
        }
      });
    }
    @Override public void onServicesDiscovered(BluetoothGatt g, int code) {
      main.post(() -> {
        if (g != gatt) return;
        BluetoothGattService svc = code == BluetoothGatt.GATT_SUCCESS ? g.getService(SERVICE) : null;
        position = svc == null ? null : svc.getCharacteristic(POSITION);
        batteryChar = svc == null ? null : svc.getCharacteristic(BATTERY);
        mapChar = svc == null ? null : svc.getCharacteristic(MAP);
        routeChar = svc == null ? null : svc.getCharacteristic(ROUTE);
        if (mapChar == null) {
          StringBuilder found = new StringBuilder();
          if (svc != null) for (BluetoothGattCharacteristic item : svc.getCharacteristics()) {
            if (found.length() > 0) found.append(", ");
            found.append(item.getUuid().toString().substring(0, 8));
          }
          mapStatus = "Canal de mapa ausente. Canales encontrados: " + (found.length() == 0 ? "ninguno" : found.toString());
        } else mapStatus = "Canal de mapa detectado; esperando GPS";
        if (routeChar == null) routeStatus = "Actualiza el firmware para recibir indicaciones";
        if (position == null) { failConnection("La placa no ofrece el servicio GPS."); return; }
        ensureBond(g);
      });
    }
    @Override public void onCharacteristicWrite(BluetoothGatt g, BluetoothGattCharacteristic c, int code) {
      main.post(() -> {
        if (g != gatt) return;
        pending = false;
        if (code == BluetoothGatt.GATT_SUCCESS) {
          if (POSITION.equals(c.getUuid())) { lastConfirmed = SystemClock.elapsedRealtime(); setStatus("Conectado · enviando posición"); }
          else if (MAP.equals(c.getUuid()) && transfer != null) {
            if (mapStage == 0) mapStage = 1;
            else if (mapStage == 1) { mapOffset += 16; if (mapOffset >= StreetTiles.BYTES) mapStage = 2; }
            else if (mapStage == 2) mapStage = 3;
            if (transfer != null) mapStatus = "Enviando mapa: " + (mapOffset * 100 / StreetTiles.BYTES) + "%";
          }
        } else {
          if (MAP.equals(c.getUuid())) { transfer = null; mapStatus = "Error al enviar el mapa"; nextMapAttempt = SystemClock.elapsedRealtime() + 15000; }
          else setStatus("No se pudo enviar la posición (" + code + ").");
        }
        pump();
      });
    }
    @Override public void onReadRemoteRssi(BluetoothGatt g, int value, int code) {
      main.post(() -> { if (g == gatt) { if (code == BluetoothGatt.GATT_SUCCESS) rssi = value; pending = false; pump(); } });
    }
    @Override public void onCharacteristicRead(BluetoothGatt g, BluetoothGattCharacteristic c, int code) {
      if (Build.VERSION.SDK_INT >= 33) return;
      byte[] data = c.getValue();
      handleRead(g, c, data, code);
    }
    @Override public void onCharacteristicRead(BluetoothGatt g, BluetoothGattCharacteristic c, byte[] value, int code) {
      handleRead(g, c, value, code);
    }
  };
  private void handleRead(BluetoothGatt g, BluetoothGattCharacteristic c, byte[] value, int code) {
    main.post(() -> {
      if (g != gatt) return;
      if (BATTERY.equals(c.getUuid()) && code == BluetoothGatt.GATT_SUCCESS && value != null && value.length >= 2) {
        int pct = value[0] & 255; battery = pct <= 100 ? pct : -1; batteryFlags = value[1] & 255;
      } else if (MAP.equals(c.getUuid()) && transfer != null) {
        boolean accepted = false;
        if (code == BluetoothGatt.GATT_SUCCESS && value != null && value.length >= 10) {
          ByteBuffer b = ByteBuffer.wrap(value).order(ByteOrder.LITTLE_ENDIAN);
          accepted = value[0] == 1 && (value[1] & 255) == mapSequence
              && b.getInt(2) == transfer.lat && b.getInt(6) == transfer.lon;
        }
        if (accepted) {
          mapCenter = new Location("map"); mapCenter.setLatitude(transfer.lat * 1e-7); mapCenter.setLongitude(transfer.lon * 1e-7);
          if (transferRevision != mapRevision) mapCenter = null;
          mapStatus = "Mapa recibido por la pantalla";
        } else { mapStatus = "La pantalla no confirmó el mapa. Reintentando…"; nextMapAttempt = SystemClock.elapsedRealtime() + 15000; }
        transfer = null;
      }
      pending = false; pump();
    });
  }
  private void ensureBond(BluetoothGatt g) {
    try {
      BluetoothDevice device = g.getDevice();
      if (device.getBondState() == BluetoothDevice.BOND_BONDED) { ready(); return; }
      setStatus("Acepta la vinculación Bluetooth en el móvil.");
      if (device.getBondState() == BluetoothDevice.BOND_NONE && !device.createBond()) {
        failConnection("No se pudo iniciar la vinculación."); return;
      }
      waitBond(g, 45);
    } catch (SecurityException e) { failConnection("Falta permiso Bluetooth."); }
  }
  private void waitBond(BluetoothGatt g, int remaining) {
    main.postDelayed(() -> {
      if (!active || gatt != g) return;
      try {
        int state = g.getDevice().getBondState();
        if (state == BluetoothDevice.BOND_BONDED) { ready(); return; }
        if (remaining <= 1 || state == BluetoothDevice.BOND_NONE) { failConnection("No se completó la vinculación."); return; }
        waitBond(g, remaining - 1);
      } catch (SecurityException e) { failConnection("Falta permiso Bluetooth."); }
    }, 1000);
  }
  private void ready() {
    try {
      if (!locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
        setStatus("Activa la ubicación del móvil."); return;
      }
      connected = true; nextRssi = nextBattery = 0; sentVersion = positionVersion;
      locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 0, this, Looper.getMainLooper());
      setStatus("Conectado · esperando señal GPS");
      pump();
    } catch (SecurityException | IllegalArgumentException e) { failConnection("No se pudo iniciar la ubicación."); }
  }
  @Override public void onLocationChanged(Location location) {
    if (!active || !connected) return;
    latest = new Location(location); lastLocation = latest; positionVersion++;
    updateGuidance(latest);
    maybeFetchMap(latest);
    pump();
  }
  private void maybeFetchMap(Location location) {
    if (!active || !connected || mapChar == null || mapFetching || transfer != null) return;
    if (SystemClock.elapsedRealtime() < nextMapAttempt) return;
    if (mapCenter != null && mapCenter.distanceTo(location) < 100) return;
    final Location requested = new Location(location);
    final RoutePlanner.Route requestedRoute = route;
    final int requestedRevision = mapRevision;
    mapFetching = true; mapStatus = "Descargando mapa de la zona…";
    new Thread(() -> {
      try {
        StreetTiles.Result result = StreetTiles.fetch(getApplicationContext(), requested, requestedRoute);
        main.post(() -> {
          mapFetching = false;
          if (!active || !connected || latest == null) return;
          if (requested.distanceTo(latest) > 200 || requestedRevision != mapRevision) { nextMapAttempt = 0; maybeFetchMap(latest); return; }
          transfer = result; mapSequence = (mapSequence + 1) & 255; mapStage = 0; mapOffset = 0;
          transferRevision = requestedRevision;
          mapStatus = "Enviando mapa a la pantalla…"; pump();
        });
      } catch (Exception e) {
        final String detail = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
        main.post(() -> { mapFetching = false; mapStatus = "Error al preparar mapa: " + detail; nextMapAttempt = SystemClock.elapsedRealtime() + 30000; });
      }
    }, "descargar-mapa").start();
  }
  void setDestination(double lat, double lon, String name, String mode) {
    if (!active || latest == null) { routeStatus = "Espera a recibir ubicación GPS"; return; }
    if (lat < -90 || lat > 90 || lon < -180 || lon > 180) { routeStatus = "Destino inválido"; return; }
    targetLat = lat; targetLon = lon; targetName = name; travelMode = mode;
    route = null; routeGeneration++; routeFetching = false; nextRouteAttempt = 0;
    guidanceCode = 0; guidanceMetres = 0; guidanceVersion++;
    mapRevision++; mapCenter = null;
    requestRoute();
  }
  void cancelRoute() {
    routeGeneration++; route = null; routeFetching = false; targetName = null;
    routeStatus = "Sin destino"; guidanceCode = 0; guidanceMetres = 0; guidanceVersion++;
    mapRevision++; mapCenter = null;
    if (latest != null) maybeFetchMap(latest);
    pump();
  }
  private void requestRoute() {
    if (!active || !connected || latest == null || targetName == null || routeFetching ||
        SystemClock.elapsedRealtime() < nextRouteAttempt) return;
    long since = SystemClock.elapsedRealtime() - lastRouteRequest;
    if (lastRouteRequest != 0 && since < 1100) {
      main.postDelayed(this::requestRoute, 1100 - since);
      return;
    }
    final Location from = new Location(latest);
    final double lat = targetLat, lon = targetLon;
    final String mode = travelMode, name = targetName;
    final int generation = routeGeneration;
    routeFetching = true; routeStatus = "Calculando ruta…"; lastRouteRequest = SystemClock.elapsedRealtime();
    nextRouteAttempt = lastRouteRequest + 30000;
    new Thread(() -> {
      try {
        RoutePlanner.Route planned = OfflineRouter.calculate(getApplicationContext(), from, lat, lon, mode);
        main.post(() -> {
          if (!active || generation != routeGeneration) return;
          routeFetching = false; route = planned; offRouteCount = 0; routeStatus = "Ruta hacia " + name;
          mapRevision++; mapCenter = null;
          if (latest != null) { updateGuidance(latest); maybeFetchMap(latest); }
          pump();
        });
      } catch (Exception e) {
        final String detail = e.getMessage() == null || e.getMessage().trim().isEmpty()
            ? e.getClass().getSimpleName() : e.getMessage();
        main.post(() -> {
          if (generation == routeGeneration) { routeFetching = false; routeStatus = "No se pudo calcular la ruta: " + detail; }
        });
      }
    }, "calcular-ruta").start();
  }
  private void updateGuidance(Location location) {
    RoutePlanner.Route current = route;
    if (current == null || SystemClock.elapsedRealtime() < nextGuidance) return;
    nextGuidance = SystemClock.elapsedRealtime() + 2000;
    RoutePlanner.Guidance g = current.guidance(location);
    guidanceCode = g.code; guidanceMetres = Math.max(0, g.metres); guidanceVersion++;
    if (g.offRoute > 100 && location.hasAccuracy() && location.getAccuracy() < 30) offRouteCount++;
    else offRouteCount = 0;
    if (offRouteCount >= 3 && !routeFetching && SystemClock.elapsedRealtime() >= nextRouteAttempt) {
      offRouteCount = 0; route = null; guidanceCode = 0; guidanceVersion++;
      mapRevision++; mapCenter = null; requestRoute();
    }
  }
  private void pump() {
    if (!active || !connected || pending || gatt == null) return;
    long now = SystemClock.elapsedRealtime();
    try {
      boolean started = false;
      if (now >= nextRssi) {
        nextRssi = now + 8000; pendingKind = "señal"; started = gatt.readRemoteRssi();
      } else if (batteryChar != null && now >= nextBattery) {
        nextBattery = now + 15000; pendingKind = "batería"; started = gatt.readCharacteristic(batteryChar);
      } else if (latest != null && sentVersion != positionVersion) {
        Location l = latest;
        byte[] data = ByteBuffer.allocate(20).order(ByteOrder.LITTLE_ENDIAN)
            .putInt((int)Math.round(l.getLatitude()*1e7)).putInt((int)Math.round(l.getLongitude()*1e7))
            .putInt(l.hasAccuracy()? Math.round(l.getAccuracy()*100): -1)
            .putInt(l.hasSpeed()? Math.round(l.getSpeed()*100): -1)
            .putInt(l.hasBearing()? Math.round(l.getBearing()*100): -1).array();
        position.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
        position.setValue(data); pendingKind = "posición";
        started = gatt.writeCharacteristic(position);
        if (started) sentVersion = positionVersion;
      } else if (routeChar != null && guidanceVersion != sentGuidanceVersion) {
        byte[] packet = ByteBuffer.allocate(5).order(ByteOrder.LITTLE_ENDIAN)
            .put((byte)guidanceCode).putInt(guidanceMetres).array();
        routeChar.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
        routeChar.setValue(packet); pendingKind = "indicación";
        started = gatt.writeCharacteristic(routeChar);
        if (started) sentGuidanceVersion = guidanceVersion;
      } else if (transfer != null && mapChar != null) {
        if (mapStage == 3) {
          pendingKind = "confirmación del mapa";
          started = gatt.readCharacteristic(mapChar);
        } else {
        byte[] packet = new byte[20];
        packet[1] = (byte)mapSequence;
        if (mapStage == 0) {
          packet[0] = 1;
          ByteBuffer.wrap(packet).order(ByteOrder.LITTLE_ENDIAN).putInt(2, transfer.lat).putInt(6, transfer.lon);
        } else if (mapStage == 1) {
          packet[0] = 2; packet[2] = (byte)mapOffset; packet[3] = (byte)(mapOffset >> 8);
          System.arraycopy(transfer.pixels, mapOffset, packet, 4, 16);
        } else packet[0] = 3;
        mapChar.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
        mapChar.setValue(packet); pendingKind = "mapa";
        started = gatt.writeCharacteristic(mapChar);
        }
      } else return;
      if (started) {
        pending = true;
        long thisOperation = ++operationId;
        main.postDelayed(() -> {
          if (active && pending && operationId == thisOperation) {
            pending = false; setStatus("La placa no respondió. Reconectando…");
            closeGatt(); stopLocation(); main.postDelayed(() -> { if (active) scan(); }, 2000);
          }
        }, 8000);
      }
    } catch (SecurityException e) { failConnection("Falta permiso Bluetooth."); }
  }
  private void failConnection(String message) {
    setStatus(message); closeGatt(); stopLocation();
  }
  private void closeGatt() {
    connected = false; pending = false; position = batteryChar = mapChar = routeChar = null; battery = -1; rssi = Integer.MIN_VALUE;
    latest = null; lastLocation = null; lastConfirmed = 0;
    transfer = null; mapCenter = null; mapStatus = "Sin conexión"; nextMapAttempt = 0;
    BluetoothGatt old = gatt; gatt = null;
    if (old != null) { try { old.disconnect(); old.close(); } catch (SecurityException ignored) {} }
  }
  private void stopLocation() {
    try { if (locationManager != null) locationManager.removeUpdates(this); } catch (SecurityException ignored) {}
  }
  @Override public void onDestroy() {
    active = false; stopScan(); stopLocation(); closeGatt(); main.removeCallbacksAndMessages(null);
    instance = null; super.onDestroy();
  }
}
