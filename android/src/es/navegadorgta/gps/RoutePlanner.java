package es.navegadorgta.gps;

import android.location.Location;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Locale;

/** A user-requested OSRM route. Coordinates are passed to FOSSGIS' routing service. */
final class RoutePlanner {
  static final class Point {
    final double lat, lon;
    Point(double lat, double lon) { this.lat = lat; this.lon = lon; }
  }
  static final class Step {
    final int index, code;
    Step(int index, int code) { this.index = index; this.code = code; }
  }
  static final class Route {
    final Point[] points;
    final Step[] steps;
    final double[] cumulative;
    final Point destination;
    final String mode;
    int lastIndex;
    Route(Point[] points, Step[] steps, Point destination, String mode) {
      this.points = points; this.steps = steps; this.destination = destination; this.mode = mode;
      cumulative = new double[points.length];
      for (int i = 1; i < points.length; i++) cumulative[i] = cumulative[i - 1] + distance(points[i - 1], points[i]);
    }
    Guidance guidance(Location location) {
      int closest = Math.max(0, lastIndex - 10);
      double best = Double.MAX_VALUE, progress = 0;
      double lat = location.getLatitude(), lon = location.getLongitude();
      double sx = 111320 * Math.cos(Math.toRadians(lat)), sy = 110540;
      for (int i = Math.max(0, lastIndex - 10); i < points.length - 1; i++) {
        double ax = (points[i].lon - lon) * sx, ay = (points[i].lat - lat) * sy;
        double bx = (points[i+1].lon - lon) * sx, by = (points[i+1].lat - lat) * sy;
        double dx = bx - ax, dy = by - ay, len = dx * dx + dy * dy;
        double t = len == 0 ? 0 : Math.max(0, Math.min(1, -(ax * dx + ay * dy) / len));
        double d = Math.hypot(ax + t * dx, ay + t * dy);
        if (d < best) { best = d; closest = i; progress = cumulative[i] + t * (cumulative[i+1] - cumulative[i]); }
      }
      lastIndex = Math.max(lastIndex, closest);
      Point actual = new Point(lat, lon);
      if (distance(actual, destination) < 20) return new Guidance(5, 0, (float)best);
      for (Step step : steps) {
        if (cumulative[step.index] > progress + 3) {
          int remaining = (int)Math.max(0, Math.round(cumulative[step.index] - progress));
          return new Guidance(step.code, remaining, (float)best);
        }
      }
      return new Guidance(3, (int)Math.max(0, cumulative[points.length - 1] - progress), (float)best);
    }
  }
  static final class Guidance {
    final int code, metres;
    final float offRoute;
    Guidance(int code, int metres, float offRoute) { this.code = code; this.metres = metres; this.offRoute = offRoute; }
  }
  private static float distance(Point a, Point b) {
    float[] out = new float[1];
    Location.distanceBetween(a.lat, a.lon, b.lat, b.lon, out);
    return out[0];
  }
  static Route fetch(Location start, double destLat, double destLon, String mode) throws Exception {
    String profile = "bike".equals(mode) ? "bike" : "foot".equals(mode) ? "foot" : "car";
    String pathProfile = "car".equals(profile) ? "driving" : profile;
    String address = String.format(Locale.US,
        "https://routing.openstreetmap.de/routed-%s/route/v1/%s/%.7f,%.7f;%.7f,%.7f?overview=full&geometries=geojson&steps=true",
        profile, pathProfile, start.getLongitude(), start.getLatitude(), destLon, destLat);
    HttpURLConnection conn = (HttpURLConnection)new URL(address).openConnection();
    conn.setConnectTimeout(15000); conn.setReadTimeout(20000);
    conn.setRequestProperty("User-Agent", "NavegadorGTA/0.4 (+https://github.com/dewasha40/NavegadorGTA)");
    byte[] data;
    try {
      if (conn.getResponseCode() != 200) throw new java.io.IOException("El servicio de rutas no respondió");
      try (InputStream in = conn.getInputStream(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
        byte[] chunk = new byte[8192]; int n, count = 0;
        while ((n = in.read(chunk)) != -1) { count += n; if (count > 5 * 1024 * 1024) throw new java.io.IOException("Ruta demasiado grande"); out.write(chunk, 0, n); }
        data = out.toByteArray();
      }
    } finally { conn.disconnect(); }
    JSONObject root = new JSONObject(new String(data, java.nio.charset.StandardCharsets.UTF_8));
    if (!"Ok".equals(root.optString("code"))) throw new java.io.IOException("No se encontró una ruta");
    JSONObject route = root.getJSONArray("routes").getJSONObject(0);
    JSONArray geometry = route.getJSONObject("geometry").getJSONArray("coordinates");
    if (geometry.length() < 2 || geometry.length() > 100000) throw new java.io.IOException("Ruta inválida");
    Point[] points = new Point[geometry.length()];
    for (int i = 0; i < points.length; i++) {
      JSONArray pair = geometry.getJSONArray(i);
      points[i] = new Point(pair.getDouble(1), pair.getDouble(0));
    }
    ArrayList<Step> instructions = new ArrayList<>();
    JSONArray legs = route.getJSONArray("legs");
    int begin = 0;
    for (int l = 0; l < legs.length(); l++) {
      JSONArray rawSteps = legs.getJSONObject(l).getJSONArray("steps");
      for (int s = 0; s < rawSteps.length(); s++) {
        JSONObject maneuver = rawSteps.getJSONObject(s).getJSONObject("maneuver");
        String type = maneuver.optString("type"), modifier = maneuver.optString("modifier");
        if ("depart".equals(type)) continue;
        JSONArray coords = maneuver.getJSONArray("location");
        Point p = new Point(coords.getDouble(1), coords.getDouble(0));
        float best = Float.MAX_VALUE; int bestIndex = begin;
        for (int i = begin; i < points.length; i++) {
          float d = distance(p, points[i]);
          if (d < best) { best = d; bestIndex = i; }
          if (best < 1) break;
        }
        begin = bestIndex;
        int code = "arrive".equals(type) ? 5 : type.contains("roundabout") || type.contains("rotary") ? 4 :
            modifier.contains("left") ? 1 : modifier.contains("right") ? 2 : 3;
        instructions.add(new Step(bestIndex, code));
      }
    }
    return new Route(points, instructions.toArray(new Step[0]), new Point(destLat, destLon), profile);
  }
}
