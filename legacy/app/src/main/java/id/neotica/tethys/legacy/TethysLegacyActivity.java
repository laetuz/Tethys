package id.neotica.tethys.legacy;

import android.app.Activity;
import android.os.Bundle;
import android.view.KeyEvent;

public class TethysLegacyActivity extends Activity {
    private AquariumView aquariumView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        aquariumView = new AquariumView(this, new LegacyStore(this));
        setContentView(aquariumView);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (aquariumView != null) {
            aquariumView.resume();
        }
    }

    @Override
    protected void onPause() {
        if (aquariumView != null) {
            aquariumView.pause();
        }
        super.onPause();
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK && aquariumView != null
                && aquariumView.handleBack()) {
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_MENU && aquariumView != null) {
            aquariumView.toggleMenu();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }
}
