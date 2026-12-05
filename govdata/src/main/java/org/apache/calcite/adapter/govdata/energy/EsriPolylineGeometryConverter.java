/*
 * Copyright (c) 2026 Kenneth Stott
 *
 * This source code is licensed under the Business Source License 1.1
 * found in the LICENSE-BSL.txt file in the root directory of this source tree.
 *
 * NOTICE: Use of this software for training artificial intelligence or
 * machine learning models is strictly prohibited without explicit written
 * permission from the copyright holder.
 */
package org.apache.calcite.adapter.govdata.energy;

import com.fasterxml.jackson.databind.JsonNode;

import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.LineString;

import java.util.ArrayList;
import java.util.List;

/**
 * Converts Esri ArcGIS JSON polyline geometry ({@code {"paths": [[[x,y],...],...]}}) into a
 * WGS84 WKT string. Same JTS-based approach as
 * {@code org.apache.calcite.adapter.govdata.disasters.EsriGeometryConverter} (rings/polygons) and
 * {@code org.apache.calcite.adapter.govdata.lands.PadusGeometryConverter}, duplicated here rather
 * than shared across schema packages per the project's per-schema geometry-helper convention.
 *
 * <p>Each {@code paths} entry is one continuous line; a single path produces a
 * {@code LINESTRING}, multiple paths a {@code MULTILINESTRING}. A path with fewer than two
 * coordinates (a degenerate point) is skipped. A feature can legitimately carry no geometry at
 * all (confirmed live against
 * {@code Natural_Gas_Interstate_and_Intrastate_Pipelines_1}: a small fraction of rows, ~0.2% in a
 * sample, have no {@code geometry} node) — those convert to {@code null} rather than throwing.
 */
final class EsriPolylineGeometryConverter {

  /** Shared factory; SRID 4326 (WGS84) — the source is queried with {@code outSR=4326}. */
  private static final GeometryFactory GEOMETRY_FACTORY = new GeometryFactory(
      new org.locationtech.jts.geom.PrecisionModel(), 4326);

  /** IUGG mean Earth radius in meters. */
  private static final double EARTH_RADIUS_M = 6371008.8;

  private EsriPolylineGeometryConverter() {
  }

  /**
   * Converts an Esri geometry node into WKT.
   *
   * @param geometry the {@code feature.geometry} node (expects a {@code paths} array)
   * @return the WKT string, or {@code null} if the node carries no usable path
   */
  static String convert(JsonNode geometry) {
    List<LineString> lines = toLines(geometry);
    if (lines.isEmpty()) {
      return null;
    }

    Geometry geom = lines.size() == 1
        ? lines.get(0)
        : GEOMETRY_FACTORY.createMultiLineString(lines.toArray(new LineString[0]));
    return geom.toText();
  }

  /**
   * Great-circle (haversine) ground length of a WGS84 Esri polyline, summed over the same paths
   * {@link #convert} renders.
   *
   * @param geometry the {@code feature.geometry} node, with coordinates in WGS84 degrees
   * @return the length in meters, or {@code null} if the node carries no usable path
   */
  static Double lengthMeters(JsonNode geometry) {
    List<LineString> lines = toLines(geometry);
    if (lines.isEmpty()) {
      return null;
    }
    double total = 0;
    for (LineString line : lines) {
      Coordinate[] coords = line.getCoordinates();
      for (int i = 1; i < coords.length; i++) {
        total += haversineMeters(coords[i - 1], coords[i]);
      }
    }
    return total;
  }

  private static double haversineMeters(Coordinate from, Coordinate to) {
    double sinLat = Math.sin(Math.toRadians(to.y - from.y) / 2);
    double sinLon = Math.sin(Math.toRadians(to.x - from.x) / 2);
    double h = sinLat * sinLat
        + Math.cos(Math.toRadians(from.y)) * Math.cos(Math.toRadians(to.y)) * sinLon * sinLon;
    return 2 * EARTH_RADIUS_M * Math.asin(Math.sqrt(h));
  }

  /** Parses every usable path of an Esri polyline; empty when the node carries none. */
  private static List<LineString> toLines(JsonNode geometry) {
    List<LineString> lines = new ArrayList<LineString>();
    if (geometry == null || geometry.isMissingNode() || geometry.isNull()) {
      return lines;
    }
    for (JsonNode path : geometry.path("paths")) {
      Coordinate[] coords = toCoordinates(path);
      if (coords != null) {
        lines.add(GEOMETRY_FACTORY.createLineString(coords));
      }
    }
    return lines;
  }

  /** Parses one Esri path ({@code [[x,y],...]}) into a JTS coordinate array. */
  private static Coordinate[] toCoordinates(JsonNode path) {
    if (!path.isArray() || path.size() < 2) {
      return null;
    }
    List<Coordinate> coords = new ArrayList<Coordinate>(path.size());
    for (JsonNode point : path) {
      if (!point.isArray() || point.size() < 2) {
        continue;
      }
      coords.add(new Coordinate(point.get(0).asDouble(), point.get(1).asDouble()));
    }
    if (coords.size() < 2) {
      return null;
    }
    return coords.toArray(new Coordinate[0]);
  }
}
