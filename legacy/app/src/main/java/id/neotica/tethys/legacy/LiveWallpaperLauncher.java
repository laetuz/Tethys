package id.neotica.tethys.legacy;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

final class LiveWallpaperLauncher {
    private LiveWallpaperLauncher() {
    }

    static boolean isSupported() {
        return sdkInt() >= 7;
    }

    static boolean open(Context context) {
        int sdk = sdkInt();
        if (sdk >= 16) {
            if (Api16.open(context)) {
                return true;
            }
        }
        if (sdk >= 7) {
            return Api7.openChooser(context);
        }
        return false;
    }

    private static int sdkInt() {
        try {
            return Integer.parseInt(Build.VERSION.SDK);
        } catch (RuntimeException ignored) {
            return 3;
        }
    }

    private static final class Api7 {
        private Api7() {
        }

        static boolean openChooser(Context context) {
            try {
                Intent intent = new Intent(
                        android.app.WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER);
                if (!(context instanceof Activity)) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                }
                context.startActivity(intent);
                return true;
            } catch (ActivityNotFoundException ignored) {
                return false;
            }
        }
    }

    private static final class Api16 {
        private Api16() {
        }

        static boolean open(Context context) {
            try {
                Intent intent = new Intent(
                        android.app.WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER);
                intent.putExtra(android.app.WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                        new ComponentName(context, TethysLegacyWallpaperService.class));
                if (!(context instanceof Activity)) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                }
                context.startActivity(intent);
                return true;
            } catch (ActivityNotFoundException ignored) {
                return false;
            }
        }
    }
}
