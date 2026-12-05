package com.example.syallabizgemini;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
public class RoadmapCache {

    private static final String pref = "roadmap_storage";

    public static String keyFor(Intent intent){
        String id = intent.getStringExtra("job_id");
        String title = intent.getStringExtra("job_title");
        String company = intent.getStringExtra("job_company");
        String identity;

        if(id != null && !id.trim().isEmpty()){
            identity = "id:"+id.trim();
        }else{
            identity = "name:"+(title == null ? "": title.trim())+"|"+(company==null ? "" : company.trim());

        }

        return UUID.nameUUIDFromBytes(identity.getBytes(StandardCharsets.UTF_8)).toString();
    }

    public static void saveRoadmap(Context context,String key,JSONObject roadmap){
        context.getSharedPreferences(pref,Context.MODE_PRIVATE).edit().putString("roadmap_"+key,roadmap.toString()).apply();
    }

    public static JSONObject getRoadmap(Context context,String key){
        SharedPreferences preferences = context.getSharedPreferences(pref,Context.MODE_PRIVATE);
        String savedJson = preferences.getString("roadmap_"+key,null);

        if(savedJson == null){
            return null;
        }

        try{
            return new JSONObject((savedJson));
        }catch (Exception e){
            return null;
        }
    }

    public static void saveProgress(Context context,String jobKey,String sectionKey,boolean completed){
        context.getSharedPreferences(pref,Context.MODE_PRIVATE).edit().putBoolean("progress_"+jobKey+"_"+sectionKey,completed).apply();
    }

    public static  boolean getProgress(Context context,String jobKey,String sectionKey){
        return  context.getSharedPreferences(pref,Context.MODE_PRIVATE).getBoolean("progress_"+jobKey+"_"+sectionKey,false);
    }
}
