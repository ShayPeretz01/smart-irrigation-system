package com.example.water_system;

import android.util.Log;

import java.util.ArrayList;
import java.util.List;

/**
 * Plant – data model of one plant's readings.
 *
 * Field names match the child keys of /PlantA, /PlantB and /PlantC in Firebase, so a
 * DataSnapshot maps directly with snapshot.getValue(Plant.class).
 * Visible_Light == -1 means the plant was not measured; the UI then shows "OFF".
 */
public class Plant {
    private double Air_Humidity, Ground_Humidity, IR,Temperature,UV,Visible_Light;


    public Plant()
    {

    }

    public Plant(double Air_Humidity, double Ground_Humidity, double IR, double Temperature, double UV, double Visible_Light)
    {
        this.Air_Humidity = Air_Humidity;
        this.Ground_Humidity = Ground_Humidity;
        this.IR = IR;
        this.Temperature = Temperature;
        this.UV = UV;
        this.Visible_Light = Visible_Light;
    }

    public double getAir_Humidity() {
        return Air_Humidity;
    }

    public double getGround_Humidity() {
        return Ground_Humidity;
    }

    public double getIR() {
        return IR;
    }

    public double getTemperature() {
        return Temperature;
    }

    public double getUV() {
        return UV;
    }

    public double getVisible_Light() {
        return Visible_Light;
    }

    public String[] to_listview()
    {
        if (this.Visible_Light==-1) {
            String[] total = {"OFF", "OFF", "OFF", "OFF", "OFF", "OFF"};
            return  total;
        }
        else {
            String[] total = {String.valueOf(this.Air_Humidity) + "%", getGround_humidity_percent() + "%",
                    String.valueOf(this.IR), String.valueOf(this.Temperature) + "°C", String.valueOf(this.UV),
                    String.valueOf(this.Visible_Light)};
            return  total;
        }

    }

    /**
     * Converts the raw soil-moisture ADC reading to 0–100 %.
     * Empirical in-system calibration: raw 100 = wet (100 %), raw 160 = dry (0 %),
     * linear in between and clamped.
     */
    public String getGround_humidity_percent()
    {
        double y = this.Ground_Humidity-100;
        double z = 5.0/3.0;
        double a =  100-(y*z);
        if (a>100)
            a=100;
        else if(a<0)
            a=0;
        return (String.valueOf((int)(a)));
    }
    //160 dry
    //100 wet
}
