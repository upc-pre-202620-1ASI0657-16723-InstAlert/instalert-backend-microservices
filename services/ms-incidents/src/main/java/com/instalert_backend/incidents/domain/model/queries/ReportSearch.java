package com.instalert_backend.incidents.domain.model.queries;

import static com.instalert.chassis.ApplicationFailure.Kind.INVALID;

import com.instalert.chassis.ApplicationFailure;
import java.time.Instant;
import java.util.*;

public record ReportSearch(
    String type,
    String severity,
    String status,
    Instant from,
    Instant to,
    Double minLat,
    Double maxLat,
    Double minLng,
    Double maxLng,
    int page,
    int size) {
  public ReportSearch {
    ApplicationFailure.require(
        page >= 0
            && page <= 10000
            && size >= 1
            && size <= 100
            && (from == null || to == null || !from.isAfter(to)),
        INVALID,
        "Invalid report query");
    var bounds = Arrays.asList(minLat, maxLat, minLng, maxLng);
    if (bounds.stream().anyMatch(Objects::nonNull))
      ApplicationFailure.require(
          bounds.stream().allMatch(Objects::nonNull)
              && bounds.stream().allMatch(Double::isFinite)
              && minLat >= -90
              && maxLat <= 90
              && minLng >= -180
              && maxLng <= 180
              && minLat <= maxLat
              && minLng <= maxLng,
          INVALID,
          "Invalid geographic bounds");
  }
}
