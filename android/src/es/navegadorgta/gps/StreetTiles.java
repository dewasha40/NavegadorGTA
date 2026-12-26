package es.navegadorgta.gps;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.location.Location;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** Downloads only the visible OpenStreetMap tiles and converts them for the display. */
final class StreetTiles {
  static final int ZOOM = 15, SIDE = 128, BYTES = SIDE * SIDE / 4;
  private static final long CACHE_MS = 7L * 24 * 60 * 60 * 1000;
  private static final int MAX_BYTES = 2 * 1024 * 1024;
  static final class Result {
    final int lat, lon;
    final byte[] pixels;
    Result(int lat, int lon, byte[] pixels) { this.lat = lat; this.lon = lon; this.pixels = pixels; }
  }
  static Result fetch(Context context, Location location, RoutePlanner.Route route) throws Exception {
    double lat = Math.max(-85.0, Math.min(85.0, location.getLatitude()));
    double lon = Math.max(-180.0, Math.min(180.0, location.getLongitude()));
    double world = 256.0 * (1 << ZOOM);
    double px = (lon + 180.0) / 360.0 * world;
    double sin = Math.sin(Math.toRadians(lat));
    double py = (.5 - Math.log((1 + sin) / (1 - sin)) / (4 * Math.PI)) * world;
    int left = (int)Math.floor(px - SIDE / 2.0), top = (int)Math.floor(py - SIDE / 2.0);
    int x0 = Math.floorDiv(left, 256), y0 = Math.floorDiv(top, 256);
    int x1 = Math.floorDiv(left + SIDE - 1, 256), y1 = Math.floorDiv(top + SIDE - 1, 256);
    Bitmap bitmap = Bitmap.createBitmap(SIDE, SIDE, Bitmap.Config.ARGB_8888);
    try {
      Canvas canvas = new Canvas(bitmap);
      OfflineMap.draw(context, canvas, left, top);
      if (route != null && route.points.length > 1) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(0xFF00FF00); paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3.0f); paint.setStrokeJoin(Paint.Join.ROUND);
        Path path = new Path();
        boolean first = true;
        for (RoutePlanner.Point p : route.points) {
          double clamped = Math.max(-85.0, Math.min(85.0, p.lat));
          double a = Math.sin(Math.toRadians(clamped));
          float tx = (float)((p.lon + 180.0) / 360.0 * world - left);
          float ty = (float)((.5 - Math.log((1 + a) / (1 - a)) / (4 * Math.PI)) * world - top);
          if (first) { path.moveTo(tx, ty); first = false; } else path.lineTo(tx, ty);
        }
        canvas.drawPath(path, paint);
      }
      int[] pixels = new int[SIDE * SIDE];
      bitmap.getPixels(pixels, 0, SIDE, 0, 0, SIDE, SIDE);
      byte[] packed = new byte[BYTES];
      for (int i = 0; i < pixels.length; i++) {
        int c = pixels[i], r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
        // Adapt the source map to the screen's dark, four-colour palette.
        int color;
        if (g > 175 && r < 100 && b < 100) color = 3;
        else if (b > r + 12 && b > g + 3) color = 1;
        else if (r > 150 && g > 145 && b > 130) color = 2;
        else color = 0;
        packed[i / 4] |= (byte)(color << ((i % 4) * 2));
      }
      return new Result((int)Math.round(lat * 1e7), (int)Math.round(lon * 1e7), packed);
    } finally { bitmap.recycle(); }
  }
  private static Bitmap tile(Context context, int x, int y) throws Exception {
    File dir = new File(context.getCacheDir(), "mapas-osm");
    if (!dir.exists() && !dir.mkdirs()) throw new java.io.IOException("No se pudo crear la caché");
    File cached = new File(dir, ZOOM + "_" + x + "_" + y + ".png");
    byte[] data = null;
    if (cached.isFile() && System.currentTimeMillis() - cached.lastModified() < CACHE_MS)
      try (InputStream in = new FileInputStream(cached)) { data = readBounded(in); }
    if (data == null) {
      URL url = new URL("https://tile.openstreetmap.org/" + ZOOM + "/" + x + "/" + y + ".png");
      HttpURLConnection connection = (HttpURLConnection)url.openConnection();
      connection.setConnectTimeout(12000); connection.setReadTimeout(15000);
      connection.setRequestProperty("User-Agent", "NavegadorGTA/0.4 (+https://github.com/dewasha40/NavegadorGTA)");
      try {
        int status = connection.getResponseCode();
        if (status != 200) throw new java.io.IOException("Servidor de mapas: " + status);
        try (InputStream in = connection.getInputStream()) { data = readBounded(in); }
      } finally { connection.disconnect(); }
      Bitmap check = BitmapFactory.decodeByteArray(data, 0, data.length);
      if (check == null || check.getWidth() != 256 || check.getHeight() != 256) {
        if (check != null) check.recycle();
        throw new java.io.IOException("El mapa descargado no es válido");
      }
      check.recycle();
      File temp = new File(dir, cached.getName() + ".tmp");
      try (FileOutputStream out = new FileOutputStream(temp)) { out.write(data); }
      if (!temp.renameTo(cached)) temp.delete();
    }
    Bitmap tile = BitmapFactory.decodeByteArray(data, 0, data.length);
    if (tile == null) { cached.delete(); throw new java.io.IOException("No se pudo leer el mapa"); }
    return tile;
  }
  private static byte[] readBounded(InputStream in) throws java.io.IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    byte[] chunk = new byte[8192];
    int n, total = 0;
    while ((n = in.read(chunk)) != -1) {
      total += n;
      if (total > MAX_BYTES) throw new java.io.IOException("El archivo de mapa es demasiado grande");
      out.write(chunk, 0, n);
    }
    return out.toByteArray();
  }
}
