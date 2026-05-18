package com.app.dto;

public class PlaceDTO {

    private String placeId;
    private String description;   // what you show in UI list (name + address)
    private String address;       // formatted address
    private double lat;
    private double lng;

    public PlaceDTO() {
    }

    public PlaceDTO(String placeId,
                    String description,
                    String address,
                    double lat,
                    double lng) {
        this.placeId = placeId;
        this.description = description;
        this.address = address;
        this.lat = lat;
        this.lng = lng;
    }

    public String getPlaceId() {
        return placeId;
    }

    public void setPlaceId(String placeId) {
        this.placeId = placeId;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public double getLat() {
        return lat;
    }

    public void setLat(double lat) {
        this.lat = lat;
    }

    public double getLng() {
        return lng;
    }

    public void setLng(double lng) {
        this.lng = lng;
    }
}