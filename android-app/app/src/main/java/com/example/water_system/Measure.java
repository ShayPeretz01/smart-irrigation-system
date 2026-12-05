package com.example.water_system;

/**
 * Measure – one timestamped sample (value + "HH:mm:ss") of a history graph.
 */
public class Measure {

    private String value;
    private String time;

    public Measure(String value, String time) {
        this.value = value;
        this.time = time;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }
}
