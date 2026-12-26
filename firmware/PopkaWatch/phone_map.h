// Map image supplied by the paired phone. RGB palette indices, four pixels per byte.
// The phone supplies a 128x128 tile centred at (lat, lon), Web Mercator zoom 15.
#pragma once
#if FN_BT && HAS_GPSMAP && !defined(__EMSCRIPTEN__)
namespace phone_map {
static constexpr int SIDE = 128, BYTES = SIDE * SIDE / 4;
static portMUX_TYPE mux = portMUX_INITIALIZER_UNLOCKED;
static uint8_t *front = nullptr, *incoming = nullptr;
static uint16_t offset = 0;
static uint8_t sequence = 0;
static uint8_t currentSequence = 0;
static int32_t centerLat = 0, centerLon = 0, pendingLat = 0, pendingLon = 0;
static bool receiving = false, available = false;
static uint8_t turnCode = 0;
static uint32_t turnMetres = 0, turnAt = 0;

static void guidance(const uint8_t *p, size_t n) {
  if (!p || n != 5 || p[0] > 5) return;
  uint32_t metres;
  memcpy(&metres, p + 1, 4);
  if (metres > 10000000) return;
  portENTER_CRITICAL(&mux);
  turnCode = p[0]; turnMetres = metres; turnAt = millis();
  portEXIT_CRITICAL(&mux);
}

static void frame(const uint8_t *p, size_t n) {
  if (!p || n != 20) return;
  if (p[0] == 1) {
    if (!front) front = (uint8_t *)heap_caps_malloc(BYTES, MALLOC_CAP_SPIRAM | MALLOC_CAP_8BIT);
    if (!incoming) incoming = (uint8_t *)heap_caps_malloc(BYTES, MALLOC_CAP_SPIRAM | MALLOC_CAP_8BIT);
    if (!front || !incoming) { receiving = false; return; }
    sequence = p[1];
    memcpy(&pendingLat, p + 2, 4); memcpy(&pendingLon, p + 6, 4);
    if (pendingLat < -850000000 || pendingLat > 850000000 ||
        pendingLon < -1800000000 || pendingLon > 1800000000) { receiving = false; return; }
    offset = 0; receiving = true;
  } else if (p[0] == 2 && receiving && p[1] == sequence) {
    uint16_t at = (uint16_t)p[2] | ((uint16_t)p[3] << 8);
    if (at != offset || at + 16 > BYTES) { receiving = false; return; }
    memcpy(incoming + at, p + 4, 16); offset += 16;
  } else if (p[0] == 3 && receiving && p[1] == sequence && offset == BYTES) {
    portENTER_CRITICAL(&mux);
    uint8_t *old = front; front = incoming; incoming = old;
    centerLat = pendingLat; centerLon = pendingLon; currentSequence = sequence; available = true;
    portEXIT_CRITICAL(&mux);
    receiving = false;
  }
}
static void status(uint8_t out[10]) {
  portENTER_CRITICAL(&mux);
  out[0] = available ? 1 : 0;
  out[1] = currentSequence;
  memcpy(out + 2, &centerLat, 4);
  memcpy(out + 6, &centerLon, 4);
  portEXIT_CRITICAL(&mux);
}

static void draw(double lat, double lon, float speed, bool validGps) {
  int32_t clat, clon;
  bool have;
  portENTER_CRITICAL(&mux);
  clat = centerLat; clon = centerLon; have = available && front;
  portEXIT_CRITICAL(&mux);
  const double cLat = clat * 1e-7, cLon = clon * 1e-7;
  const double metresPerPixel = 4.7773142678 * cos(cLat * 0.017453292519943295);
  const float dx = have && validGps ? (float)((lon - cLon) * 111320.0 * cos(cLat * 0.017453292519943295) / metresPerPixel) : 0;
  const float dy = have && validGps ? (float)(-(lat - cLat) * 110540.0 / metresPerPixel) : 0;
  const float scale = (float)HALO_W / SIDE;
  const uint16_t palette[4] = { HALO_PX(0x10A2), HALO_PX(0x18C7), HALO_PX(0x6B4D), HALO_PX(0x97EC) };
  for (int y = hb.y; y < hb.y + hb.rows; y++) {
    if (y < 0 || y >= HALO_H) continue;
    int sy = (int)floorf(64.0f + (y - HALO_H * .5f) / scale + dy);
    uint8_t row[SIDE / 4];
    bool rowOk = have && sy >= 0 && sy < SIDE;
    if (rowOk) {
      portENTER_CRITICAL(&mux);
      memcpy(row, front + sy * (SIDE / 4), sizeof(row));
      portEXIT_CRITICAL(&mux);
    }
    uint16_t *dst = hb.buf + (y - hb.y) * hb.w - hb.bx;
    for (int x = hb.x0; x <= hb.x1; x++) {
      if (x < 0 || x >= HALO_W) continue;
      int sx = (int)floorf(64.0f + (x - HALO_W * .5f) / scale + dx);
      uint8_t index = rowOk && sx >= 0 && sx < SIDE ? (row[sx / 4] >> ((sx % 4) * 2)) & 3 : 0;
      dst[x] = palette[index];
    }
  }
  if (have && validGps) {
    halo_circle(HALO_W * .5f, HALO_H * .5f, 11, 0xFFFFFF, 1);
    halo_circle(HALO_W * .5f, HALO_H * .5f, 7, 0x36D46B, 1);
    char value[24];
    snprintf(value, sizeof(value), "%d km/h", speed >= 0 ? (int)(speed * 3.6f + .5f) : 0);
    halo_rrect(132, 22, HALO_W - 132, 63, 13, 0x11151E, .92f);
    halo_text(gm_t22, value, HALO_W * .5f, (22.0f + 63.0f) * .5f - halo_text_mid(gm_t22, value), 0xFFFFFF, 1, 1);
    uint8_t turn;
    uint32_t metres, updated;
    portENTER_CRITICAL(&mux);
    turn = turnCode; metres = turnMetres; updated = turnAt;
    portEXIT_CRITICAL(&mux);
    if (turn && millis() - updated < 15000) {
      const char *names[] = {"", "IZQUIERDA", "DERECHA", "RECTO", "ROTONDA", "LLEGADA"};
      char guidance[48];
      if (turn == 5) snprintf(guidance, sizeof(guidance), "%s", names[turn]);
      else if (metres >= 1000) snprintf(guidance, sizeof(guidance), "%s  %.1f km", names[turn], metres / 1000.0f);
      else snprintf(guidance, sizeof(guidance), "%s  %lu m", names[turn], (unsigned long)metres);
      halo_rrect(74, 66, HALO_W - 74, 103, 10, 0x11151E, .92f);
      halo_text(gm_t15, guidance, HALO_W * .5f, (66.0f + 103.0f) * .5f - halo_text_mid(gm_t15, guidance), 0xA6FF3D, 1, 1);
    }
  } else {
    halo_rrect(78, HALO_H * .5f - 28, HALO_W - 78, HALO_H * .5f + 28, 12, 0x11151E, .95f);
    const char *message = validGps ? "CARGANDO MAPA" : "SIN GPS";
    halo_text(gm_t22, message, HALO_W * .5f, HALO_H * .5f - halo_text_mid(gm_t22, message), 0xFFFFFF, 1, 1);
  }
  // The driver maintains a cached battery reading; -1 means unavailable.
  // Keep the indicator inside the round display and clear of route guidance.
  const HaloBattery battery = halo_battery();
  char batteryText[8];
  if (battery.ok && battery.present && battery.percent >= 0 && battery.percent <= 100)
    snprintf(batteryText, sizeof(batteryText), "%d%%", (int)battery.percent);
  else snprintf(batteryText, sizeof(batteryText), "--%%");
  const float bx0 = HALO_W - 137.0f, bx1 = HALO_W - 59.0f;
  const float by0 = 108.0f, by1 = 138.0f;
  halo_rrect(bx0, by0, bx1, by1, 9, 0x11151E, .92f);
  halo_text(gm_t15, batteryText, (bx0 + bx1) * .5f,
            (by0 + by1) * .5f - halo_text_mid(gm_t15, batteryText), 0xFFFFFF, 1, 1);
}
}
#endif
