
package com.example.syallabizgemini;

import android.app.Activity;
import android.content.Intent;
import android.view.View;

public final class HeaderTest {

    private HeaderTest() {}

    public static void setup(Activity activity) {

        View searchButton = activity.findViewById(R.id.homeSearchButton);

        if (searchButton != null) {

            searchButton.setOnClickListener(v -> {

                if (activity instanceof JobRequirementsPreviewActivity) {
                    return;
                }

                Intent intent = new Intent(
                        activity,
                        JobRequirementsPreviewActivity.class
                );

                intent.addFlags(
                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                );

                activity.startActivity(intent);
            });
        }
    }
}
