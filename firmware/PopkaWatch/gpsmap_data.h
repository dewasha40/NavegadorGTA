// Generic placeholder graph. Live streets are supplied by the paired phone.
#pragma once
#include <stdint.h>
#define MAP_UNIT 4
#define MAP_HALF 4400
#define MAP_LAT0 0.0
#define MAP_LON0 0.0
#define MAP_HOME_X 0
#define MAP_HOME_Y 0
#define MAP_NODES 4
static const int16_t map_nodes[] = {-1000,-1000, 1000,-1000, 1000,1000, -1000,1000};
static const char *const map_names[] = {""};
struct MapEdge { uint16_t a, b; uint8_t cls, ow; uint16_t name; uint32_t off; uint16_t n; int16_t x0, y0, x1, y1; };
#define MAP_EDGES 4
static const MapEdge map_edges[] = {
 {0,1,2,0,0,0,2,-1000,-1000,1000,-1000},
 {1,2,2,0,0,2,2,1000,-1000,1000,1000},
 {2,3,2,0,0,4,2,-1000,1000,1000,1000},
 {3,0,2,0,0,6,2,-1000,-1000,-1000,1000}
};
static const int16_t map_epts[] = {-1000,-1000,1000,-1000,1000,-1000,1000,1000,1000,1000,-1000,1000,-1000,1000,-1000,-1000};
struct MapPoly { uint32_t off; uint16_t n; int16_t x0, y0, x1, y1; };
#define MAP_BLD 1
static const MapPoly map_bld[] = {{0,3,10000,10000,10000,10000}};
static const int16_t map_bld_pts[] = {10000,10000,10000,10000,10000,10000};
#define MAP_PARK 0
static const MapPoly map_park[] = {{0,0,0,0,0,0}};
static const int16_t map_park_pts[] = {0,0};
#define MAP_WATER 0
static const MapPoly map_water[] = {{0,0,0,0,0,0}};
static const int16_t map_water_pts[] = {0,0};
