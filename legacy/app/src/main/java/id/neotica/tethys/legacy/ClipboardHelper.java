package id.neotica.tethys.legacy;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Build;

final class ClipboardHelper {
    private ClipboardHelper() {
    }

    static String getText(Context context) {
        if (sdkInt() >= 11) {
            return Api11.getText(context);
        }
        return Legacy.getText(context);
    }

    static void setText(Context context, String text) {
        if (sdkInt() >= 11) {
            Api11.setText(context, text);
        } else {
            Legacy.setText(context, text);
        }
    }

    private static int sdkInt() {
        try {
            return Integer.parseInt(Build.VERSION.SDK);
        } catch (RuntimeException ignored) {
            return 3;
        }
    }

    private static final class Legacy {
        private Legacy() {
        }

        static String getText(Context context) {
            Object service = context.getSystemService(Context.CLIPBOARD_SERVICE);
            if (!(service instanceof android.text.ClipboardManager)) {
                return null;
            }
            CharSequence text = ((android.text.ClipboardManager) service).getText();
            return text == null ? null : text.toString();
        }

        static void setText(Context context, String text) {
            Object service = context.getSystemService(Context.CLIPBOARD_SERVICE);
            if (service instanceof android.text.ClipboardManager) {
                ((android.text.ClipboardManager) service).setText(text);
            }
        }
    }

    private static final class Api11 {
        private Api11() {
        }

        static String getText(Context context) {
            ClipboardManager manager =
                    (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
            if (manager == null) {
                return null;
            }
            ClipData clip = manager.getPrimaryClip();
            if (clip == null || clip.getItemCount() == 0) {
                return null;
            }
            CharSequence text = clip.getItemAt(0).coerceToText(context);
            return text == null ? null : text.toString();
        }

        static void setText(Context context, String text) {
            ClipboardManager manager =
                    (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
            if (manager != null) {
                manager.setPrimaryClip(ClipData.newPlainText("Tethys", text));
            }
        }
    }
}
