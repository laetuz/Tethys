package id.neotica.tethys.legacy;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;

final class HoloMarketLauncher {
    static final String ACTION_OPEN_MY_APPS = "id.neotica.holomarket.action.OPEN_MY_APPS";
    static final String EXTRA_PACKAGE = "package";

    private HoloMarketLauncher() {
    }

    static boolean openMyApps(Context context) {
        Intent intent = new Intent(ACTION_OPEN_MY_APPS);
        intent.putExtra(EXTRA_PACKAGE, context.getPackageName());
        if (!(context instanceof Activity)) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }
        try {
            context.startActivity(intent);
            return true;
        } catch (ActivityNotFoundException e) {
            return false;
        }
    }
}
