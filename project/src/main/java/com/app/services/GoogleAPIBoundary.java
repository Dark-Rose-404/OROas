package com.app.services;

import com.app.models.Task;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class GoogleAPIBoundary {

    private final RestTemplate restTemplate = new RestTemplate();

    // cache: origin -> (destination -> distance)
    private final Map<String, Map<String, Double>> cache = new HashMap<>();

    public double getDistanceBetween(Task a, Task b) {

        if (a.getCoordinateX() == null || a.getCoordinateY() == null ||
                b.getCoordinateX() == null || b.getCoordinateY() == null) {
            return haversine(a, b);
        }

        String origin = a.getCoordinateX() + "," + a.getCoordinateY();
        String destination = b.getCoordinateX() + "," + b.getCoordinateY();

        return getDistanceBetween(origin, destination, a, b);
    }

    private double getDistanceBetween(String origin, String destination, Task a, Task b) {

        cache.putIfAbsent(origin, new HashMap<>());

        if (cache.get(origin).containsKey(destination)) {
            return cache.get(origin).get(destination);
        }

        String url =
                "https://maps.googleapis.com/maps/api/distancematrix/json"
                        + "?origins=" + origin
                        + "&destinations=" + destination
                        + "&mode=walking"
                        + "&key=" + "YOUR_API_KEY";

        Map response = restTemplate.getForObject(url, Map.class);

        double distance;

        try {
            distance = extractDistance(response);

            // store cache
            cache.get(origin).put(destination, distance);

            return distance;

        } catch (Exception e) {
            // fallback if Google fails
            distance = haversine(a, b);

            cache.get(origin).put(destination, distance);

            return distance;
        }
    }

    private double extractDistance(Map response) {

        if (response == null) {
            throw new RuntimeException("Null response from Google API");
        }

        List rows = (List) response.get("rows");

        if (rows == null || rows.isEmpty()) {
            throw new RuntimeException("Empty rows");
        }

        Map row0 = (Map) rows.get(0);
        List elements = (List) row0.get("elements");

        if (elements == null || elements.isEmpty()) {
            throw new RuntimeException("Empty elements");
        }

        Map element0 = (Map) elements.get(0);

        String status = (String) element0.get("status");

        if (!"OK".equals(status)) {
            throw new RuntimeException("Route status: " + status);
        }

        Map distance = (Map) element0.get("distance");

        if (distance == null) {
            throw new RuntimeException("No distance field");
        }

        return ((Number) distance.get("value")).doubleValue();
    }

    private double haversine(Task a, Task b) {

        double R = 6371000; // meters

        double lat1 = a.getCoordinateX();
        double lon1 = a.getCoordinateY();
        double lat2 = b.getCoordinateX();
        double lon2 = b.getCoordinateY();

        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);

        double x =
                Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                        Math.cos(Math.toRadians(lat1)) *
                                Math.cos(Math.toRadians(lat2)) *
                                Math.sin(dLon / 2) *
                                Math.sin(dLon / 2);

        double c = 2 * Math.atan2(Math.sqrt(x), Math.sqrt(1 - x));

        return R * c;
    }
}