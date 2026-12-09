package com.example.androidexample;

import android.app.Activity;
import android.view.View;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/** Reserve system-bar space on screens that do not already handle edge-to-edge insets. */
final class AppInsets {
    static void apply(Activity activity) {
        View content=activity.findViewById(android.R.id.content);
        int left=content.getPaddingLeft(),top=content.getPaddingTop();
        int right=content.getPaddingRight(),bottom=content.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(content,(view,insets)->{
            var bars=insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            view.setPadding(left+bars.left,top+bars.top,right+bars.right,bottom+bars.bottom);
            return insets;
        });
        ViewCompat.requestApplyInsets(content);
    }
    private AppInsets(){}
}
