package com.example.syallabizgemini;

import android.app.Activity;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.HashSet;

public class HeadcountAPI {

    public interface Callback {
        void onSuccess(JSONObject response);
        void onError(String message);
    }

    // Build a bounded OR query for Headcount's advanced text filters.
    private static String buildOrQuery(List<String> values) {
        StringBuilder query = new StringBuilder();

        for (String value : values) {
            if (value == null) continue;

            String cleaned = value
                    .replace('"', ' ')
                    .replace('\\', ' ')
                    .replace('(', ' ')
                    .replace(')', ' ')
                    .replace('*', ' ')
                    .replace(':', ' ')
                    .replaceAll("\\s+", " ")
                    .trim();

            if (cleaned.isEmpty()) continue;
            String phrase = "\"" + cleaned + "\"";
            String part = query.length() == 0 ? phrase : " OR " + phrase;
            if (query.length() + part.length() > 200) continue;
            query.append(part);
        }
        return query.toString();
    }

    //prepare for background
    public static void search(
            Activity activity,
            String apiKey,
            List<String> jobFields,
            List<String> skills,
            List<String> education,
            List<String> certificates,
            boolean crossMajor,
            Callback callback) {

        new Thread(() -> {

            HttpURLConnection connection = null;

            //create JSON dataset for requirement of processing job search
            try {
                JSONObject request = new JSONObject();
                request.put("country", "MY");

                if (crossMajor) {
                    ArrayList<String> transferable = new ArrayList<>(skills);
                    transferable.addAll(certificates);

                    String skillQuery = buildOrQuery(transferable);
                    if (skillQuery.isEmpty()) {
                        throw new Exception("Please add a Skill or Certificate");
                    }
                    // Find jobs mentioning at least one transferable skill.
                    request.put("description_advanced", skillQuery);
                    request.put("limit", 30);
                } else {
                    String titleQuery = buildOrQuery(jobFields);
                    if (titleQuery.isEmpty()) {
                        throw new Exception("Please add a Job Field");
                    }
                    // Match any user-entered target job title.
                    request.put("title_advanced", titleQuery);
                    request.put("limit", 20);
                }

                JSONArray currentness = new JSONArray();
                currentness.put("current");
                request.put("currentness", currentness);

                // 2. Create HTTP connection
                URL url = new URL(
                        "https://api.headcountlabs.com/v1/jobs/search"
                );
                connection = (HttpURLConnection) url.openConnection();

                // 3. Configure POST request
                connection.setRequestMethod("POST");
                connection.setDoOutput(true);

                connection.setConnectTimeout(10000);
                connection.setReadTimeout(20000);


                String cleanKey = apiKey == null ? "" : apiKey.trim();

                // Reject malformed API keys
                if (cleanKey.isEmpty()
                        || cleanKey.contains(" ")
                        || cleanKey.contains("\n")
                        || cleanKey.contains("\r")) {

                    throw new Exception(
                            "Invalid API Key: remove spaces, logs and newlines"
                    );
                }


                //set api authorization with json header from 127 to 139
                connection.setRequestProperty(
                        "Authorization", "Bearer " + cleanKey
                );

                connection.setRequestProperty(
                        "Content-Type",
                        "application/json"
                );

                connection.setRequestProperty(
                        "Accept",
                        "application/json"
                );


                // 4. Convert JSON to UTF-8 bytes
                byte[] body = request.toString().getBytes(
                        StandardCharsets.UTF_8
                );

                // 5. Send ONE HTTP request
                try (OutputStream output =
                             connection.getOutputStream()) {
                    output.write(body);
                }

                Log.d(
                        "HEADCOUNT_REQUEST",
                        "POST /v1/jobs/search | mode=" + (crossMajor ? "cross" : "normal")
                );

                // 6. Read HTTP response
                int status = connection.getResponseCode();

                Log.d(
                        "HEADCOUNT_RESPONSE",
                        "HTTP " + status
                                + " | Request ID: "
                                + connection.getHeaderField("X-Request-Id")
                );


                InputStream input = status >= 200 && status < 300 ? connection.getInputStream() : connection.getErrorStream();

                StringBuilder responseText = new StringBuilder();

                if (input != null) {
                    try (BufferedReader reader =
                                 new BufferedReader(
                                         new InputStreamReader(
                                                 input,
                                                 StandardCharsets.UTF_8))) {

                        String line;

                        while ((line = reader.readLine()) != null) {
                            responseText.append(line);
                        }
                    }
                }

                if (status != 200) {

                    String code = "unknown";
                    String requestId = "";

                    try {
                        JSONObject error = new JSONObject(
                                responseText.toString()
                        ).optJSONObject("error");

                        if (error != null) {
                            code = error.optString("code", "unknown");
                            requestId = error.optString(
                                    "request_id", ""
                            );
                        }

                    } catch (Exception ignored) {
                    }

                    Log.e(
                            "HEADCOUNT_ERROR",
                            "HTTP " + status
                                    + " | " + code
                                    + " | Request ID: " + requestId
                    );

                    throw new Exception(
                            "HTTP " + status + " (" + code + ")"
                    );
                }

                //receive json response from gemini
                JSONObject response = new JSONObject(
                        responseText.toString()
                );


                //send response back to activity
                activity.runOnUiThread(
                        () -> callback.onSuccess(response)
                );

            } catch (Exception e) {

                String message = e.getMessage();

                activity.runOnUiThread(
                        () -> callback.onError(
                                message == null
                                        ? "Unknown error" : message
                        )
                );

            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }

        }).start();
    }

    // Read Headcount field-state strings
    private static String field(JSONObject object, String name) {

        if (object == null) return "";

        Object raw = object.opt(name);

        if (raw instanceof String) {
            return ((String) raw).trim();
        }

        if (raw instanceof JSONObject) {
            Object value = ((JSONObject) raw).opt("value");

            if (value instanceof String) {
                return ((String) value).trim();
            }
        }

        return "";
    }

    // Only accept real HTTP(S) links
    private static String safeUrl(String value) {

        if (value == null) return "";

        String url = value.trim();

        if (url.startsWith("https://")
                || url.startsWith("http://")) {
            return url;
        }

        return "";
    }

    // Read location information
    private static String location(JSONArray locations) {

        if (locations == null) return "Location not specified";

        for (int i = 0; i < locations.length(); i++) {

            JSONObject entry = locations.optJSONObject(i);
            if (entry == null) continue;

            JSONObject value = entry.optJSONObject("value");
            if (value == null) continue;

            ArrayList<String> parts = new ArrayList<>();

            String city = value.optString("city", "");
            String region = value.optString("region", "");
            String country = value.optString("country", "");

            if (!city.isEmpty()) parts.add(city);
            if (!region.isEmpty()) parts.add(region);
            if (!country.isEmpty()) parts.add(country);

            if (!parts.isEmpty()) {
                return android.text.TextUtils.join(", ", parts);
            }
        }

        return "Location not specified";
    }

    // Convert API returned JSON to JobListing objects
    public static ArrayList<JobListing> parseJobs(
            JSONObject response) {

        ArrayList<JobListing> results = new ArrayList<>();
        HashSet<String> duplicateJobsId = new HashSet<>();

        JSONArray data = response.optJSONArray("data");

        if (data == null) return results;

        for (int i = 0; i < data.length(); i++) {

            JSONObject item = data.optJSONObject(i);

            if (item == null) continue;

            JobListing job = new JobListing();


            job.id = item.optString("job_id", "");
            job.title = field(item, "title");
            job.company = field(item, "employer_name");
            job.description = field(item, "description");
            job.location = location(
                    item.optJSONArray("locations")
            );

            job.source = "Headcount Labs";

            if (job.title.isEmpty()) {
                job.title = "Untitled Job";
            }

            if (job.company.isEmpty()) {
                job.company = "Company not specified";
            }

            // Find an active posting and original URL
            JSONArray postings = item.optJSONArray("postings");

            JSONObject selected = null;

            if (postings != null) {

                // Prefer currently listed postings
                for (int p = 0; p < postings.length(); p++) {

                    JSONObject posting =
                            postings.optJSONObject(p);

                    if (posting == null) continue;

                    String apply = safeUrl(
                            field(posting, "application_url")
                    );

                    String source = safeUrl(
                            field(posting, "posting_url")
                    );

                    if ("listed".equals(
                            posting.optString("posting_status"))
                            && (!apply.isEmpty()
                            || !source.isEmpty())) {

                        selected = posting;
                        break;
                    }
                }

                // Fallback to another available link
                if (selected == null) {
                    for (int p = 0; p < postings.length(); p++) {
                        JSONObject posting =
                                postings.optJSONObject(p);

                        if (posting == null) continue;

                        if (!safeUrl(field(
                                posting, "posting_url")).isEmpty()
                                || !safeUrl(field(
                                posting, "application_url")).isEmpty()) {

                            selected = posting;
                            break;
                        }
                    }
                }
            }

            if (selected != null) {

                job.sourceUrl = safeUrl(
                        field(selected, "posting_url")
                );

                job.applyUrl = safeUrl(
                        field(selected, "application_url")
                );

                if (job.applyUrl.isEmpty()) {
                    job.applyUrl = job.sourceUrl;
                }

                JSONObject attribution =
                        selected.optJSONObject("attribution");

                if (attribution != null
                        && attribution.optBoolean("required", false)) {

                    job.attributionText = attribution.optString(
                            "text", "Job source"
                    );

                    job.attributionUrl = safeUrl(
                            attribution.optString("link", "")
                    );
                }
            }

            String jobId = job.id == null ? "" : job.id.trim();

            if(!jobId.isEmpty()){
                if(!duplicateJobsId.add(jobId)){
                    continue;
                }
            }
            results.add(job);

        }

        return results;
    }
}

