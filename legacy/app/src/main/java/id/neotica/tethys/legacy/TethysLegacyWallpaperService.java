package id.neotica.tethys.legacy;

import android.graphics.Canvas;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;

import java.util.Random;

public class TethysLegacyWallpaperService extends WallpaperService {
    @Override
    public Engine onCreateEngine() {
        return new TethysEngine();
    }

    private final class TethysEngine extends Engine {
        private final Handler handler = new Handler(Looper.getMainLooper());
        private final LegacyStore store = new LegacyStore(TethysLegacyWallpaperService.this);
        private final Random random = new Random();
        private LegacyTankRenderer renderer;
        private LegacyGame game;
        private boolean visible;
        private int widthPx;
        private int heightPx;
        private long lastTickUptime;

        private final Runnable ticker = new Runnable() {
            @Override
            public void run() {
                if (!visible) {
                    return;
                }
                long now = SystemClock.uptimeMillis();
                if (lastTickUptime == 0L) {
                    lastTickUptime = now;
                }
                float dt = Math.min(0.1f, (now - lastTickUptime) / 1000f);
                lastTickUptime = now;
                if (game != null) {
                    game.update(dt);
                }
                if (renderer != null) {
                    renderer.updateAmbient(dt);
                }
                drawFrame();
                handler.postDelayed(this, 33L);
            }
        };

        @Override
        public void onCreate(SurfaceHolder surfaceHolder) {
            super.onCreate(surfaceHolder);
            renderer = new LegacyTankRenderer(TethysLegacyWallpaperService.this);
        }

        @Override
        public void onSurfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            super.onSurfaceChanged(holder, format, width, height);
            widthPx = width;
            heightPx = height;
            configure();
            drawFrame();
        }

        @Override
        public void onVisibilityChanged(boolean visible) {
            this.visible = visible;
            handler.removeCallbacks(ticker);
            if (visible) {
                loadState();
                configure();
                lastTickUptime = 0L;
                handler.post(ticker);
            }
        }

        @Override
        public void onSurfaceDestroyed(SurfaceHolder holder) {
            visible = false;
            handler.removeCallbacks(ticker);
            super.onSurfaceDestroyed(holder);
        }

        private void configure() {
            if (widthPx <= 0 || heightPx <= 0) {
                return;
            }
            if (renderer != null) {
                renderer.setBounds(widthPx, heightPx);
            }
            if (game != null) {
                game.setBounds(widthPx, heightPx);
            }
        }

        private void loadState() {
            LegacyState state = store.load();
            game = new LegacyGame(state, random);
            configure();
        }

        private void drawFrame() {
            if (widthPx <= 0 || heightPx <= 0 || game == null) {
                return;
            }
            SurfaceHolder holder = getSurfaceHolder();
            Canvas canvas;
            try {
                canvas = holder.lockCanvas();
            } catch (RuntimeException ignored) {
                return;
            }
            if (canvas == null) {
                return;
            }
            try {
                draw(canvas);
            } catch (RuntimeException ignored) {
            } finally {
                try {
                    holder.unlockCanvasAndPost(canvas);
                } catch (RuntimeException ignored) {
                }
            }
        }

        private void draw(Canvas canvas) {
            canvas.drawColor(Color.BLACK);
            LegacyPalette palette = LegacyPalette.forTheme(game.state.themeIndex);
            renderer.drawBackground(canvas, palette);
            if (game.hatched) {
                renderer.drawTank(canvas, game, palette);
            } else {
                renderer.drawEgg(canvas, Art.EGG_INTACT, palette);
            }
        }
    }
}
