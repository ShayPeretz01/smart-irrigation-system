package com.example.water_system;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

/**
 * Settings – irrigation settings of one plant (extra "Plant_number" = "1", "2" or "3").
 *
 *  - SeekBar: target soil moisture in % (the control-loop setpoint), stored at
 *    /App_variables/Plant{A|B|C}/Ground_humidity_selection.
 *  - Auto switch ("פעולה אוטומטית"): enables closed-loop irrigation, implemented in
 *    {@link Service_Background#update_irrigation(int)}.
 *  - Button ("השקה את הצמח" – water the plant): manual irrigation. Sets the plant's bit
 *    in /Irrigation_commands and clears it again after 5 s.
 */
public class Settings extends AppCompatActivity {
    static Settings instance;
    Button button_irrigation;
    Switch auto_switch;
    SeekBar seekbar_ground_humidity;
    TextView textview_seekview;
    int progress_seekbar_ground_humidity;
    FirebaseDatabase database = FirebaseDatabase.getInstance();
    DatabaseReference ref_Irrigation_commands = database.getReference("Irrigation_commands");
    DatabaseReference ref_ground_humidity_selection_plantA = database.getReference("App_variables/PlantA/Ground_humidity_selection");
    DatabaseReference ref_ground_humidity_selection_plantB = database.getReference("App_variables/PlantB/Ground_humidity_selection");
    DatabaseReference ref_ground_humidity_selection_plantC = database.getReference("App_variables/PlantC/Ground_humidity_selection");

    Global_Variables global_variables = com.example.water_system.Global_Variables.getInstance();

    String plant_number;

    TextView irrigation_stutus;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        instance = this;

        plant_number = getIntent().getStringExtra("Plant_number");

        seekbar_ground_humidity = (SeekBar) findViewById(R.id.seekbar_ground_humidity);
        textview_seekview = (TextView) findViewById(R.id.textview_seekview);
        button_irrigation = (Button) findViewById(R.id.irrigation_button);
        irrigation_stutus = (TextView) findViewById(R.id.irrigation_stutus);
        auto_switch = (Switch) findViewById(R.id.auto_switch);

        if (plant_number.equals("1"))
            function_plantA();
        else if (plant_number.equals("2"))
            function_plantB();
        else if (plant_number.equals("3"))
            function_plantC();


    }
    public void change_text_irrigation_status (boolean status)
    {
        if (status)
            irrigation_stutus.setText("הצמח כרגע מושקה");
        else
            irrigation_stutus.setText("הצמח לא מושקה כרגע");
    }

    public void function_plantA()
    {
        auto_switch.setChecked(global_variables.auto_irrigation_plantA);
        auto_switch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (isChecked)
                {
                    global_variables.auto_irrigation_plantA=true;
                }
                else {
                    global_variables.auto_irrigation_plantA = false;
                    global_variables.setIrrigation_plant1(0);
                    ref_Irrigation_commands.setValue(String.valueOf(global_variables.getIrrigation_total()));
                    change_text_irrigation_status(false);
                }
            }
        });

        if (global_variables.getIrrigation_plant1()==1)
            change_text_irrigation_status(true);
        else
            change_text_irrigation_status(false);
        ref_ground_humidity_selection_plantA.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String value = snapshot.getValue(String.class);
                if (value == null) return;
                progress_seekbar_ground_humidity = Integer.parseInt(value);
                seekbar_ground_humidity.setMax(100);
                seekbar_ground_humidity.setProgress(progress_seekbar_ground_humidity);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
        button_irrigation.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                global_variables.setIrrigation_plant1(1);
                change_text_irrigation_status(true);
                ref_Irrigation_commands.setValue(String.valueOf(global_variables.getIrrigation_total()));
                PlantA activity = PlantA.instance;

                if (activity != null) {
                    activity.update_list_PlantA();
                }
                global_variables.setIrrigation_plant1(0);

                Runnable r = new Runnable() {
                    @Override
                    public void run(){
                        ref_Irrigation_commands.setValue(String.valueOf(global_variables.getIrrigation_total()));
                        change_text_irrigation_status(false);
                        PlantA activity = PlantA.instance;

                        if (activity != null) {
                            activity.update_list_PlantA();
                        }
                    }
                };
                Handler h = new Handler();
                h.postDelayed(r, 5000);
            }
        });


        seekbar_ground_humidity.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int val = (progress * (seekBar.getWidth() - 2 * seekBar.getThumbOffset())) / seekBar.getMax();
                textview_seekview.setText(progress+"%");
                textview_seekview.setX(seekBar.getX() +5+ val + seekBar.getThumbOffset() / 2);
                textview_seekview.setY(seekBar.getY()-50);
                ref_ground_humidity_selection_plantA.setValue(String.valueOf(progress));
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {

            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {

            }
        });

    }
    public void function_plantB()
    {
        auto_switch.setChecked(global_variables.auto_irrigation_plantB);
        auto_switch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (isChecked)
                {
                    global_variables.auto_irrigation_plantB=true;
                }
                else {
                    global_variables.auto_irrigation_plantB = false;
                    global_variables.setIrrigation_plant2(0);
                    ref_Irrigation_commands.setValue(String.valueOf(global_variables.getIrrigation_total()));
                    change_text_irrigation_status(false);
                }
            }
        });
        if (global_variables.getIrrigation_plant2()==1)
            change_text_irrigation_status(true);
        else
            change_text_irrigation_status(false);
        ref_ground_humidity_selection_plantB.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String value = snapshot.getValue(String.class);
                if (value == null) return;
                progress_seekbar_ground_humidity = Integer.parseInt(value);
                seekbar_ground_humidity.setMax(100);
                seekbar_ground_humidity.setProgress(progress_seekbar_ground_humidity);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
        button_irrigation.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                global_variables.setIrrigation_plant2(1);
                change_text_irrigation_status(true);
                ref_Irrigation_commands.setValue(String.valueOf(global_variables.getIrrigation_total()));
                PlantB activity = PlantB.instance;

                if (activity != null) {
                    activity.update_list_PlantB();
                }
                global_variables.setIrrigation_plant2(0);

                Runnable r = new Runnable() {
                    @Override
                    public void run(){
                        ref_Irrigation_commands.setValue(String.valueOf(global_variables.getIrrigation_total()));
                        change_text_irrigation_status(false);
                        PlantB activity = PlantB.instance;

                        if (activity != null) {
                            activity.update_list_PlantB();
                        }
                    }
                };
                Handler h = new Handler();
                h.postDelayed(r, 5000);
            }
        });


        seekbar_ground_humidity.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int val = (progress * (seekBar.getWidth() - 2 * seekBar.getThumbOffset())) / seekBar.getMax();
                textview_seekview.setText(progress+"%");
                textview_seekview.setX(seekBar.getX() +5+ val + seekBar.getThumbOffset() / 2);
                textview_seekview.setY(seekBar.getY()-50);
                ref_ground_humidity_selection_plantB.setValue(String.valueOf(progress));
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {

            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {

            }
        });

    }
    public void function_plantC()
    {
        auto_switch.setChecked(global_variables.auto_irrigation_plantC);
        auto_switch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (isChecked)
                {
                    global_variables.auto_irrigation_plantC=true;
                }
                else {
                    global_variables.auto_irrigation_plantC = false;
                    global_variables.setIrrigation_plant3(0);
                    ref_Irrigation_commands.setValue(String.valueOf(global_variables.getIrrigation_total()));
                    change_text_irrigation_status(false);
                }
            }
        });
        if (global_variables.getIrrigation_plant3()==1)
            change_text_irrigation_status(true);
        else
            change_text_irrigation_status(false);
        ref_ground_humidity_selection_plantC.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String value = snapshot.getValue(String.class);
                if (value == null) return;
                progress_seekbar_ground_humidity = Integer.parseInt(value);
                seekbar_ground_humidity.setMax(100);
                seekbar_ground_humidity.setProgress(progress_seekbar_ground_humidity);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });
        button_irrigation.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                global_variables.setIrrigation_plant3(1);
                change_text_irrigation_status(true);
                ref_Irrigation_commands.setValue(String.valueOf(global_variables.getIrrigation_total()));
                PlantC activity = PlantC.instance;

                if (activity != null) {
                    activity.update_list_PlantC();
                }
                global_variables.setIrrigation_plant3(0);

                Runnable r = new Runnable() {
                    @Override
                    public void run(){
                        ref_Irrigation_commands.setValue(String.valueOf(global_variables.getIrrigation_total()));
                        change_text_irrigation_status(false);
                        PlantC activity = PlantC.instance;

                        if (activity != null) {
                            activity.update_list_PlantC();
                        }
                    }
                };
                Handler h = new Handler();
                h.postDelayed(r, 5000);
            }
        });


        seekbar_ground_humidity.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int val = (progress * (seekBar.getWidth() - 2 * seekBar.getThumbOffset())) / seekBar.getMax();
                textview_seekview.setText(progress+"%");
                textview_seekview.setX(seekBar.getX() +5+ val + seekBar.getThumbOffset() / 2);
                textview_seekview.setY(seekBar.getY()-50);
                ref_ground_humidity_selection_plantC.setValue(String.valueOf(progress));
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {

            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {

            }
        });

    }

}