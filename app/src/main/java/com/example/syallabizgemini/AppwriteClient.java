package com.example.syallabizgemini;

import android.content.Context;
import io.appwrite.Client;

public class AppwriteClient {

    private static Client client;

    public static synchronized Client getClient(Context context) {
        if (client == null) {
            client = new Client(context.getApplicationContext())
                    .setEndpoint("https://sgp.cloud.appwrite.io/v1")
                    .setProject("6b098eee00252dde03ef");
        }

        return client;
    }
}