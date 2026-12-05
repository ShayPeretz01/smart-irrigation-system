package com.example.water_system;

import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.IBinder;
import android.preference.PreferenceManager;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;



/**
 * Service_Background – keeps the app connected to Firebase.
 *
 *  - Listens to /PlantA, /PlantB, /PlantC and refreshes any open screen.
 *  - Runs the closed-loop control in automatic mode: when the measured soil moisture
 *    is below the user's setpoint, the plant's bit is set in /Irrigation_commands.
 *  - Appends readings to the history series (at most one sample per plant every ~2 s,
 *    at most MAX_HISTORY_SAMPLES per series) and persists them as JSON (Gson) in
 *    SharedPreferences.
 */
public class Service_Background extends Service {
    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }


    FirebaseDatabase database = FirebaseDatabase.getInstance();
    //Plant A
    DatabaseReference ref_ground_humidity_selection_PlantA = database.getReference("App_variables/PlantA/Ground_humidity_selection");
    DatabaseReference ref_PlantA = database.getReference("PlantA");

    int progress_seekbar_ground_humidity_plantA;
    double realtime_ground_humidity_plantA;

    //Plant B
    DatabaseReference ref_ground_humidity_selection_PlantB = database.getReference("App_variables/PlantB/Ground_humidity_selection");
    DatabaseReference ref_PlantB = database.getReference("PlantB");

    int progress_seekbar_ground_humidity_plantB;
    double realtime_ground_humidity_plantB;

    //Plant C
    DatabaseReference ref_ground_humidity_selection_PlantC = database.getReference("App_variables/PlantC/Ground_humidity_selection");
    DatabaseReference ref_PlantC = database.getReference("PlantC");

    int progress_seekbar_ground_humidity_plantC;
    double realtime_ground_humidity_plantC;

    DatabaseReference ref_Irrigation_commands = database.getReference("Irrigation_commands");
    DatabaseReference ref_physical_connections = database.getReference("physical_connections");

    SharedPreferences sharedPrefs;
    // Last time a history sample was stored, per plant (samples are throttled to one per ~2 s)
    java.util.Date time_now_check_plantA, time_now_check_plantB, time_now_check_plantC;

    // Upper bound on stored samples per series, so SharedPreferences cannot grow without limit
    static final int MAX_HISTORY_SAMPLES = 500;

    Global_Variables global_variables = com.example.water_system.Global_Variables.getInstance();



    SharedPreferences.Editor editor;
    Gson gson = new Gson();
    Gson gson1 = new Gson();


     @Override
    public void onCreate() {
        super.onCreate();
        time_now_check_plantA = time_now_check_plantB = time_now_check_plantC = Calendar.getInstance().getTime();

        sharedPrefs = PreferenceManager.getDefaultSharedPreferences(Service_Background.this);
        editor = sharedPrefs.edit();

        get_historydata();
        plantA_Activities();
        plantB_Activities();
        plantC_Activities();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return super.onStartCommand(intent, flags, startId);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
    }


    public void plantA_Activities()
    {

        ref_ground_humidity_selection_PlantA.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String value = snapshot.getValue(String.class);
                if (value == null) return;
                progress_seekbar_ground_humidity_plantA = Integer.parseInt(value);
                update_irrigation(1);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });

        ref_PlantA.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Plant plant = snapshot.getValue(Plant.class);
                if (plant == null) return;
                global_variables.plantA = plant;
                realtime_ground_humidity_plantA = Double.parseDouble(global_variables.plantA.getGround_humidity_percent());
                update_irrigation(1);

                PlantA activity = PlantA.instance;

                if (activity != null) {
                    activity.update_list_PlantA();
                }

                if (Calendar.getInstance().getTime().getTime()-time_now_check_plantA.getTime()>2000)
                {
                    make_graph(1);
                    time_now_check_plantA = Calendar.getInstance().getTime();
                }

            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });

        }

    public void plantB_Activities()
    {

        ref_ground_humidity_selection_PlantB.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String value = snapshot.getValue(String.class);
                if (value == null) return;
                progress_seekbar_ground_humidity_plantB = Integer.parseInt(value);
                update_irrigation(2);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });

        ref_PlantB.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Plant plant = snapshot.getValue(Plant.class);
                if (plant == null) return;
                global_variables.plantB = plant;
                realtime_ground_humidity_plantB = Double.parseDouble(global_variables.plantB.getGround_humidity_percent());
                update_irrigation(2);

                PlantB activity = PlantB.instance;

                if (activity != null) {
                    activity.update_list_PlantB();
                }

                if (Calendar.getInstance().getTime().getTime()-time_now_check_plantB.getTime()>2000)
                {
                    make_graph(2);
                    time_now_check_plantB = Calendar.getInstance().getTime();
                }

            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });

    }
    public void plantC_Activities()
    {

        ref_ground_humidity_selection_PlantC.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String value = snapshot.getValue(String.class);
                if (value == null) return;
                progress_seekbar_ground_humidity_plantC = Integer.parseInt(value);
                update_irrigation(3);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });

        ref_PlantC.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Plant plant = snapshot.getValue(Plant.class);
                if (plant == null) return;
                global_variables.plantC = plant;
                realtime_ground_humidity_plantC = Double.parseDouble(global_variables.plantC.getGround_humidity_percent());
                update_irrigation(3);

                PlantC activity = PlantC.instance;

                if (activity != null) {
                    activity.update_list_PlantC();
                }

                if (Calendar.getInstance().getTime().getTime()-time_now_check_plantC.getTime()>2000)
                {
                    make_graph(3);
                    time_now_check_plantC = Calendar.getInstance().getTime();
                }

            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });

    }


    /**
     * Closed-loop irrigation decision for one plant (automatic mode only):
     * water while the measured soil moisture is below the setpoint.
     *
     * @param plant 1 = A, 2 = B, 3 = C
     */
    public void update_irrigation(int plant)
    {
        Settings activity_settings = Settings.instance;
        //Plant A
        if (plant==1&&global_variables.auto_irrigation_plantA)
        {
            if(realtime_ground_humidity_plantA<progress_seekbar_ground_humidity_plantA)
            {
                global_variables.setIrrigation_plant1(1);
                ref_Irrigation_commands.setValue(String.valueOf(global_variables.getIrrigation_total()));

                if (activity_settings != null && "1".equals(activity_settings.plant_number)) {
                    activity_settings.change_text_irrigation_status(true);
                }
            }
            else
            {
                global_variables.setIrrigation_plant1(0);
                ref_Irrigation_commands.setValue(String.valueOf(global_variables.getIrrigation_total()));

                if (activity_settings != null && "1".equals(activity_settings.plant_number)) {
                    activity_settings.change_text_irrigation_status(false);
                }
            }
            PlantA activity = PlantA.instance;

            if (activity != null) {
                activity.update_list_PlantA();
            }
        }
        //Plant B
        if(plant==2&&global_variables.auto_irrigation_plantB)
        {
            if(realtime_ground_humidity_plantB<progress_seekbar_ground_humidity_plantB)
            {
                global_variables.setIrrigation_plant2(1);
                ref_Irrigation_commands.setValue(String.valueOf(global_variables.getIrrigation_total()));

                if (activity_settings != null && "2".equals(activity_settings.plant_number)) {
                    activity_settings.change_text_irrigation_status(true);
                }
            }
            else
            {
                global_variables.setIrrigation_plant2(0);
                ref_Irrigation_commands.setValue(String.valueOf(global_variables.getIrrigation_total()));

                if (activity_settings != null && "2".equals(activity_settings.plant_number)) {
                    activity_settings.change_text_irrigation_status(false);
                }
            }
            PlantB activity = PlantB.instance;

            if (activity != null) {
                activity.update_list_PlantB();
            }
        }
        //Plant C
        if (plant==3&&global_variables.auto_irrigation_plantC)
        {
            if(realtime_ground_humidity_plantC<progress_seekbar_ground_humidity_plantC)
            {
                global_variables.setIrrigation_plant3(1);
                ref_Irrigation_commands.setValue(String.valueOf(global_variables.getIrrigation_total()));

                if (activity_settings != null && "3".equals(activity_settings.plant_number)) {
                    activity_settings.change_text_irrigation_status(true);
                }
            }
            else
            {
                global_variables.setIrrigation_plant3(0);
                ref_Irrigation_commands.setValue(String.valueOf(global_variables.getIrrigation_total()));

                if (activity_settings != null && "3".equals(activity_settings.plant_number)) {
                    activity_settings.change_text_irrigation_status(false);
                }
            }
            PlantC activity = PlantC.instance;

            if (activity != null) {
                activity.update_list_PlantC();
            }
        }
    }

    /** Restores all history series from SharedPreferences. */
    public void get_historydata()
    {
        String json;
        //Plant A
        //data_ground_humidity_plantA
            json = sharedPrefs.getString("data_ground_humidity_plantA", "");
            Type type = new TypeToken<List<Measure>>() {}.getType();
            List<Measure> arrayList = gson.fromJson(json, type);
            if (arrayList!=null) {
                global_variables.data_ground_humidity_plantA = new ArrayList<Measure>(arrayList);
            }
            //data_air_humidity_plantA
            json = sharedPrefs.getString("data_air_humidity_plantA", "");
            Type type1 = new TypeToken<List<Measure>>() {}.getType();
            List<Measure> arrayList1 = gson1.fromJson(json, type1);
            if (arrayList1!=null) {
                global_variables.data_air_humidity_plantA = new ArrayList<Measure>(arrayList1);
            }
            //data_IR_plantA
            json = sharedPrefs.getString("data_IR_plantA", "");
            List<Measure> arrayList2 = gson.fromJson(json, type);
            if (arrayList2!=null) {
                global_variables.data_IR_plantA = new ArrayList<Measure>(arrayList2);
            }
            //data_temp_plantA
            json = sharedPrefs.getString("data_temp_plantA", "");
            type = new TypeToken<List<Measure>>() {}.getType();
            arrayList = gson.fromJson(json, type);
            if (arrayList!=null) {
                global_variables.data_temp_plantA = new ArrayList<Measure>(arrayList);
                arrayList.clear();
            }
            //data_UV_plantA
            json = sharedPrefs.getString("data_UV_plantA", "");
            type = new TypeToken<List<Measure>>() {}.getType();
            arrayList = gson.fromJson(json, type);
            if (arrayList!=null) {
                global_variables.data_UV_plantA = new ArrayList<Measure>(arrayList);
                arrayList.clear();
            }
            //data_visible_light_plantA
            json = sharedPrefs.getString("data_visible_light_plantA", "");
            type = new TypeToken<List<Measure>>() {}.getType();
            arrayList = gson.fromJson(json, type);
            if (arrayList!=null) {
                global_variables.data_visible_light_plantA = new ArrayList<Measure>(arrayList);
                arrayList.clear();
            }
        //Plant B
        //data_ground_humidity_plantB
            json = sharedPrefs.getString("data_ground_humidity_plantB", "");
            type = new TypeToken<List<Measure>>() {}.getType();
            arrayList = gson.fromJson(json, type);
            if (arrayList!=null) {
                global_variables.data_ground_humidity_plantB = new ArrayList<Measure>(arrayList);
            }
            //data_air_humidity_plantB
            json = sharedPrefs.getString("data_air_humidity_plantB", "");
            type1 = new TypeToken<List<Measure>>() {}.getType();
            arrayList1 = gson1.fromJson(json, type1);
            if (arrayList1!=null) {
                global_variables.data_air_humidity_plantB = new ArrayList<Measure>(arrayList1);
            }
            //data_IR_plantB
            json = sharedPrefs.getString("data_IR_plantB", "");
            arrayList2 = gson.fromJson(json, type);
            if (arrayList2!=null) {
                global_variables.data_IR_plantB = new ArrayList<Measure>(arrayList2);
            }
            //data_temp_plantB
            json = sharedPrefs.getString("data_temp_plantB", "");
            type = new TypeToken<List<Measure>>() {}.getType();
            arrayList = gson.fromJson(json, type);
            if (arrayList!=null) {
                global_variables.data_temp_plantB = new ArrayList<Measure>(arrayList);
                arrayList.clear();
            }
            //data_UV_plantB
            json = sharedPrefs.getString("data_UV_plantB", "");
            type = new TypeToken<List<Measure>>() {}.getType();
            arrayList = gson.fromJson(json, type);
            if (arrayList!=null) {
                global_variables.data_UV_plantB = new ArrayList<Measure>(arrayList);
                arrayList.clear();
            }
            //data_visible_light_plantB
            json = sharedPrefs.getString("data_visible_light_plantB", "");
            type = new TypeToken<List<Measure>>() {}.getType();
            arrayList = gson.fromJson(json, type);
            if (arrayList!=null) {
                global_variables.data_visible_light_plantB = new ArrayList<Measure>(arrayList);
                arrayList.clear();
            }
        //Plant C
        //data_ground_humidity_plantC
            json = sharedPrefs.getString("data_ground_humidity_plantC", "");
            type = new TypeToken<List<Measure>>() {}.getType();
            arrayList = gson.fromJson(json, type);
            if (arrayList!=null) {
                global_variables.data_ground_humidity_plantC = new ArrayList<Measure>(arrayList);
            }
            //data_air_humidity_plantC
            json = sharedPrefs.getString("data_air_humidity_plantC", "");
            type1 = new TypeToken<List<Measure>>() {}.getType();
            arrayList1 = gson1.fromJson(json, type1);
            if (arrayList1!=null) {
                global_variables.data_air_humidity_plantC = new ArrayList<Measure>(arrayList1);
            }
            //data_IR_plantC
            json = sharedPrefs.getString("data_IR_plantC", "");
            arrayList2 = gson.fromJson(json, type);
            if (arrayList2!=null) {
                global_variables.data_IR_plantC = new ArrayList<Measure>(arrayList2);
            }
            //data_temp_plantC
            json = sharedPrefs.getString("data_temp_plantC", "");
            type = new TypeToken<List<Measure>>() {}.getType();
            arrayList = gson.fromJson(json, type);
            if (arrayList!=null) {
                global_variables.data_temp_plantC = new ArrayList<Measure>(arrayList);
                arrayList.clear();
            }
            //data_UV_plantC
            json = sharedPrefs.getString("data_UV_plantC", "");
            type = new TypeToken<List<Measure>>() {}.getType();
            arrayList = gson.fromJson(json, type);
            if (arrayList!=null) {
                global_variables.data_UV_plantC = new ArrayList<Measure>(arrayList);
                arrayList.clear();
            }
            //data_visible_light_plantC
            json = sharedPrefs.getString("data_visible_light_plantC", "");
            type = new TypeToken<List<Measure>>() {}.getType();
            arrayList = gson.fromJson(json, type);
            if (arrayList!=null) {
                global_variables.data_visible_light_plantC = new ArrayList<Measure>(arrayList);
                arrayList.clear();
            }
    }


    /** Appends a sample to a history series, dropping the oldest beyond MAX_HISTORY_SAMPLES. */
    private static void add_sample(List<Measure> series, Measure sample)
    {
        series.add(sample);
        while (series.size() > MAX_HISTORY_SAMPLES) {
            series.remove(0);
        }
    }

    /** Stores the latest reading of every parameter of one plant in its history series. */
    public void make_graph(int plant)
    {
        String currentTime = new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date());
        Graph activity_graph = Graph.instance;

        //Plant A
        if(plant==1)
        {

//        //data_ground_humidity_plantA
            add_sample(global_variables.data_ground_humidity_plantA, new Measure(global_variables.plantA.getGround_humidity_percent(),currentTime));

            String json = gson.toJson(global_variables.data_ground_humidity_plantA);
            editor.putString("data_ground_humidity_plantA", json);
            editor.apply();


            //data_air_humidity_plantA
            add_sample(global_variables.data_air_humidity_plantA, new Measure(String.valueOf(global_variables.plantA.getAir_Humidity()),currentTime));

            json = gson.toJson(global_variables.data_air_humidity_plantA);
            editor.putString("data_air_humidity_plantA", json);
            editor.apply();

            //data_IR_plantA
            add_sample(global_variables.data_IR_plantA, new Measure(String.valueOf(global_variables.plantA.getIR()),currentTime));

            json = gson.toJson(global_variables.data_IR_plantA);
            editor.putString("data_IR_plantA", json);
            editor.apply();


            //data_temp_plantA
            add_sample(global_variables.data_temp_plantA, new Measure(String.valueOf(global_variables.plantA.getTemperature()),currentTime));

            json = gson.toJson(global_variables.data_temp_plantA);
            editor.putString("data_temp_plantA", json);
            editor.apply();


            //data_UV_plantA
            add_sample(global_variables.data_UV_plantA, new Measure(String.valueOf(global_variables.plantA.getUV()),currentTime));

            json = gson.toJson(global_variables.data_UV_plantA);
            editor.putString("data_UV_plantA", json);
            editor.apply();


            //data_visible_light_plantA
            add_sample(global_variables.data_visible_light_plantA, new Measure(String.valueOf(global_variables.plantA.getVisible_Light()),currentTime));

            json = gson.toJson(global_variables.data_visible_light_plantA);
            editor.putString("data_visible_light_plantA", json);
            editor.apply();

            if (activity_graph != null)
                activity_graph.refresh(1);
        }
        if(plant==2)
        {
            //Plant B


//        //data_ground_humidity_plantB
            add_sample(global_variables.data_ground_humidity_plantB, new Measure(global_variables.plantB.getGround_humidity_percent(),currentTime));

            String json = gson.toJson(global_variables.data_ground_humidity_plantB);
            editor.putString("data_ground_humidity_plantB", json);
            editor.apply();


            //data_air_humidity_plantB
            add_sample(global_variables.data_air_humidity_plantB, new Measure(String.valueOf(global_variables.plantB.getAir_Humidity()),currentTime));

            json = gson.toJson(global_variables.data_air_humidity_plantB);
            editor.putString("data_air_humidity_plantB", json);
            editor.apply();

            //data_IR_plantB
            add_sample(global_variables.data_IR_plantB, new Measure(String.valueOf(global_variables.plantB.getIR()),currentTime));

            json = gson.toJson(global_variables.data_IR_plantB);
            editor.putString("data_IR_plantB", json);
            editor.apply();


            //data_temp_plantB
            add_sample(global_variables.data_temp_plantB, new Measure(String.valueOf(global_variables.plantB.getTemperature()),currentTime));

            json = gson.toJson(global_variables.data_temp_plantB);
            editor.putString("data_temp_plantB", json);
            editor.apply();


            //data_UV_plantB
            add_sample(global_variables.data_UV_plantB, new Measure(String.valueOf(global_variables.plantB.getUV()),currentTime));

            json = gson.toJson(global_variables.data_UV_plantB);
            editor.putString("data_UV_plantB", json);
            editor.apply();


            //data_visible_light_plantB
            add_sample(global_variables.data_visible_light_plantB, new Measure(String.valueOf(global_variables.plantB.getVisible_Light()),currentTime));

            json = gson.toJson(global_variables.data_visible_light_plantB);
            editor.putString("data_visible_light_plantB", json);
            editor.apply();

            if (activity_graph != null)
                activity_graph.refresh(2);

        }
        if (plant==3)
        {
            //Plant C
//        //data_ground_humidity_plantC
            add_sample(global_variables.data_ground_humidity_plantC, new Measure(global_variables.plantC.getGround_humidity_percent(),currentTime));

            String json = gson.toJson(global_variables.data_ground_humidity_plantC);
            editor.putString("data_ground_humidity_plantC", json);
            editor.apply();


            //data_air_humidity_plantC
            add_sample(global_variables.data_air_humidity_plantC, new Measure(String.valueOf(global_variables.plantC.getAir_Humidity()),currentTime));

            json = gson.toJson(global_variables.data_air_humidity_plantC);
            editor.putString("data_air_humidity_plantC", json);
            editor.apply();

            //data_IR_plantC
            add_sample(global_variables.data_IR_plantC, new Measure(String.valueOf(global_variables.plantC.getIR()),currentTime));

            json = gson.toJson(global_variables.data_IR_plantC);
            editor.putString("data_IR_plantC", json);
            editor.apply();


            //data_temp_plantC
            add_sample(global_variables.data_temp_plantC, new Measure(String.valueOf(global_variables.plantC.getTemperature()),currentTime));

            json = gson.toJson(global_variables.data_temp_plantC);
            editor.putString("data_temp_plantC", json);
            editor.apply();


            //data_UV_plantC
            add_sample(global_variables.data_UV_plantC, new Measure(String.valueOf(global_variables.plantC.getUV()),currentTime));

            json = gson.toJson(global_variables.data_UV_plantC);
            editor.putString("data_UV_plantC", json);
            editor.apply();


            //data_visible_light_plantC
            add_sample(global_variables.data_visible_light_plantC, new Measure(String.valueOf(global_variables.plantC.getVisible_Light()),currentTime));

            json = gson.toJson(global_variables.data_visible_light_plantC);
            editor.putString("data_visible_light_plantC", json);
            editor.apply();

            if (activity_graph != null)
                activity_graph.refresh(3);}


    }
}
