package com.example.syallabizgemini;

import java.util.ArrayList;

public class JobListing {
    public String id = "";
    public String title = "";
    public String company = "";
    public String location = "";

    public String description = "";

    // Skills returned by Gemini for this particular job
    public ArrayList<String> aiRequiredSkills = new ArrayList<>();

    // Whether Gemini has returned a valid result for this job
    public boolean aiSkillsAnalyzed = false;

    public String applyUrl = "";
    public String sourceUrl = "";

    public String source = "";

    public String attributionText = "";
    public String attributionUrl = "";

}
