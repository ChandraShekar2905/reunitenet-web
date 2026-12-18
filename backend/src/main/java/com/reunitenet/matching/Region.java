package com.reunitenet.matching;

import java.util.Set;

/** What the widening search needs to know about a region: where it is and which facilities it holds. */
public record Region(String regionId, String name, double latitude, double longitude, Set<String> facilityIds) {

    public Region {
        facilityIds = Set.copyOf(facilityIds);
    }

    /** Great-circle (haversine) distance in kilometres. */
    public double distanceKmTo(Region other) {
        double r = 6371.0;
        double dLat = Math.toRadians(other.latitude - latitude), dLon = Math.toRadians(other.longitude - longitude);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(latitude)) * Math.cos(Math.toRadians(other.latitude))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * r * Math.asin(Math.sqrt(a));
    }
}
