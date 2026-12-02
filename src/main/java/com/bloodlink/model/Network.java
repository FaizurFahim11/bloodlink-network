package com.bloodlink.model;

/** A regional network (e.g. a city) that groups collaborating enterprises. */
public class Network extends Entity {

    private String name;
    private String city;

    public Network() {
    }

    public Network(String name, String city) {
        this.name = name;
        this.city = city;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    @Override
    public String toString() {
        return name;
    }
}
