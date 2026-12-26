// bt.h — Bluetooth (the editor: Functions → Bluetooth). On — the watch shows itself over Bluetooth Low Energy under
// its name, PopkaWatch: a phone sees it (in an app such as nRF Connect or LightBlue; iOS's own Bluetooth settings list
// only devices it has a use for). Off — no Bluetooth code in the firmware at all, and its memory is free for the rest
// (the Arduino core gives it back when nothing uses Bluetooth).
// It starts a moment after the first frames (bt_tick, from loop): the panel's buffers are in internal memory by then.
#pragma once
#include <esp_mac.h>

// One at a time with Wi-Fi: Bluetooth keeps ~71 KB of internal memory (NimBLE, the core keeps it internal), Wi-Fi needs
// ~65 KB to start, and next to the panel's buffers there are 103 KB free — both on crashed at the first frame (the
// editor and studio.py turn the other one off). A board whose radio takes both (board.h: HALO_COEX — the C6, its
// passport's "coex") runs them together: Wi-Fi in, Bluetooth out (bridge.h)
// The weather over Bluetooth takes Bluetooth itself: on the watch (wxble.h) for its exchanges, on the station (station.h)
// all the time — the studio turns this Bluetooth off with it (studio.py)
#if FN_BT && ((defined(FN_WXBLE) && FN_WXBLE) || (defined(FN_STATION) && FN_STATION))
#error "System → Weather takes Bluetooth itself: turn the Bluetooth function off"
#endif
#if defined(FN_WXBLE) && FN_WXBLE && FN_WIFI
#error "The weather from the station needs no Wi-Fi, and Bluetooth and Wi-Fi don't fit in this watch's memory together"
#endif
#if FN_BT && FN_WIFI && !defined(HALO_COEX)
#error "Bluetooth and Wi-Fi don't fit in internal memory together: turn one of them off"
#endif

#if FN_BT && FN_WIFI && !defined(__EMSCRIPTEN__)
#include "bridge.h"
#elif FN_BT && !defined(__EMSCRIPTEN__)
#include <BLEDevice.h>

static uint32_t bt_at;  // when to start (ms); 0 — started

#if HAS_GPSMAP && defined(MAP_LAT0)
// Experimental GPS receiver. Values are signed little-endian 32-bit integers:
// latitude/longitude in 1e-7 degrees, accuracy and speed in centimetres,
// bearing in hundredths of a degree. -1 means an unknown optional value.
class PhoneGpsCallbacks : public BLECharacteristicCallbacks {
  void onWrite(BLECharacteristic *c) override {
    String value = c->getValue();
    if (value.length() != 20) return;
    int32_t p[5];
    memcpy(p, value.c_str(), sizeof(p));
    if (p[0] < -900000000 || p[0] > 900000000 ||
        p[1] < -1800000000 || p[1] > 1800000000 ||
        p[2] < -1 || p[3] < -1 || p[4] < -1 || p[4] >= 36000) return;
    portENTER_CRITICAL(&gm::nav_mux);
    gm::nav_in.lat = p[0] / 10000000.0;
    gm::nav_in.lon = p[1] / 10000000.0;
    gm::nav_in.acc = p[2] < 0 ? 100.0f : p[2] / 100.0f;
    gm::nav_in.spd = p[3] < 0 ? -1.0f : p[3] / 100.0f;
    gm::nav_in.crs = p[4] < 0 ? -1.0f : p[4] * (PI / 18000.0f);
    gm::nav_in.pos_seq++;
    portEXIT_CRITICAL(&gm::nav_mux);
    if (!gm::gps_on) gm::rq_gps_set = 1;
  }
};
class PhoneGpsServerCallbacks : public BLEServerCallbacks {
  void onDisconnect(BLEServer *) override { BLEDevice::startAdvertising(); }
};
static PhoneGpsCallbacks phone_gps_callbacks;
static PhoneGpsServerCallbacks phone_gps_server_callbacks;
class PhoneMapCallbacks : public BLECharacteristicCallbacks {
  void onWrite(BLECharacteristic *c) override {
    String value = c->getValue();
    phone_map::frame((const uint8_t *)value.c_str(), value.length());
  }
  void onRead(BLECharacteristic *c) override {
    uint8_t state[10];
    phone_map::status(state);
    c->setValue(state, sizeof(state));
  }
};
static PhoneMapCallbacks phone_map_callbacks;
class PhoneRouteCallbacks : public BLECharacteristicCallbacks {
  void onWrite(BLECharacteristic *c) override {
    String value = c->getValue();
    phone_map::guidance((const uint8_t *)value.c_str(), value.length());
  }
};
static PhoneRouteCallbacks phone_route_callbacks;
static BLECharacteristic *phone_gps_battery;
static uint32_t phone_gps_battery_at;
#endif

static void bt_begin() {
  bt_at = millis() + 1500;
}

static void bt_tick() {
#if HAS_GPSMAP && defined(MAP_LAT0)
  if (!bt_at && phone_gps_battery && (int32_t)(millis() - phone_gps_battery_at) >= 0) {
    phone_gps_battery_at = millis() + 10000;
    const HaloBattery battery = halo_battery();
    uint8_t value[2] = {
      (uint8_t)(battery.ok && battery.present && battery.percent >= 0 && battery.percent <= 100 ? battery.percent : 255),
      (uint8_t)((battery.usb ? 1 : 0) | (battery.charging ? 2 : 0))
    };
    phone_gps_battery->setValue(value, sizeof(value));
  }
#endif
  if (!bt_at || (int32_t)(millis() - bt_at) < 0) return;
  bt_at = 0;
  const unsigned before = heap_caps_get_free_size(MALLOC_CAP_INTERNAL) / 1024;
  BLEDevice::init("PopkaWatch");
  BLEAdvertising *adv = BLEDevice::getAdvertising();
#if HAS_GPSMAP && defined(MAP_LAT0)
  // Give this new GATT layout its own stable, per-board random-static BLE
  // identity so a phone cannot reuse the previous layout for the old address.
  uint8_t factoryMac[6];
  if (esp_read_mac(factoryMac, ESP_MAC_BT) == ESP_OK) {
    factoryMac[5] ^= 0x53;
#if defined(CONFIG_BLUEDROID_ENABLED)
    factoryMac[0] = (factoryMac[0] & 0x3f) | 0xc0;
    if (!adv->setDeviceAddress(factoryMac, BLE_ADDR_TYPE_RANDOM)) LOG("bt: could not set GPS address\n");
#elif defined(CONFIG_NIMBLE_ENABLED)
    uint8_t randomAddr[6];
    for (int i = 0; i < 6; ++i) randomAddr[i] = factoryMac[5 - i];
    randomAddr[5] = (randomAddr[5] & 0x3f) | 0xc0;
    if (!BLEDevice::setOwnAddr(randomAddr) || !BLEDevice::setOwnAddrType(BLE_OWN_ADDR_RANDOM))
      LOG("bt: could not set GPS address\n");
#endif
  }
  BLEServer *server = BLEDevice::createServer();
  server->setCallbacks(&phone_gps_server_callbacks);
  // Use a new service UUID after the GATT layout change, to avoid stale caches.
  BLEService *service = server->createService(BLEUUID("65aa0011-6f5f-4a1f-8ae4-f9cc981b33d1"), 24);
#if defined(CONFIG_BLUEDROID_ENABLED)
  BLECharacteristic *position = service->createCharacteristic(
      "65aa0002-6f5f-4a1f-8ae4-f9cc981b33d1", BLECharacteristic::PROPERTY_WRITE);
  position->setAccessPermissions(ESP_GATT_PERM_WRITE_ENCRYPTED);
  phone_gps_battery = service->createCharacteristic(
      "65aa0003-6f5f-4a1f-8ae4-f9cc981b33d1", BLECharacteristic::PROPERTY_READ);
  phone_gps_battery->setAccessPermissions(ESP_GATT_PERM_READ_ENCRYPTED);
  BLECharacteristic *map = service->createCharacteristic(
      "65aa0004-6f5f-4a1f-8ae4-f9cc981b33d1", BLECharacteristic::PROPERTY_WRITE | BLECharacteristic::PROPERTY_READ);
  map->setAccessPermissions(ESP_GATT_PERM_WRITE_ENCRYPTED | ESP_GATT_PERM_READ_ENCRYPTED);
  BLECharacteristic *route = service->createCharacteristic(
      "65aa0005-6f5f-4a1f-8ae4-f9cc981b33d1", BLECharacteristic::PROPERTY_WRITE);
  route->setAccessPermissions(ESP_GATT_PERM_WRITE_ENCRYPTED);
#else
  BLECharacteristic *position = service->createCharacteristic(
      "65aa0002-6f5f-4a1f-8ae4-f9cc981b33d1",
      BLECharacteristic::PROPERTY_WRITE | BLECharacteristic::PROPERTY_WRITE_ENC);
  phone_gps_battery = service->createCharacteristic(
      "65aa0003-6f5f-4a1f-8ae4-f9cc981b33d1",
      BLECharacteristic::PROPERTY_READ | BLECharacteristic::PROPERTY_READ_ENC);
  BLECharacteristic *map = service->createCharacteristic(
      "65aa0004-6f5f-4a1f-8ae4-f9cc981b33d1",
      BLECharacteristic::PROPERTY_WRITE | BLECharacteristic::PROPERTY_WRITE_ENC |
      BLECharacteristic::PROPERTY_READ | BLECharacteristic::PROPERTY_READ_ENC);
  BLECharacteristic *route = service->createCharacteristic(
      "65aa0005-6f5f-4a1f-8ae4-f9cc981b33d1",
      BLECharacteristic::PROPERTY_WRITE | BLECharacteristic::PROPERTY_WRITE_ENC);
#endif
  map->setCallbacks(&phone_map_callbacks);
  route->setCallbacks(&phone_route_callbacks);
  const uint8_t unavailable[2] = {255, 0};
  phone_gps_battery->setValue((uint8_t *)unavailable, sizeof(unavailable));
  phone_gps_battery_at = millis();
  BLESecurity::setAuthenticationMode(ESP_LE_AUTH_REQ_SC_BOND);
  BLESecurity::setCapability(ESP_IO_CAP_NONE);
  BLESecurity::setInitEncryptionKey();
  position->setCallbacks(&phone_gps_callbacks);
  service->start();
  adv->addServiceUUID(service->getUUID());
#endif
  adv->setAppearance(0x00C0);  // a watch (Bluetooth's appearance list: 0x00C0 — generic watch)
  adv->setScanResponse(true);
  BLEDevice::startAdvertising();
  LOG("bt: on, PopkaWatch, free internal %u -> %u KB (largest %u KB)\n", before,
      (unsigned)(heap_caps_get_free_size(MALLOC_CAP_INTERNAL) / 1024),
      (unsigned)(heap_caps_get_largest_free_block(MALLOC_CAP_INTERNAL) / 1024));
}
#else
static inline void bt_begin() {}
static inline void bt_tick() {}
#endif
