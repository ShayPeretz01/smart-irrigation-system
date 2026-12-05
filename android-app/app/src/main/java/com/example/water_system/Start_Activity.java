package com.example.water_system;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import com.google.firebase.database.ChildEventListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.List;

/**
 * Start_Activity – home screen ("מערכת השקיה חכמה" / Smart Irrigation System).
 *
 * Three buttons open the dashboards of plant A, B and C. Launching the app also
 * starts {@link Service_Background}, which keeps the app in sync with Firebase.
 */
public class Start_Activity extends AppCompatActivity {

    TextView text1;
    Button button_plantA,button_plantB,button_plantC;

    Service_Background service;
    Global_Variables global_variables = com.example.water_system.Global_Variables.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);



        startService(new Intent(this, Service_Background.class));


        text1 = (TextView) findViewById(R.id.text1);
        button_plantA = (Button) findViewById(R.id.button_plantA);
        button_plantB = (Button) findViewById(R.id.button_plantB);
        button_plantC = (Button) findViewById(R.id.button_plantC);

        button_plantA.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent myIntent = new Intent(v.getContext(), PlantA.class);
                startActivityForResult(myIntent, 0);

            }
        });
        button_plantB.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent myIntent = new Intent(v.getContext(), PlantB.class);
                startActivityForResult(myIntent, 0);

            }
        });
        button_plantC.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent myIntent = new Intent(v.getContext(), PlantC.class);
                startActivityForResult(myIntent, 0);

            }
        });



    }
}