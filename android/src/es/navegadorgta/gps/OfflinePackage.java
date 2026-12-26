package es.navegadorgta.gps;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** Downloads the regional map and both BRouter routing segments covering Asturias. */
final class OfflinePackage {
  interface Progress { void update(String text); }
  static File segments(Context c) { return new File(c.getFilesDir(), "segments4"); }
  static File profiles(Context c) { return new File(c.getFilesDir(), "profiles2"); }
  static boolean ready(Context c) {
    return OfflineMap.installed(c) && new File(segments(c), "W10_N40.rd5").isFile()
        && new File(segments(c), "W5_N40.rd5").isFile();
  }
  static void download(Context context, Progress progress) throws Exception {
    File dir = segments(context);
    if (!dir.exists() && !dir.mkdirs()) throw new IOException("No se pudo crear el directorio");
    downloadOne("https://download.geofabrik.de/europe/spain/asturias/asturias-shortbread-1.0.mbtiles", OfflineMap.file(context), true, progress, "Mapa de Asturias");
    downloadOne("https://brouter.de/brouter/segments4/W10_N40.rd5", new File(dir, "W10_N40.rd5"), false, progress, "Rutas: zona oeste");
    downloadOne("https://brouter.de/brouter/segments4/W5_N40.rd5", new File(dir, "W5_N40.rd5"), false, progress, "Rutas: zona este");
    progress.update("Asturias descargada. Ya puedes usar los datos sin conexión.");
  }
  private static void downloadOne(String url, File target, boolean map, Progress progress, String label) throws Exception {
    if (target.isFile()) { progress.update(label + ": ya descargado"); return; }
    File temp = new File(target.getParentFile(), target.getName() + ".part");
    HttpURLConnection conn = (HttpURLConnection)new URL(url).openConnection();
    conn.setConnectTimeout(20000); conn.setReadTimeout(30000);
    conn.setRequestProperty("User-Agent", "NavegadorGTA/0.5 (+https://github.com/dewasha40/NavegadorGTA)");
    try {
      if (conn.getResponseCode() != 200) throw new IOException("Error HTTP " + conn.getResponseCode());
      long expected = conn.getContentLengthLong(), count = 0, last = 0;
      try (InputStream in = conn.getInputStream(); FileOutputStream out = new FileOutputStream(temp)) {
        byte[] buf = new byte[32768]; int n;
        while ((n = in.read(buf)) != -1) {
          count += n; if (count > 500L * 1024 * 1024) throw new IOException("Archivo demasiado grande");
          out.write(buf, 0, n);
          if (System.currentTimeMillis() - last > 500) { progress.update(label + ": " + (expected > 0 ? (count * 100 / expected) + "%" : (count / 1048576) + " MB")); last = System.currentTimeMillis(); }
        }
        out.getFD().sync();
      }
      if (count < 100000 || (expected > 0 && count != expected)) throw new IOException("Descarga incompleta");
      if (map) try (SQLiteDatabase db = SQLiteDatabase.openDatabase(temp.getAbsolutePath(), null, SQLiteDatabase.OPEN_READONLY);
                    Cursor cursor = db.rawQuery("SELECT count(*) FROM tiles WHERE zoom_level=14", null)) {
        if (!cursor.moveToFirst() || cursor.getLong(0) == 0) throw new IOException("Mapa no válido");
      }
      if (!temp.renameTo(target)) throw new IOException("No se pudo guardar " + label);
    } finally { conn.disconnect(); if (temp.exists()) temp.delete(); }
  }
  static synchronized void installProfiles(Context context) throws IOException {
    File dir = profiles(context); if (!dir.exists() && !dir.mkdirs()) throw new IOException("No se pudieron preparar los perfiles");
    for (String name : new String[]{"lookups.dat", "car-vario.brf", "trekking.brf", "hiking-mountain.brf"}) {
      File dest = new File(dir, name);
      byte[] expected = EmbeddedProfiles.read(name);
      if (dest.isFile() && dest.length() == expected.length &&
          java.util.Arrays.equals(expected, java.nio.file.Files.readAllBytes(dest.toPath()))) continue;
      File temp = new File(dir, name + ".tmp");
      try {
        try (FileOutputStream out = new FileOutputStream(temp)) { out.write(expected); out.getFD().sync(); }
        java.nio.file.Files.move(temp.toPath(), dest.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
      } finally { if (temp.exists()) temp.delete(); }
    }
  }
}
