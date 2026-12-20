package id.neotica.tethys.legacy;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

final class AquariumView extends View {
    private static final int OVERLAY_NONE = 0;
    private static final int OVERLAY_MENU = 1;
    private static final int OVERLAY_STATS = 2;
    private static final int OVERLAY_BACKUP = 3;
    private static final int OVERLAY_HELP = 4;
    private static final int OVERLAY_RESET = 5;

    private static final int MODE_NONE = 0;
    private static final int MODE_OVERLAY = 1;
    private static final int MODE_MENU_BUTTON = 2;
    private static final int MODE_EGG = 3;
    private static final int MODE_SHARK = 4;
    private static final int MODE_WATER = 5;

    private static final class Palette {
        final int shark;
        final int minnow;
        final int puffer;
        final int food;
        final int bubble;
        final int plant;
        final int ground;

        Palette(int shark, int minnow, int puffer, int food, int bubble, int plant, int ground) {
            this.shark = shark;
            this.minnow = minnow;
            this.puffer = puffer;
            this.food = food;
            this.bubble = bubble;
            this.plant = plant;
            this.ground = ground;
        }
    }

    private static final class Bubble {
        float x;
        float y;
        float radius;
        float speed;
        float phase;
    }

    private static final class Plant {
        float x;
        float height;
        float phase;
    }

    private final LegacyGame game;
    private final LegacyStore store;
    private final Random ambientRandom = new Random();
    private final Handler handler = new Handler();
    private final Paint artPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint uiPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shapePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path plantPath = new Path();
    private final RectF menuButtonRect = new RectF();
    private final RectF panelRect = new RectF();
    private final List<RectF> rowRects = new ArrayList<RectF>();
    private final List<Bubble> bubbles = new ArrayList<Bubble>();
    private final List<Plant> plants = new ArrayList<Plant>();
    private final Typeface monoTypeface = Typeface.MONOSPACE;
    private final Typeface artTypeface;

    private final String[] sharkLeft;
    private final String[] sharkRight;
    private final String minnowRight;
    private final String pufferRight;

    private float widthPx;
    private float heightPx;
    private float scale = 1f;
    private float uiTextSize = 10f;
    private float touchSlop = 8f;
    private boolean active;
    private boolean running;
    private long lastTickUptime;
    private long lastSaveUptime;
    private int overlay = OVERLAY_NONE;
    private String backupStatus;
    private String[] currentRows = new String[0];
    private int pointerMode = MODE_NONE;
    private float downX;
    private float downY;
    private boolean draggingShark;
    private boolean cracking;
    private float crackTimer;
    private float ambientTime;
    private boolean showHint = true;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (!active) {
                return;
            }
            long now = SystemClock.uptimeMillis();
            if (lastTickUptime == 0L) {
                lastTickUptime = now;
            }
            float dt = Math.min(0.1f, (now - lastTickUptime) / 1000f);
            lastTickUptime = now;
            ambientTime += dt;
            if (cracking) {
                crackTimer += dt;
                if (crackTimer >= 0.55f) {
                    cracking = false;
                    game.hatch(System.currentTimeMillis());
                    saveNow();
                    showHint = true;
                }
            }
            game.update(dt);
            updateAmbient(dt);
            if (now - lastSaveUptime > 5000L) {
                saveNow();
            }
            invalidate();
            handler.postDelayed(this, 33L);
        }
    };

    AquariumView(Context context, LegacyStore store) {
        super(context);
        this.store = store;
        this.game = new LegacyGame(store.load(), new Random());
        Typeface loaded = null;
        try {
            loaded = Typeface.createFromAsset(context.getAssets(), "fonts/DejaVuSans.ttf");
        } catch (RuntimeException ignored) {
            loaded = null;
        }
        artTypeface = loaded != null ? loaded : Typeface.MONOSPACE;
        sharkLeft = Art.SHARK_FRAMES;
        sharkRight = new String[] {
                Art.mirror(Art.SHARK_FRAMES[0]),
                Art.mirror(Art.SHARK_FRAMES[1])
        };
        minnowRight = Art.mirror(Art.MINNOW);
        pufferRight = Art.mirror(Art.PUFFER);
        artPaint.setTypeface(artTypeface);
        uiPaint.setTypeface(monoTypeface);
        shapePaint.setStyle(Paint.Style.STROKE);
        setBackgroundColor(Color.BLACK);
        setFocusable(true);
        setFocusableInTouchMode(true);
    }

    void resume() {
        if (active) {
            return;
        }
        active = true;
        game.applyOfflineDecay(System.currentTimeMillis());
        lastTickUptime = 0L;
        lastSaveUptime = SystemClock.uptimeMillis();
        handler.removeCallbacks(ticker);
        handler.post(ticker);
    }

    void pause() {
        if (!active) {
            return;
        }
        active = false;
        handler.removeCallbacks(ticker);
        saveNow();
    }

    boolean handleBack() {
        if (overlay != OVERLAY_NONE) {
            overlay = OVERLAY_NONE;
            invalidate();
            return true;
        }
        return false;
    }

    void toggleMenu() {
        if (overlay == OVERLAY_NONE) {
            openOverlay(OVERLAY_MENU);
        } else if (overlay == OVERLAY_MENU) {
            overlay = OVERLAY_NONE;
        }
        invalidate();
    }

    void saveNow() {
        game.state.savedAtMillis = System.currentTimeMillis();
        store.save(game.state);
        lastSaveUptime = SystemClock.uptimeMillis();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w <= 0 || h <= 0) {
            return;
        }
        widthPx = w;
        heightPx = h;
        scale = Math.max(0.75f, w / 320f);
        uiTextSize = 10f * scale;
        touchSlop = 8f * scale;
        game.setBounds(w, h);
        rebuildAmbient();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (widthPx <= 0f || heightPx <= 0f) {
            return;
        }
        Palette palette = palette();
        artPaint.setTypeface(artTypeface);
        uiPaint.setTypeface(monoTypeface);

        drawBackground(canvas, palette);

        if (game.hatched) {
            drawTank(canvas, palette);
        } else {
            drawEgg(canvas, palette);
        }

        if (overlay != OVERLAY_NONE) {
            drawOverlay(canvas, palette);
        }
    }

    private void drawBackground(Canvas canvas, Palette palette) {
        canvas.drawColor(Color.BLACK);

        float dirtTop = heightPx - 18f * scale;
        shapePaint.setStyle(Paint.Style.STROKE);
        shapePaint.setColor(withAlpha(palette.plant, 0x99));
        shapePaint.setStrokeWidth(1.3f * scale);
        for (int i = 0; i < plants.size(); i++) {
            Plant plant = plants.get(i);
            float rootX = plant.x * widthPx;
            float rootY = dirtTop;
            float sway = (float) Math.sin(ambientTime * 1.25f + plant.phase) * 7f * scale;
            plantPath.reset();
            plantPath.moveTo(rootX, rootY);
            plantPath.quadTo(rootX + sway * 0.35f, rootY - plant.height * 0.5f,
                    rootX + sway, rootY - plant.height);
            canvas.drawPath(plantPath, shapePaint);
            plantPath.reset();
            plantPath.moveTo(rootX + sway * 0.35f, rootY - plant.height * 0.45f);
            plantPath.quadTo(rootX - 5f * scale, rootY - plant.height * 0.62f,
                    rootX - 7f * scale + sway * 0.5f, rootY - plant.height * 0.75f);
            canvas.drawPath(plantPath, shapePaint);
        }

        shapePaint.setStyle(Paint.Style.FILL);
        shapePaint.setColor(palette.bubble);
        for (int i = 0; i < bubbles.size(); i++) {
            Bubble bubble = bubbles.get(i);
            float x = bubble.x * widthPx + (float) Math.sin(ambientTime * 1.1f + bubble.phase) * 4f * scale;
            canvas.drawCircle(x, bubble.y * heightPx, bubble.radius * scale, shapePaint);
        }

        artPaint.setColor(palette.ground);
        artPaint.setTextSize(6f * scale);
        artPaint.setTextAlign(Paint.Align.LEFT);
        drawTiledArtLine(canvas, Art.DIRT_TOP, dirtTop);
        drawTiledArtLine(canvas, Art.DIRT_BOTTOM, dirtTop + 8f * scale);
    }

    private void drawTiledArtLine(Canvas canvas, String pattern, float baseline) {
        if (pattern.length() == 0) {
            return;
        }
        float advance = artPaint.measureText(pattern);
        if (advance <= 0f) {
            return;
        }
        float x = 0f;
        while (x < widthPx) {
            canvas.drawText(pattern, x, baseline, artPaint);
            x += advance;
        }
    }

    private void drawEgg(Canvas canvas, Palette palette) {
        float eggX = widthPx * 0.5f;
        float eggY = heightPx * LegacyGame.EGG_CENTER_Y_FRACTION;
        String egg = Art.EGG_INTACT;
        if (cracking) {
            egg = ((int) (crackTimer * 12f) % 2 == 0) ? Art.EGG_CRACK_1 : Art.EGG_CRACK_2;
        }
        drawArtCentered(canvas, egg, eggX, eggY, 8.5f * scale, palette.shark);
        uiPaint.setTextSize(uiTextSize);
        uiPaint.setColor(palette.shark);
        uiPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(cracking ? "CRACKING..." : "TAP THE EGG TO HATCH",
                widthPx * 0.5f, eggY - 48f * scale, uiPaint);
        drawMenuButton(canvas, palette);
    }

    private void drawTank(Canvas canvas, Palette palette) {
        drawFish(canvas, palette);
        drawShark(canvas, palette);
        if (game.pelletActive) {
            shapePaint.setStyle(Paint.Style.FILL);
            shapePaint.setColor(palette.food);
            canvas.drawCircle(game.pelletX, game.pelletY, 2.6f * scale, shapePaint);
            shapePaint.setStyle(Paint.Style.STROKE);
            shapePaint.setStrokeWidth(1f * scale);
            canvas.drawCircle(game.pelletX, game.pelletY, 5.5f * scale, shapePaint);
        }
        drawHud(canvas, palette);
        drawMenuButton(canvas, palette);
        drawHint(canvas, palette);
        if (game.petFlash > 0f) {
            uiPaint.setTextSize(uiTextSize * 1.1f);
            uiPaint.setColor(palette.food);
            uiPaint.setTextAlign(Paint.Align.LEFT);
            canvas.drawText("<3", game.sharkX + 34f * scale, game.sharkY - 20f * scale, uiPaint);
        }
        if (game.feedFlash > 0f) {
            uiPaint.setTextSize(uiTextSize);
            uiPaint.setColor(palette.food);
            uiPaint.setTextAlign(Paint.Align.LEFT);
            canvas.drawText("+", game.sharkX + 28f * scale, game.sharkY - 20f * scale, uiPaint);
        }
    }

    private void drawFish(Canvas canvas, Palette palette) {
        for (int i = 0; i < game.fish.size(); i++) {
            LegacyGame.Fish fish = game.fish.get(i);
            if (!fish.alive) {
                continue;
            }
            boolean minnow = fish.species == LegacyGame.SPECIES_MINNOW;
            String art = minnow
                    ? (fish.facingRight ? minnowRight : Art.MINNOW)
                    : (fish.facingRight ? pufferRight : Art.PUFFER);
            float size = (minnow ? 8.2f : 8.6f) * scale;
            drawArtCentered(canvas, art, fish.x, fish.y, size,
                    minnow ? palette.minnow : palette.puffer);
        }
    }

    private void drawShark(Canvas canvas, Palette palette) {
        int frame = ((int) (game.time * 2.4f)) % 2;
        String art = game.facingRight ? sharkRight[frame] : sharkLeft[frame];
        drawArtCentered(canvas, art, game.sharkX, game.sharkY, 5.2f * scale, palette.shark);
    }

    private void drawHud(Canvas canvas, Palette palette) {
        LegacyRules.Mood mood = game.getMood();
        int hungerPercent = Math.round(LegacyRules.NEED_MAX - game.state.hunger);
        int joyPercent = Math.round(game.state.joy);
        float left = 8f * scale;
        float baseline = 8f * scale + uiTextSize;
        float lineHeight = uiTextSize * 1.45f;

        uiPaint.setTextSize(uiTextSize);
        uiPaint.setTextAlign(Paint.Align.LEFT);
        uiPaint.setColor(palette.shark);
        canvas.drawText(LegacyRules.moodName(mood) + "  EATEN " + game.state.totalFishEaten,
                left, baseline, uiPaint);
        uiPaint.setColor(withAlpha(palette.shark, 0xCC));
        canvas.drawText("HUNGER " + bar(hungerPercent) + " " + hungerPercent,
                left, baseline + lineHeight, uiPaint);
        canvas.drawText("JOY    " + bar(joyPercent) + " " + joyPercent,
                left, baseline + lineHeight * 2f, uiPaint);
    }

    private void drawMenuButton(Canvas canvas, Palette palette) {
        String label = "[MENU]";
        uiPaint.setTextSize(uiTextSize);
        uiPaint.setTextAlign(Paint.Align.LEFT);
        float textWidth = uiPaint.measureText(label);
        float x = widthPx - textWidth - 8f * scale;
        float baseline = 8f * scale + uiTextSize;
        uiPaint.setColor(palette.shark);
        canvas.drawText(label, x, baseline, uiPaint);
        menuButtonRect.set(x - 6f * scale, 4f * scale,
                widthPx, baseline + 6f * scale);
    }

    private void drawHint(Canvas canvas, Palette palette) {
        if (!showHint || overlay != OVERLAY_NONE || !game.hatched) {
            return;
        }
        uiPaint.setTextSize(uiTextSize * 0.88f);
        uiPaint.setTextAlign(Paint.Align.CENTER);
        uiPaint.setColor(withAlpha(palette.shark, 0x99));
        float base = heightPx - 43f * scale;
        canvas.drawText("TAP WATER TO FEED  TAP SHARK TO PET", widthPx * 0.5f, base, uiPaint);
        canvas.drawText("DRAG SHARK TO STEER  TAP FISH TO SCARE",
                widthPx * 0.5f, base + uiTextSize * 1.25f, uiPaint);
    }

    private void drawArtCentered(Canvas canvas, String art, float centerX, float centerY,
                                 float textSize, int color) {
        String[] lines = art.split("\n", -1);
        int maxLength = 0;
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].length() > maxLength) {
                maxLength = lines[i].length();
            }
        }
        artPaint.setTextSize(textSize);
        artPaint.setColor(color);
        artPaint.setTextAlign(Paint.Align.LEFT);
        float advance = artPaint.measureText("\u2800");
        float lineHeight = textSize * 0.94f;
        float blockHeight = lines.length * lineHeight;
        float left = centerX - (maxLength * advance) * 0.5f;
        Paint.FontMetrics metrics = artPaint.getFontMetrics();
        float baseline = centerY - blockHeight * 0.5f - metrics.ascent;
        for (int i = 0; i < lines.length; i++) {
            canvas.drawText(lines[i], left, baseline + i * lineHeight, artPaint);
        }
    }

    private void openOverlay(int which) {
        overlay = which;
        rowRects.clear();
        if (which == OVERLAY_BACKUP) {
            backupStatus = null;
        }
        invalidate();
    }

    private void drawOverlay(Canvas canvas, Palette palette) {
        canvas.drawARGB(205, 0, 0, 0);
        String title;
        String[] info;
        String[] rows;
        switch (overlay) {
            case OVERLAY_STATS:
                title = "STATS";
                info = statsLines();
                rows = new String[] {"CLOSE"};
                break;
            case OVERLAY_BACKUP:
                title = "BACKUP CODE";
                info = backupLines();
                rows = new String[] {"COPY CODE", "PASTE CODE", "CLOSE"};
                break;
            case OVERLAY_HELP:
                title = "HOW TO PLAY";
                info = helpLines();
                rows = new String[] {"CLOSE"};
                break;
            case OVERLAY_RESET:
                title = "RESET";
                info = new String[] {
                        "THIS ERASES LOCAL PROGRESS",
                        "AND RETURNS TO THE EGG."
                };
                rows = new String[] {"RESET", "CANCEL"};
                break;
            default:
                title = "MENU";
                info = new String[0];
                rows = new String[] {
                        "STATS",
                        "THEME: " + LegacyRules.themeName(game.state.themeIndex),
                        "BACKUP CODE",
                        "HOW TO PLAY",
                        "CHECK FOR UPDATES",
                        "RESET",
                        "CLOSE"
                };
                break;
        }
        currentRows = rows;

        float titleSize = 13f * scale;
        float bodySize = uiTextSize;
        float rowHeight = Math.max(26f * scale, bodySize * 2.1f);
        float padding = 14f * scale;
        float infoLineHeight = bodySize * 1.4f;

        String[] wrappedInfo = wrapLines(info, widthPx * 0.84f - padding * 2f, bodySize);
        float panelWidth = Math.min(widthPx * 0.86f, 330f * scale);
        float infoHeight = wrappedInfo.length * infoLineHeight;
        float panelHeight = padding * 2f + titleSize * 1.6f + infoHeight
                + rows.length * rowHeight + 6f * scale;
        float left = (widthPx - panelWidth) * 0.5f;
        float top = Math.max(6f * scale, (heightPx - panelHeight) * 0.5f);
        panelRect.set(left, top, left + panelWidth, top + panelHeight);

        shapePaint.setStyle(Paint.Style.FILL);
        shapePaint.setColor(Color.BLACK);
        canvas.drawRect(panelRect, shapePaint);
        shapePaint.setStyle(Paint.Style.STROKE);
        shapePaint.setStrokeWidth(1.4f * scale);
        shapePaint.setColor(withAlpha(palette.shark, 0xB0));
        canvas.drawRect(panelRect, shapePaint);

        uiPaint.setTextAlign(Paint.Align.LEFT);
        uiPaint.setTextSize(titleSize);
        uiPaint.setColor(palette.shark);
        float textLeft = left + padding;
        float baseline = top + padding + titleSize;
        canvas.drawText("[ " + title + " ]", textLeft, baseline, uiPaint);

        uiPaint.setTextSize(bodySize);
        baseline += titleSize * 0.7f;
        for (int i = 0; i < wrappedInfo.length; i++) {
            baseline += infoLineHeight;
            uiPaint.setColor(withAlpha(palette.shark, 0xCC));
            canvas.drawText(wrappedInfo[i], textLeft, baseline, uiPaint);
        }

        rowRects.clear();
        baseline += 4f * scale;
        for (int i = 0; i < rows.length; i++) {
            float rowTop = baseline + i * rowHeight;
            RectF rect = new RectF(left + padding * 0.5f, rowTop,
                    left + panelWidth - padding * 0.5f, rowTop + rowHeight);
            rowRects.add(rect);
            uiPaint.setColor(palette.food);
            canvas.drawText("> " + rows[i], textLeft, rowTop + bodySize * 1.45f, uiPaint);
        }
    }

    private String[] statsLines() {
        LegacyRules.Mood mood = game.getMood();
        int hungerPercent = Math.round(LegacyRules.NEED_MAX - game.state.hunger);
        int joyPercent = Math.round(game.state.joy);
        return new String[] {
                "AGE: " + LegacyRules.formatAge(game.state.bornAtMillis, System.currentTimeMillis()),
                "MOOD: " + LegacyRules.moodName(mood),
                LegacyRules.moodPhrase(mood, game.state.hunger, game.state.joy),
                "EATEN: " + game.state.totalFishEaten,
                "HUNGER: " + hungerPercent + "%",
                "JOY: " + joyPercent + "%",
                "THEME: " + LegacyRules.themeName(game.state.themeIndex)
        };
    }

    private String[] backupLines() {
        List<String> lines = new ArrayList<String>();
        lines.add("MOVE PROGRESS BETWEEN TETHYS");
        lines.add("AND TETHYS LEGACY.");
        lines.add("COPY THE CODE HERE INTO THE");
        lines.add("MODERN APP, OR PASTE A");
        lines.add("tethys1;... CODE FROM IT.");
        lines.add("UNSUPPORTED MODERN DATA IS");
        lines.add("RESET ON EXPORT.");
        if (backupStatus != null) {
            lines.add(backupStatus);
        }
        return lines.toArray(new String[lines.size()]);
    }

    private String[] helpLines() {
        return new String[] {
                "TAP WATER TO DROP A PELLET.",
                "TAP SHARK TO PET IT.",
                "DRAG SHARK TO STEER IT.",
                "TAP A FISH TO SCARE IT.",
                "HATCH THE EGG TO START.",
                "FEED AND PLAY TO KEEP IT",
                "HAPPY. HUNGRY SHARKS HUNT",
                "MINNOWS. PUFFERS ARE FRIENDS.",
                "USE CHECK FOR UPDATES TO",
                "OPEN HOLOMARKET.",
                "MENU: STATS, THEME, BACKUP,",
                "HELP AND RESET."
        };
    }

    private String[] wrapLines(String[] lines, float maxWidth, float textSize) {
        uiPaint.setTextSize(textSize);
        List<String> wrapped = new ArrayList<String>();
        for (int i = 0; i < lines.length; i++) {
            String[] words = lines[i].split(" ");
            StringBuilder current = new StringBuilder();
            for (int w = 0; w < words.length; w++) {
                String candidate = current.length() == 0 ? words[w] : current + " " + words[w];
                if (uiPaint.measureText(candidate) <= maxWidth || current.length() == 0) {
                    current.setLength(0);
                    current.append(candidate);
                } else {
                    wrapped.add(current.toString());
                    current.setLength(0);
                    current.append(words[w]);
                }
            }
            if (current.length() > 0) {
                wrapped.add(current.toString());
            }
        }
        return wrapped.toArray(new String[wrapped.size()]);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getAction();
        float x = event.getX();
        float y = event.getY();
        if (action == MotionEvent.ACTION_DOWN) {
            downX = x;
            downY = y;
            draggingShark = false;
            if (overlay != OVERLAY_NONE) {
                pointerMode = MODE_OVERLAY;
            } else if (menuButtonRect.contains(x, y)) {
                pointerMode = MODE_MENU_BUTTON;
            } else if (!game.hatched) {
                pointerMode = (game.isOnEgg(x, y) && !cracking) ? MODE_EGG : MODE_NONE;
            } else if (game.isOnShark(x, y)) {
                pointerMode = MODE_SHARK;
            } else {
                pointerMode = MODE_WATER;
            }
            return true;
        }
        if (action == MotionEvent.ACTION_MOVE) {
            if (pointerMode == MODE_SHARK) {
                float dx = x - downX;
                float dy = y - downY;
                if (!draggingShark && dx * dx + dy * dy > touchSlop * touchSlop) {
                    draggingShark = true;
                    game.beginDrag();
                }
                if (draggingShark) {
                    game.dragSharkTo(x, y);
                }
            }
            return true;
        }
        if (action == MotionEvent.ACTION_CANCEL) {
            if (pointerMode == MODE_SHARK && draggingShark) {
                game.endDrag();
                saveNow();
            }
            pointerMode = MODE_NONE;
            draggingShark = false;
            return true;
        }
        if (action == MotionEvent.ACTION_UP) {
            handlePointerUp(x, y);
            pointerMode = MODE_NONE;
            draggingShark = false;
            return true;
        }
        return super.onTouchEvent(event);
    }

    private void handlePointerUp(float x, float y) {
        if (pointerMode == MODE_OVERLAY) {
            handleOverlayTap(x, y);
            return;
        }
        if (pointerMode == MODE_MENU_BUTTON) {
            if (menuButtonRect.contains(x, y)) {
                openOverlay(OVERLAY_MENU);
            }
            return;
        }
        if (pointerMode == MODE_EGG) {
            if (game.isOnEgg(x, y) && !cracking) {
                cracking = true;
                crackTimer = 0f;
                showHint = true;
                invalidate();
            }
            return;
        }
        if (pointerMode == MODE_SHARK) {
            if (draggingShark) {
                game.dragSharkTo(x, y);
                game.endDrag();
                saveNow();
            } else if (distance(x, y, downX, downY) <= touchSlop * 2f) {
                if (game.petShark()) {
                    showHint = false;
                    saveNow();
                }
            }
            return;
        }
        if (pointerMode == MODE_WATER) {
            if (y < heightPx * 0.12f || y > heightPx * 0.87f) {
                return;
            }
            if (game.scareFishAt(x, y)) {
                showHint = false;
                saveNow();
                return;
            }
            game.dropPellet(x, y);
            showHint = false;
            saveNow();
        }
    }

    private void handleOverlayTap(float x, float y) {
        for (int i = 0; i < rowRects.size() && i < currentRows.length; i++) {
            if (rowRects.get(i).contains(x, y)) {
                handleRow(currentRows[i]);
                return;
            }
        }
    }

    private void handleRow(String label) {
        if ("CLOSE".equals(label) || "CANCEL".equals(label)) {
            overlay = OVERLAY_NONE;
            invalidate();
            return;
        }
        if ("STATS".equals(label)) {
            openOverlay(OVERLAY_STATS);
            return;
        }
        if (label.startsWith("THEME:")) {
            game.state.themeIndex = LegacyRules.nextTheme(game.state.themeIndex);
            LegacyRules.normalize(game.state);
            saveNow();
            openOverlay(OVERLAY_MENU);
            return;
        }
        if ("BACKUP CODE".equals(label)) {
            openOverlay(OVERLAY_BACKUP);
            return;
        }
        if ("HOW TO PLAY".equals(label)) {
            openOverlay(OVERLAY_HELP);
            return;
        }
        if ("CHECK FOR UPDATES".equals(label)) {
            if (HoloMarketLauncher.openMyApps(getContext())) {
                overlay = OVERLAY_NONE;
                invalidate();
            } else {
                Toast.makeText(getContext(), R.string.holomarket_missing,
                        Toast.LENGTH_LONG).show();
            }
            return;
        }
        if ("RESET".equals(label)) {
            if (overlay == OVERLAY_RESET) {
                game.resetToEgg();
                cracking = false;
                crackTimer = 0f;
                showHint = true;
                saveNow();
                overlay = OVERLAY_NONE;
                invalidate();
            } else {
                openOverlay(OVERLAY_RESET);
            }
            return;
        }
        if ("COPY CODE".equals(label)) {
            try {
                ClipboardHelper.setText(getContext(), BackupCodec.encode(game.state));
                backupStatus = "CODE COPIED";
            } catch (RuntimeException e) {
                backupStatus = "CLIPBOARD UNAVAILABLE";
            }
            invalidate();
            return;
        }
        if ("PASTE CODE".equals(label)) {
            try {
                String code = ClipboardHelper.getText(getContext());
                if (code == null || code.trim().length() == 0) {
                    backupStatus = "CLIPBOARD EMPTY";
                } else {
                    LegacyState imported = BackupCodec.decode(code, System.currentTimeMillis());
                    if (imported == null) {
                        backupStatus = "INVALID CODE";
                    } else {
                        game.importState(imported, System.currentTimeMillis());
                        cracking = false;
                        crackTimer = 0f;
                        saveNow();
                        backupStatus = "CODE IMPORTED";
                        showHint = true;
                    }
                }
            } catch (RuntimeException e) {
                backupStatus = "CLIPBOARD UNAVAILABLE";
            }
            invalidate();
            return;
        }
    }

    private Palette palette() {
        switch (game.state.themeIndex) {
            case LegacyRules.THEME_CYAN:
                return new Palette(0xFF00E5FF, 0xFF00E5FF, 0xFFB2EBF2,
                        0xFFB2EBF2, 0xFF00838F, 0xFF26C6DA, 0xFF074B57);
            case LegacyRules.THEME_AMBER:
                return new Palette(0xFFFFB300, 0xFFFFC107, 0xFFFFE082,
                        0xFFFFE082, 0xFF8D6E63, 0xFFFFA000, 0xFF543800);
            default:
                return new Palette(0xFF00FF41, 0xFF00FF41, 0xFFC6FF00,
                        0xFFB6FF7A, 0xFF00A32A, 0xFF00C853, 0xFF0C5220);
        }
    }

    private void updateAmbient(float dt) {
        for (int i = 0; i < bubbles.size(); i++) {
            Bubble bubble = bubbles.get(i);
            bubble.y -= bubble.speed * dt;
            if (bubble.y < game.waterTop / Math.max(1f, heightPx)) {
                bubble.y = 0.88f;
                bubble.x = ambientRandom.nextFloat();
            }
        }
    }

    private void rebuildAmbient() {
        bubbles.clear();
        plants.clear();
        for (int i = 0; i < 8; i++) {
            Bubble bubble = new Bubble();
            bubble.x = ambientRandom.nextFloat();
            bubble.y = 0.2f + ambientRandom.nextFloat() * 0.65f;
            bubble.radius = 0.8f + ambientRandom.nextFloat() * 1.4f;
            bubble.speed = 0.025f + ambientRandom.nextFloat() * 0.035f;
            bubble.phase = ambientRandom.nextFloat() * 6.2832f;
            bubbles.add(bubble);
        }
        int plantCount = 5;
        for (int i = 0; i < plantCount; i++) {
            Plant plant = new Plant();
            plant.x = (i + 0.5f) / plantCount + (ambientRandom.nextFloat() - 0.5f) * 0.08f;
            plant.height = (0.10f + ambientRandom.nextFloat() * 0.09f) * Math.max(1f, heightPx);
            plant.phase = ambientRandom.nextFloat() * 6.2832f;
            plants.add(plant);
        }
    }

    private static String bar(int percent) {
        int cells = Math.max(0, Math.min(10, Math.round(percent / 10f)));
        StringBuilder out = new StringBuilder("[");
        for (int i = 0; i < 10; i++) {
            out.append(i < cells ? '#' : '-');
        }
        out.append(']');
        return out.toString();
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }

    private static float distance(float x1, float y1, float x2, float y2) {
        float dx = x1 - x2;
        float dy = y1 - y2;
        return (float) Math.sqrt(dx * dx + dy * dy);
    }
}
