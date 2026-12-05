package com.example.water_system;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Arrays;

/**
 * PlantA – live dashboard of plant A.
 *
 * Shows the latest readings of the plant's sensor pod plus its irrigation state;
 * tapping a reading opens {@link Graph} with that parameter's history, and the gear
 * button opens {@link Settings}. The switch enables/disables the plant ("active");
 * it is locked off while the pod is physically unplugged (bit 0 of
 * /physical_connections is 0). PlantB and PlantC are identical apart from the plant index.
 *
 * The UI is in Hebrew. Row labels, top to bottom: air humidity, soil moisture,
 * infrared light, temperature, UV, visible light, irrigation.
 */
public class PlantA extends AppCompatActivity {

    ImageButton imageButton_settings;

    Switch switch_active;
    ListView listview_data;
    ListView listview_title;
    int physical_connections;

    Global_Variables global_variables = com.example.water_system.Global_Variables.getInstance();

    // Row labels (Hebrew UI): air humidity, soil moisture, infrared light, temperature, UV, visible light, irrigation

    String[] v ={"לחות אוויר:","לחות קרקע:","עוצמת אור אינפרא אדום:","טמפרטורה:","עוצמת קרינת UV:","עוצמת אור נראה:","השקיה:"};


    FirebaseDatabase database = FirebaseDatabase.getInstance();
    DatabaseReference ref_physical_connections = database.getReference("physical_connections");
    DatabaseReference ref_active_plant_by_calculations = database.getReference("active_plant_by_calculations");

    static PlantA instance;
    ArrayList<String> lst = new ArrayList<String>(Arrays.asList(v));
    ArrayAdapter adapter;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_plant_a);

        instance = this;
        Intent myIntent = new Intent(getBaseContext(), Service_Background.class);
        startService(myIntent);


        adapter = new ArrayAdapter<String>(this,R.layout.activity_listview, lst);

        switch_active = (Switch) findViewById(R.id.switch_active);
        listview_data = (ListView) findViewById(R.id.listview_data);

        ArrayAdapter adapter_title = new ArrayAdapter<String>(this,R.layout.activity_listview1, v);
        listview_title = (ListView) findViewById(R.id.listview_title);
        listview_title.setAdapter(adapter_title);

        imageButton_settings = (ImageButton) findViewById(R.id.imageButton_settings);

        imageButton_settings.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent myIntent = new Intent(v.getContext(), Settings.class);
                myIntent.putExtra("Plant_number", "1");
                startActivityForResult(myIntent, 0);
            }
        });

        ref_physical_connections.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String value = snapshot.getValue(String.class);
                if (value == null) return;
                physical_connections = Integer.parseInt(value);
                if (physical_connections%2==0)
                {
                    switch_active.setChecked(false);
                    switch_active.setClickable(false);
                    switch_active.setText("לא מחובר פיזית");
                }
                else {
                    switch_active.setClickable(true);
                    switch_active.setChecked(true);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

            }
        });

        switch_active.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                if (switch_active.isChecked())
                {
                    global_variables.setActive_plant1(1);
                    ref_active_plant_by_calculations.setValue(String.valueOf(global_variables.active_total()));
                    switch_active.setText("פעיל");
                }
                else {
                    global_variables.setActive_plant1(0);
                    ref_active_plant_by_calculations.setValue(String.valueOf(global_variables.active_total()));
                    switch_active.setText("לא פעיל");
                }
            }

        });

        listview_title.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                if (position > 5) return;   // the irrigation row (index 6) has no history graph
                Intent myIntent = new Intent(PlantA.this, Graph.class);
                myIntent.putExtra("graphA",position);
                myIntent.putExtra("graphB",-1);
                myIntent.putExtra("graphC",-1);
                startActivityForResult(myIntent, 0);
            }
        });

        update_list_PlantA();
    }
    public void update_list_PlantA() {
        if (adapter != null && global_variables.plantA!=null) {
            adapter.clear();
            adapter.addAll(combine_string(global_variables.plantA.to_listview()));
            adapter.notifyDataSetChanged();
            listview_data.setAdapter(adapter);
        }
    }

    public String[] combine_string(String[] A) {
        String[] irrigation_string=new String[1];
        if(global_variables.getIrrigation_plant1()==1)
            irrigation_string[0]= "ON";
        else
            irrigation_string[0]= "OFF";
        int aLen = A.length;
        int bLen = 1;
        String[] C= new String[aLen+bLen];
        System.arraycopy(A, 0, C, 0, aLen);
        System.arraycopy(irrigation_string, 0, C, aLen, bLen);
        return C;
    }

}