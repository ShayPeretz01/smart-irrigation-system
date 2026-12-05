package com.example.water_system;

import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.Button;

import com.google.gson.Gson;

import java.util.List;

/**
 * Graph – history chart of one parameter of one plant.
 *
 * Receives the extras "graphA" / "graphB" / "graphC" (row index of the parameter, or -1),
 * builds a small HTML page that uses Chart.js and renders it in a WebView.
 * "מחק היסטוריה" (delete history) clears the series, keeping only the latest sample.
 */
public class Graph extends AppCompatActivity {

    String html1 ="<!doctype html>\n" +
            "<html>\n" +
            "\n" +
            "<head>\n" +
            "    <title>Line Chart</title>\n" +
            "    <script src=\"https://cdn.jsdelivr.net/npm/chart.js@2.8.0\"></script>\n" +
            "    <style>\n" +
            "\tcanvas{\n" +
            "\t\t-moz-user-select: none;\n" +
            "\t\t-webkit-user-select: none;\n" +
            "\t\t-ms-user-select: none;\n" +
            "\t}\n" +
            "\n" +
            "\t</style>\n" +
            "</head>\n" +
            "\n" +
            "<body>\n" +
            "<div class=\"chart-container\" style=\"position: relative; height:100vh; width:98vw\">\n" +
            "    <canvas id=\"myChart\" style=\"width:100%; height:100%;\"></canvas>\n" +
            "</div>\n" +
            "<script>\n" +
            "\tvar ctx = document.getElementById('myChart').getContext('2d');\n" +
            "var chart = new Chart(ctx, {\n" +
            "    // The type of chart we want to create\n" +
            "    type: 'line',\n" +
            "\n" +
            "    // The data for our dataset\n" +
            "    data: {\n" +
            "        labels: ['";
    String html3 = "],\n" +
            "        datasets: [{\n" +
            "            label: '";


        String html33="',\n" +
            "            borderColor: 'rgb(255, 99, 132)',\n" +
            "            data: [";
    String html5 = "],\n" +
            "\t\t\tfill: false\n" +
            "        }],\n" +
            "\n" +
            "    },\n" +
            "\n" +
            "    // Configuration options go here\n" +
            "    options: {}\n" +
            "});\n" +
            "\t</script>\n" +
            "</body>\n" +
            "\n" +
            "</html>";

    int which_graph_A=-1,which_graph_B=-1,which_graph_C=-1;
    int which_graph;
    int plant;
    WebView mychart;
    Button delete_history_button;
    static Graph instance;
    String name_of_graph;
    Global_Variables global_variables = com.example.water_system.Global_Variables.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_graph);
        mychart = (WebView) findViewById(R.id.mychart);
        delete_history_button = (Button) findViewById(R.id.delete_history);

        instance = this;
        Intent myIntent = new Intent(getBaseContext(), Service_Background.class);
        startService(myIntent);

        Intent intent = getIntent();
        which_graph_A = intent.getExtras().getInt("graphA");
        which_graph_B = intent.getExtras().getInt("graphB");
        which_graph_C = intent.getExtras().getInt("graphC");

        if (which_graph_A!=-1)
        {
            plant=1;
            which_graph=which_graph_A;
        }
        if (which_graph_B!=-1)
        {
            plant=2;
            which_graph=which_graph_B;
        }
        if (which_graph_C!=-1) {
            plant = 3;
            which_graph = which_graph_C;
        }
        refresh(plant);

        delete_history_button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                delete_history(plant);

            }
        });


        mychart.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                return false;
            }
        });
    }
    public void refresh(int getplant) {
        if (plant==1&&getplant==1) {
            switch (which_graph) {
                case 0:
                    name_of_graph = "לחות אוויר";
                    refresh_graph(global_variables.data_air_humidity_plantA);
                    break;
                case 1:
                    name_of_graph = "לחות קרקע";
                    refresh_graph(global_variables.data_ground_humidity_plantA);
                    break;
                case 2:
                    name_of_graph = "עוצמת אור אינפרא אדום";
                    refresh_graph(global_variables.data_IR_plantA);
                    break;
                case 3:
                    name_of_graph = "טמפרטורה";
                    refresh_graph(global_variables.data_temp_plantA);
                    break;
                case 4:
                    name_of_graph = "עוצמת קרינת UV";
                    refresh_graph(global_variables.data_UV_plantA);
                    break;
                case 5:
                    name_of_graph = "עוצמת אור נראה";
                    refresh_graph(global_variables.data_visible_light_plantA);
                    break;
            }
        }
        else if(plant==2&&getplant==2) {
            switch (which_graph) {
                case 0:
                    name_of_graph = "לחות אוויר";
                    refresh_graph(global_variables.data_air_humidity_plantB);
                    break;
                case 1:
                    name_of_graph = "לחות קרקע";
                    refresh_graph(global_variables.data_ground_humidity_plantB);
                    break;
                case 2:
                    name_of_graph = "עוצמת אור אינפרא אדום";
                    refresh_graph(global_variables.data_IR_plantB);
                    break;
                case 3:
                    name_of_graph = "טמפרטורה";
                    refresh_graph(global_variables.data_temp_plantB);
                    break;
                case 4:
                    name_of_graph = "עוצמת קרינת UV";
                    refresh_graph(global_variables.data_UV_plantB);
                    break;
                case 5:
                    name_of_graph = "עוצמת אור נראה";
                    refresh_graph(global_variables.data_visible_light_plantB);
                    break;
            }
        }
        else if(plant==3&&getplant==3) {
            switch (which_graph) {
                case 0:
                    name_of_graph = "לחות אוויר";
                    refresh_graph(global_variables.data_air_humidity_plantC);
                    break;
                case 1:
                    name_of_graph = "לחות קרקע";
                    refresh_graph(global_variables.data_ground_humidity_plantC);
                    break;
                case 2:
                    name_of_graph = "עוצמת אור אינפרא אדום";
                    refresh_graph(global_variables.data_IR_plantC);
                    break;
                case 3:
                    name_of_graph = "טמפרטורה";
                    refresh_graph(global_variables.data_temp_plantC);
                    break;
                case 4:
                    name_of_graph = "עוצמת קרינת UV";
                    refresh_graph(global_variables.data_UV_plantC);
                    break;
                case 5:
                    name_of_graph = "עוצמת אור נראה";
                    refresh_graph(global_variables.data_visible_light_plantC);
                    break;
            }
        }
    }
    public void refresh_graph(List<Measure> M)
    {
    if(M.size()>0) {
        String y = "";
        String x = "";
        for (int i = 0; i < M.size() - 1; i++) {
            x = x + M.get(i).getTime() + "', '";
            y = y + M.get(i).getValue() + ", ";
        }
        x = x + M.get(M.size() - 1).getTime() + "'";
        y = y + M.get(M.size() - 1).getValue();

        String html = html1 + x + html3+name_of_graph+html33 + y + html5;
        mychart.getSettings().setJavaScriptEnabled(true);
        mychart.getSettings().setCacheMode(WebSettings.LOAD_DEFAULT);
        mychart.getSettings().setDomStorageEnabled(true);
        mychart.getSettings().setLoadWithOverviewMode(true);

        mychart.loadData(html, "text/html", "UTF-8");
    }
    }

    public void delete_history(int plant)
    {
        SharedPreferences sharedPrefs;
        SharedPreferences.Editor editor;
        sharedPrefs = PreferenceManager.getDefaultSharedPreferences(Graph.this);
        editor = sharedPrefs.edit();
        Gson gson = new Gson();
        String json;
        Measure last_one;
        if (plant==1) {
            switch (which_graph) {
                case 0:
                    if (global_variables.data_air_humidity_plantA.isEmpty()) break;   // nothing to delete
                    last_one = global_variables.data_air_humidity_plantA.get(global_variables.data_air_humidity_plantA.size() - 1);
                    global_variables.data_air_humidity_plantA.clear();
                    global_variables.data_air_humidity_plantA.add(last_one);
                    json = gson.toJson(global_variables.data_air_humidity_plantA);
                    editor.putString("data_air_humidity_plantA", json);
                    editor.apply();
                    break;
                case 1:
                    if (global_variables.data_ground_humidity_plantA.isEmpty()) break;   // nothing to delete
                    last_one = global_variables.data_ground_humidity_plantA.get(global_variables.data_ground_humidity_plantA.size() - 1);
                    global_variables.data_ground_humidity_plantA.clear();
                    global_variables.data_ground_humidity_plantA.add(last_one);
                    json = gson.toJson(global_variables.data_ground_humidity_plantA);
                    editor.putString("data_ground_humidity_plantA", json);
                    editor.apply();
                    break;
                case 2:
                    if (global_variables.data_IR_plantA.isEmpty()) break;   // nothing to delete
                    last_one = global_variables.data_IR_plantA.get(global_variables.data_IR_plantA.size() - 1);
                    global_variables.data_IR_plantA.clear();
                    global_variables.data_IR_plantA.add(last_one);
                    json = gson.toJson(global_variables.data_IR_plantA);
                    editor.putString("data_IR_plantA", json);
                    editor.apply();
                    break;
                case 3:
                    if (global_variables.data_temp_plantA.isEmpty()) break;   // nothing to delete
                    last_one = global_variables.data_temp_plantA.get(global_variables.data_temp_plantA.size() - 1);
                    global_variables.data_temp_plantA.clear();
                    global_variables.data_temp_plantA.add(last_one);
                    json = gson.toJson(global_variables.data_temp_plantA);
                    editor.putString("data_temp_plantA", json);
                    editor.apply();
                    break;
                case 4:
                    if (global_variables.data_UV_plantA.isEmpty()) break;   // nothing to delete
                    last_one = global_variables.data_UV_plantA.get(global_variables.data_UV_plantA.size() - 1);
                    global_variables.data_UV_plantA.clear();
                    global_variables.data_UV_plantA.add(last_one);
                    json = gson.toJson(global_variables.data_UV_plantA);
                    editor.putString("data_UV_plantA", json);
                    editor.apply();
                    break;
                case 5:
                    if (global_variables.data_visible_light_plantA.isEmpty()) break;   // nothing to delete
                    last_one = global_variables.data_visible_light_plantA.get(global_variables.data_visible_light_plantA.size() - 1);
                    global_variables.data_visible_light_plantA.clear();
                    global_variables.data_visible_light_plantA.add(last_one);
                    json = gson.toJson(global_variables.data_visible_light_plantA);
                    editor.putString("data_visible_light_plantA", json);
                    editor.apply();
                    break;
            }
        }
        else if(plant==2)
        {
            switch (which_graph) {
                case 0:
                    if (global_variables.data_air_humidity_plantB.isEmpty()) break;   // nothing to delete
                    last_one = global_variables.data_air_humidity_plantB.get(global_variables.data_air_humidity_plantB.size() - 1);
                    global_variables.data_air_humidity_plantB.clear();
                    global_variables.data_air_humidity_plantB.add(last_one);
                    json = gson.toJson(global_variables.data_air_humidity_plantB);
                    editor.putString("data_air_humidity_plantB", json);
                    editor.apply();
                    break;
                case 1:
                    if (global_variables.data_ground_humidity_plantB.isEmpty()) break;   // nothing to delete
                    last_one = global_variables.data_ground_humidity_plantB.get(global_variables.data_ground_humidity_plantB.size() - 1);
                    global_variables.data_ground_humidity_plantB.clear();
                    global_variables.data_ground_humidity_plantB.add(last_one);
                    json = gson.toJson(global_variables.data_ground_humidity_plantB);
                    editor.putString("data_ground_humidity_plantB", json);
                    editor.apply();
                    break;
                case 2:
                    if (global_variables.data_IR_plantB.isEmpty()) break;   // nothing to delete
                    last_one = global_variables.data_IR_plantB.get(global_variables.data_IR_plantB.size() - 1);
                    global_variables.data_IR_plantB.clear();
                    global_variables.data_IR_plantB.add(last_one);
                    json = gson.toJson(global_variables.data_IR_plantB);
                    editor.putString("data_IR_plantB", json);
                    editor.apply();
                    break;
                case 3:
                    if (global_variables.data_temp_plantB.isEmpty()) break;   // nothing to delete
                    last_one = global_variables.data_temp_plantB.get(global_variables.data_temp_plantB.size() - 1);
                    global_variables.data_temp_plantB.clear();
                    global_variables.data_temp_plantB.add(last_one);
                    json = gson.toJson(global_variables.data_temp_plantB);
                    editor.putString("data_temp_plantB", json);
                    editor.apply();
                    break;
                case 4:
                    if (global_variables.data_UV_plantB.isEmpty()) break;   // nothing to delete
                    last_one = global_variables.data_UV_plantB.get(global_variables.data_UV_plantB.size() - 1);
                    global_variables.data_UV_plantB.clear();
                    global_variables.data_UV_plantB.add(last_one);
                    json = gson.toJson(global_variables.data_UV_plantB);
                    editor.putString("data_UV_plantB", json);
                    editor.apply();
                    break;
                case 5:
                    if (global_variables.data_visible_light_plantB.isEmpty()) break;   // nothing to delete
                    last_one = global_variables.data_visible_light_plantB.get(global_variables.data_visible_light_plantB.size() - 1);
                    global_variables.data_visible_light_plantB.clear();
                    global_variables.data_visible_light_plantB.add(last_one);
                    json = gson.toJson(global_variables.data_visible_light_plantB);
                    editor.putString("data_visible_light_plantB", json);
                    editor.apply();
                    break;
            }
        }
        else
        {
            switch (which_graph) {
                case 0:
                    if (global_variables.data_air_humidity_plantC.isEmpty()) break;   // nothing to delete
                    last_one = global_variables.data_air_humidity_plantC.get(global_variables.data_air_humidity_plantC.size() - 1);
                    global_variables.data_air_humidity_plantC.clear();
                    global_variables.data_air_humidity_plantC.add(last_one);
                    json = gson.toJson(global_variables.data_air_humidity_plantC);
                    editor.putString("data_air_humidity_plantC", json);
                    editor.apply();
                    break;
                case 1:
                    if (global_variables.data_ground_humidity_plantC.isEmpty()) break;   // nothing to delete
                    last_one = global_variables.data_ground_humidity_plantC.get(global_variables.data_ground_humidity_plantC.size() - 1);
                    global_variables.data_ground_humidity_plantC.clear();
                    global_variables.data_ground_humidity_plantC.add(last_one);
                    json = gson.toJson(global_variables.data_ground_humidity_plantC);
                    editor.putString("data_ground_humidity_plantC", json);
                    editor.apply();
                    break;
                case 2:
                    if (global_variables.data_IR_plantC.isEmpty()) break;   // nothing to delete
                    last_one = global_variables.data_IR_plantC.get(global_variables.data_IR_plantC.size() - 1);
                    global_variables.data_IR_plantC.clear();
                    global_variables.data_IR_plantC.add(last_one);
                    json = gson.toJson(global_variables.data_IR_plantC);
                    editor.putString("data_IR_plantC", json);
                    editor.apply();
                    break;
                case 3:
                    if (global_variables.data_temp_plantC.isEmpty()) break;   // nothing to delete
                    last_one = global_variables.data_temp_plantC.get(global_variables.data_temp_plantC.size() - 1);
                    global_variables.data_temp_plantC.clear();
                    global_variables.data_temp_plantC.add(last_one);
                    json = gson.toJson(global_variables.data_temp_plantC);
                    editor.putString("data_temp_plantC", json);
                    editor.apply();
                    break;
                case 4:
                    if (global_variables.data_UV_plantC.isEmpty()) break;   // nothing to delete
                    last_one = global_variables.data_UV_plantC.get(global_variables.data_UV_plantC.size() - 1);
                    global_variables.data_UV_plantC.clear();
                    global_variables.data_UV_plantC.add(last_one);
                    json = gson.toJson(global_variables.data_UV_plantC);
                    editor.putString("data_UV_plantC", json);
                    editor.apply();
                    break;
                case 5:
                    if (global_variables.data_visible_light_plantC.isEmpty()) break;   // nothing to delete
                    last_one = global_variables.data_visible_light_plantC.get(global_variables.data_visible_light_plantC.size() - 1);
                    global_variables.data_visible_light_plantC.clear();
                    global_variables.data_visible_light_plantC.add(last_one);
                    json = gson.toJson(global_variables.data_visible_light_plantC);
                    editor.putString("data_visible_light_plantC", json);
                    editor.apply();
                    break;
            }
        }
        refresh(plant);
    }

}