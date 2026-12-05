
package com.example.syallabizgemini;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Locale;

public final class JobStored {

    //temp storage across activities
    private static final ArrayList<JobListing> savedJobs = new ArrayList<>();

    private JobStored(){}

    private static boolean sameJob(JobListing a,JobListing b){
        if(a == null || b == null){
            return false;
        }
        if(a.id != null && b.id != null && !a.id.isEmpty() && !b.id.isEmpty()){
            return a.id.equals(b.id);
        }

        return String.valueOf(a.title).equalsIgnoreCase(String.valueOf(b.title)) && String.valueOf(a.company).equalsIgnoreCase(String.valueOf(b.company));
    }

    public static boolean savejob(
            Context context, JobListing job) {

        if (job == null || isJobSaved(context, job)) {
            return false;
        }

        savedJobs.add(job);
        return true;
    }


    //get all saved job
    public static ArrayList<JobListing> getSavedJobs(Context context){
        return new ArrayList<>(savedJobs);
    }

    //chck whether a job is saved or not
    public static boolean isJobSaved(Context context,JobListing job){
        for(JobListing saved : savedJobs){
            if(sameJob(saved,job)) {
                return true;
            }
        }

        return false;
    }

    //unsave a job
    public static boolean unsaveJob(Context context,JobListing job){
        for(int i=0;i<savedJobs.size();i++){
            if(sameJob(savedJobs.get(i),job)){
                savedJobs.remove(i);
                return true;
            }
        }
        return false;
    }

    //clear all saved job
    public static void clearSavedJobs(Context context){
        savedJobs.clear();
    }

    public static void clearSavedJobs(){
        savedJobs.clear();
    }

}