package btools.router;

/** Small adapter to BRouter's package-private turn instruction fields. */
public final class PopkaHints {
  public static int[][] read(OsmTrack track) {
    if (track.voiceHints == null) return new int[0][0];
    int[][] out = new int[track.voiceHints.list.size()][2];
    for (int i = 0; i < out.length; i++) {
      VoiceHint h = track.voiceHints.list.get(i);
      int cmd = h.cmd;
      int code = cmd == 13 || cmd == 14 ? 4 : cmd == 100 ? 5 :
        (cmd == 2 || cmd == 3 || cmd == 4 || cmd == 8 || cmd == 10 || cmd == 17) ? 1 :
        (cmd == 5 || cmd == 6 || cmd == 7 || cmd == 9 || cmd == 11 || cmd == 18) ? 2 : 3;
      out[i] = new int[]{ h.indexInTrack, code };
    }
    return out;
  }
}
