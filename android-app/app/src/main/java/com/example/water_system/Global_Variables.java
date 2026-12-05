package com.example.water_system;

import java.util.ArrayList;
import java.util.List;

/**
 * Global_Variables – application-wide singleton shared by all screens and the service.
 *
 * Holds the latest Plant objects, the per-plant "active", irrigation and auto-mode
 * flags, and the history series used by the graphs. active_total() and
 * getIrrigation_total() pack the three per-plant flags into one 3-bit value
 * (A = 1, B = 2, C = 4) – the format the firmware expects.
 */
public class Global_Variables {
    private int active_plant1,active_plant2,active_plant3;
    private int irrigation_plant1,irrigation_plant2,irrigation_plant3;
    private int irrigation_total;


    //Plant A
    public Plant plantA;

    public boolean auto_irrigation_plantA = false;

    public List<Measure> data_air_humidity_plantA = new ArrayList<>();
    public List<Measure> data_ground_humidity_plantA = new ArrayList<>();
    public List<Measure> data_IR_plantA = new ArrayList<>();
    public List<Measure> data_temp_plantA = new ArrayList<>();
    public List<Measure> data_UV_plantA = new ArrayList<>();
    public List<Measure> data_visible_light_plantA = new ArrayList<>();

    //Plant B
    public Plant plantB;

    public boolean auto_irrigation_plantB = false;

    public List<Measure> data_air_humidity_plantB = new ArrayList<>();
    public List<Measure> data_ground_humidity_plantB = new ArrayList<>();
    public List<Measure> data_IR_plantB = new ArrayList<>();
    public List<Measure> data_temp_plantB = new ArrayList<>();
    public List<Measure> data_UV_plantB = new ArrayList<>();
    public List<Measure> data_visible_light_plantB = new ArrayList<>();

    //Plant C
    public Plant plantC;

    public boolean auto_irrigation_plantC = false;

    public List<Measure> data_air_humidity_plantC = new ArrayList<>();
    public List<Measure> data_ground_humidity_plantC = new ArrayList<>();
    public List<Measure> data_IR_plantC = new ArrayList<>();
    public List<Measure> data_temp_plantC = new ArrayList<>();
    public List<Measure> data_UV_plantC = new ArrayList<>();
    public List<Measure> data_visible_light_plantC = new ArrayList<>();


    private static final Global_Variables ourInstance = new Global_Variables();

    public static Global_Variables getInstance() {
        return ourInstance;
    }

    private Global_Variables() {
    }


        public int getActive_plant1 () {
        return active_plant1;
    }

        public void setActive_plant1 ( int active_plant1){
        this.active_plant1 = active_plant1;
    }

        public int getActive_plant2 () {
        return active_plant2;
    }

        public void setActive_plant2 ( int active_plant2){
        this.active_plant2 = active_plant2;
    }

        public int getActive_plant3 () {
        return active_plant3;
    }

        public void setActive_plant3 ( int active_plant3){
        this.active_plant3 = active_plant3;
    }



    public int getIrrigation_plant1() {
        return irrigation_plant1;
    }

    public void setIrrigation_plant1(int irrigation_plant1) {
        this.irrigation_plant1 = irrigation_plant1;
    }

    public int getIrrigation_plant2() {
        return irrigation_plant2;
    }

    public void setIrrigation_plant2(int irrigation_plant2) {
        this.irrigation_plant2 = irrigation_plant2;
    }

    public int getIrrigation_plant3() {
        return irrigation_plant3;
    }


    public void setIrrigation_plant3(int irrigation_plant3) {
        this.irrigation_plant3 = irrigation_plant3;
    }




    public int active_total()
    {
        return this.active_plant1+2*this.active_plant2+4*this.active_plant3;
    }

    public int getIrrigation_total() {
        this.irrigation_total= this.irrigation_plant1+ 2*this.irrigation_plant2 + 4*this.irrigation_plant3;
        return irrigation_total;
    }

    public void setIrrigation_total(int irrigation_total) {
        this.irrigation_total = irrigation_total;
    }
}
