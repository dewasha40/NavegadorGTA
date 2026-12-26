package es.navegadorgta.gps;

import android.content.Context;
import android.location.Location;
import btools.router.OsmNodeNamed;
import btools.router.OsmPathElement;
import btools.router.OsmTrack;
import btools.router.PopkaHints;
import btools.router.RoutingContext;
import btools.router.RoutingEngine;
import btools.router.RoutingParamCollector;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class OfflineRouter {
  static RoutePlanner.Route calculate(Context context, Location start, double lat, double lon, String mode) throws Exception {
    if (!OfflinePackage.ready(context)) throw new IOException("Descarga Asturias primero");
    OfflinePackage.installProfiles(context);
    String profile = mode.equals("bike") ? "trekking.brf" : mode.equals("foot") ? "hiking-mountain.brf" : "car-vario.brf";
    RoutingContext rc = new RoutingContext();
    rc.localFunction = new File(OfflinePackage.profiles(context), profile).getAbsolutePath();
    rc.turnInstructionMode = 4;
    String coords = String.format(Locale.US, "%.7f,%.7f|%.7f,%.7f", start.getLongitude(), start.getLatitude(), lon, lat);
    List<OsmNodeNamed> waypoints = new RoutingParamCollector().getWayPointList(coords);
    RoutingEngine engine = new RoutingEngine(null, null, OfflinePackage.segments(context), waypoints, rc);
    engine.quite = true;
    engine.doRun(120000);
    if (engine.getErrorMessage() != null) throw new IOException(engine.getErrorMessage());
    OsmTrack track = engine.getFoundTrack();
    if (track == null || track.nodes.size() < 2) throw new IOException("No se encontró una ruta");
    RoutePlanner.Point[] points = new RoutePlanner.Point[track.nodes.size()];
    for (int i = 0; i < points.length; i++) {
      OsmPathElement n = track.nodes.get(i);
      points[i] = new RoutePlanner.Point(n.getILat() / 1000000.0 - 90, n.getILon() / 1000000.0 - 180);
    }
    ArrayList<RoutePlanner.Step> steps = new ArrayList<>();
    for (int[] hint : PopkaHints.read(track)) if (hint[0] >= 0 && hint[0] < points.length)
      steps.add(new RoutePlanner.Step(hint[0], hint[1]));
    return new RoutePlanner.Route(points, steps.toArray(new RoutePlanner.Step[0]), new RoutePlanner.Point(lat, lon), mode);
  }
}
