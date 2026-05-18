package com.app.services;

import com.app.controllers.EventController;
import com.app.models.Task;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.app.dto.PlaceDTO;

@Service
public class GoogleAPIBoundary {

    private final RestTemplate restTemplate = new RestTemplate();

    // cache: origin -> (destination -> distance)
    private final Map<String, Map<String, Double>> cache = new HashMap<>();

    public double getDistanceBetween(double ax, double ay, double bx, double by) {

        String origin = ax + "," + ay;
        String destination = bx + "," + by;

        cache.putIfAbsent(origin, new HashMap<>());

        if (cache.get(origin).containsKey(destination)) {
            return cache.get(origin).get(destination);
        }

        String url =
                "https://maps.googleapis.com/maps/api/distancematrix/json"
                        + "?origins=" + origin
                        + "&destinations=" + destination
                        + "&mode=walking"
                        + "&key=" + "AIzaSyAW-Omq-x483OO6Xqnebg1JIjmEVIZOvOA";

        Map response = restTemplate.getForObject(url, Map.class);

        double distance;

        try {
            distance = extractDistance(response);

            // store cache
            cache.get(origin).put(destination, distance);

            return distance;

        } catch (Exception e) {
            // fallback if Google fails
            distance = haversine(ax, ay, bx, by);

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

    private double haversine(double ax, double ay, double bx, double by) {

        double R = 6371000;

        double lat1 = ax;
        double lon1 = ay;
        double lat2 = bx;
        double lon2 = by;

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

    public List<Map<String, Object>> searchPlaces(String query) {

        String url =
                "https://maps.googleapis.com/maps/api/place/autocomplete/json"
                        + "?input=" + query
                        + "&components=country:lt"
                        + "&key=AIzaSyAW-Omq-x483OO6Xqnebg1JIjmEVIZOvOA";

        Map response =
                restTemplate.getForObject(url, Map.class);

        List<Map<String, Object>> result =
                new ArrayList<>();

        if(response == null) {
            return result;
        }

        List predictions =
                (List) response.get("predictions");

        if(predictions == null) {
            return result;
        }

        for(Object obj : predictions) {

            Map prediction = (Map) obj;

            String description =
                    (String) prediction.get("description");

            String placeId =
                    (String) prediction.get("place_id");

            Map<String, Object> item =
                    new HashMap<>();

            item.put("description", description);
            item.put("placeId", placeId);

            result.add(item);
        }

        return result;
    }

    public Map<String, Object> getPlaceDetails(String placeId) {

        String url =
                "https://maps.googleapis.com/maps/api/place/details/json"
                        + "?place_id=" + placeId
                        + "&fields=formatted_address,geometry"
                        + "&key=AIzaSyAW-Omq-x483OO6Xqnebg1JIjmEVIZOvOA";

        Map response =
                restTemplate.getForObject(url, Map.class);

        Map result =
                (Map) response.get("result");

        Map geometry =
                (Map) result.get("geometry");

        Map location =
                (Map) geometry.get("location");

        Map<String, Object> place =
                new HashMap<>();

        place.put(
                "address",
                result.get("formatted_address")
        );

        place.put(
                "lat",
                ((Number) location.get("lat")).doubleValue()
        );

        place.put(
                "lng",
                ((Number) location.get("lng")).doubleValue()
        );

        return place;
    }

    public Map<String, Object> getDirections(List<EventController.RoutePoint> points) {

        String origin = points.get(0).x() + "," + points.get(0).y();
        String destination = points.get(points.size() - 1).x() + "," + points.get(points.size() - 1).y();

        String waypoints = points.stream()
                .skip(1)
                .limit(points.size() - 2)
                .map(p -> p.x() + "," + p.y())
                .reduce((a, b) -> a + "|" + b)
                .orElse("");

        String url =
                "https://maps.googleapis.com/maps/api/directions/json"
                        + "?origin=" + origin
                        + "&destination=" + destination
                        + "&waypoints=" + waypoints
                        + "&mode=walking"
                        + "&key=AIzaSyAW-Omq-x483OO6Xqnebg1JIjmEVIZOvOA";

        return restTemplate.getForObject(url, Map.class);
    }
}