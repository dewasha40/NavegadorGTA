package es.navegadorgta.gps;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.zip.GZIPInputStream;

/** Local Shortbread vector tiles, stored in the user's app-private MBTiles file. */
final class OfflineMap {
  static File file(Context c) { return new File(c.getFilesDir(), "asturias.mbtiles"); }
  static boolean installed(Context c) { return file(c).isFile(); }
  static void draw(Context context, Canvas canvas, int left, int top) throws IOException {
    File f = file(context);
    if (!f.isFile()) throw new IOException("Descarga primero el mapa de Asturias");
    final int zoom = 14, scale = 2, size = 256 * scale;
    int x0 = Math.floorDiv(left, size), y0 = Math.floorDiv(top, size);
    int x1 = Math.floorDiv(left + 127, size), y1 = Math.floorDiv(top + 127, size);
    canvas.drawColor(0xff202020);
    boolean found = false;
    try (SQLiteDatabase db = SQLiteDatabase.openDatabase(f.getAbsolutePath(), null, SQLiteDatabase.OPEN_READONLY)) {
      for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) {
        if (x < 0 || y < 0 || x >= (1 << zoom) || y >= (1 << zoom)) continue;
        try (Cursor cursor = db.rawQuery("SELECT tile_data FROM tiles WHERE zoom_level=? AND tile_column=? AND tile_row=?", new String[]{"14", Integer.toString(x), Integer.toString((1 << zoom) - 1 - y)})) {
          if (!cursor.moveToFirst()) continue;
          found = true;
          byte[] bytes = cursor.getBlob(0);
          if (bytes.length > 1 && (bytes[0] & 255) == 31 && (bytes[1] & 255) == 139) {
            try (GZIPInputStream in = new GZIPInputStream(new ByteArrayInputStream(bytes)); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
              byte[] buf = new byte[8192]; int n;
              while ((n = in.read(buf)) != -1) { if (out.size() + n > 16 * 1024 * 1024) throw new IOException("Tesela demasiado grande"); out.write(buf, 0, n); }
              bytes = out.toByteArray();
            }
          }
          drawTile(bytes, canvas, x * size - left, y * size - top, size);
        }
      }
    } catch (RuntimeException e) { throw new IOException("No se pudo leer el mapa de Asturias", e); }
    if (!found) throw new IOException("La ubicación está fuera del mapa descargado");
  }
  private static void drawTile(byte[] data, Canvas canvas, int dx, int dy, int size) throws IOException {
    Reader tile = new Reader(data);
    while (tile.more()) {
      int tag = tile.varint();
      if ((tag >>> 3) == 3 && (tag & 7) == 2) drawLayer(tile.bytes(), canvas, dx, dy, size);
      else tile.skip(tag & 7);
    }
  }
  private static void drawLayer(byte[] data, Canvas canvas, int dx, int dy, int size) throws IOException {
    Reader layer = new Reader(data); String name = ""; int extent = 4096;
    ArrayList<byte[]> features = new ArrayList<>();
    while (layer.more()) {
      int tag = layer.varint(), field = tag >>> 3, wire = tag & 7;
      if (field == 1 && wire == 2) name = new String(layer.bytes(), java.nio.charset.StandardCharsets.UTF_8);
      else if (field == 2 && wire == 2) features.add(layer.bytes());
      else if (field == 5 && wire == 0) extent = layer.varint();
      else layer.skip(wire);
    }
    int color;
    if (name.equals("streets") || name.equals("ferries")) color = 0xffeeeeee;
    else if (name.equals("water") || name.equals("waterways")) color = 0xff4080e0;
    else if (name.equals("buildings")) color = 0xff808080;
    else return;
    if (extent <= 0 || extent > 65536) throw new IOException("Tesela incorrecta");
    for (byte[] bytes : features) {
      Reader feature = new Reader(bytes); int type = 0; byte[] geometry = null;
      while (feature.more()) {
        int tag = feature.varint(), field = tag >>> 3, wire = tag & 7;
        if (field == 3 && wire == 0) type = feature.varint();
        else if (field == 4 && wire == 2) geometry = feature.bytes();
        else feature.skip(wire);
      }
      if (geometry == null || type < 2 || type > 3) continue;
      Reader g = new Reader(geometry); Path path = new Path(); int x = 0, y = 0;
      while (g.more()) {
        int command = g.varint(), op = command & 7, count = command >>> 3;
        if (count > 100000) throw new IOException("Geometría incorrecta");
        if (op == 7) { path.close(); continue; }
        if (op != 1 && op != 2) throw new IOException("Geometría desconocida");
        for (int i = 0; i < count; i++) {
          int a = g.varint(), b = g.varint(); x += (a >>> 1) ^ -(a & 1); y += (b >>> 1) ^ -(b & 1);
          float px = dx + x * (float)size / extent, py = dy + y * (float)size / extent;
          if (op == 1) path.moveTo(px, py); else path.lineTo(px, py);
        }
      }
      Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); p.setColor(color);
      p.setStyle(type == 3 ? Paint.Style.FILL : Paint.Style.STROKE); p.setStrokeWidth(2.5f);
      canvas.drawPath(path, p);
    }
  }
  private static final class Reader {
    final byte[] b; int p;
    Reader(byte[] b) { this.b = b; }
    boolean more() { return p < b.length; }
    int varint() throws IOException {
      int v = 0;
      for (int shift = 0; shift < 35; shift += 7) {
        if (p >= b.length) throw new IOException("Tesela truncada");
        int c = b[p++] & 255; v |= (c & 127) << shift;
        if ((c & 128) == 0) return v;
      }
      throw new IOException("Número incorrecto");
    }
    byte[] bytes() throws IOException {
      int n = varint(); if (n < 0 || n > b.length - p) throw new IOException("Tesela truncada");
      byte[] out = java.util.Arrays.copyOfRange(b, p, p + n); p += n; return out;
    }
    void skip(int wire) throws IOException {
      if (wire == 0) { // discard full 64-bit varint
        for (int i = 0; i < 10; i++) { if (p >= b.length) throw new IOException("Tesela truncada"); if ((b[p++] & 128) == 0) return; }
        throw new IOException("Varint incorrecto");
      }
      if (wire == 2) { bytes(); return; }
      int n = wire == 1 ? 8 : wire == 5 ? 4 : -1;
      if (n < 0 || n > b.length - p) throw new IOException("Campo incorrecto"); p += n;
    }
  }
}
