package id.neotica.tethys.legacy;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

final class LegacyTankRenderer {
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

    private final Paint artPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shapePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path plantPath = new Path();
    private final Random ambientRandom = new Random();
    private final List<Bubble> bubbles = new ArrayList<Bubble>();
    private final List<Plant> plants = new ArrayList<Plant>();
    private final Typeface artTypeface;
    private final String[] sharkLeft;
    private final String[] sharkRight;
    private final String minnowRight;
    private final String pufferRight;

    private float widthPx;
    private float heightPx;
    private float scale = 1f;
    private float ambientTime;

    LegacyTankRenderer(Context context) {
        artTypeface = loadArtTypeface(context);
        sharkLeft = Art.SHARK_FRAMES;
        sharkRight = new String[] {
                Art.mirror(Art.SHARK_FRAMES[0]),
                Art.mirror(Art.SHARK_FRAMES[1])
        };
        minnowRight = Art.mirror(Art.MINNOW);
        pufferRight = Art.mirror(Art.PUFFER);
        artPaint.setTypeface(artTypeface);
        shapePaint.setStyle(Paint.Style.STROKE);
    }

    static Typeface loadArtTypeface(Context context) {
        try {
            Typeface loaded = Typeface.createFromAsset(context.getAssets(),
                    "fonts/DejaVuSans.ttf");
            return loaded != null ? loaded : Typeface.MONOSPACE;
        } catch (RuntimeException ignored) {
            return Typeface.MONOSPACE;
        }
    }

    void setBounds(float width, float height) {
        if (width <= 0f || height <= 0f) {
            return;
        }
        widthPx = width;
        heightPx = height;
        scale = Math.max(0.75f, width / 320f);
        rebuildAmbient();
    }

    void updateAmbient(float dt) {
        ambientTime += dt;
        for (int i = 0; i < bubbles.size(); i++) {
            Bubble bubble = bubbles.get(i);
            bubble.y -= bubble.speed * dt;
            if (bubble.y < 0.16f) {
                bubble.y = 0.88f;
                bubble.x = ambientRandom.nextFloat();
            }
        }
    }

    void drawBackground(Canvas canvas, LegacyPalette palette) {
        canvas.drawColor(Color.BLACK);
        float dirtTop = heightPx - 18f * scale;
        shapePaint.setStyle(Paint.Style.STROKE);
        shapePaint.setColor(LegacyPalette.withAlpha(palette.plant, 0x99));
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
            float x = bubble.x * widthPx
                    + (float) Math.sin(ambientTime * 1.1f + bubble.phase) * 4f * scale;
            canvas.drawCircle(x, bubble.y * heightPx, bubble.radius * scale, shapePaint);
        }

        artPaint.setColor(palette.ground);
        artPaint.setTextSize(6f * scale);
        artPaint.setTextAlign(Paint.Align.LEFT);
        drawTiledArtLine(canvas, Art.DIRT_TOP, dirtTop);
        drawTiledArtLine(canvas, Art.DIRT_BOTTOM, dirtTop + 8f * scale);
    }

    void drawTank(Canvas canvas, LegacyGame game, LegacyPalette palette) {
        drawFish(canvas, game, palette);
        drawShark(canvas, game, palette);
        if (game.pelletActive) {
            shapePaint.setStyle(Paint.Style.FILL);
            shapePaint.setColor(palette.food);
            canvas.drawCircle(game.pelletX, game.pelletY, 2.6f * scale, shapePaint);
            shapePaint.setStyle(Paint.Style.STROKE);
            shapePaint.setStrokeWidth(1f * scale);
            canvas.drawCircle(game.pelletX, game.pelletY, 5.5f * scale, shapePaint);
        }
    }

    void drawEgg(Canvas canvas, String eggArt, LegacyPalette palette) {
        drawArtCentered(canvas, eggArt, widthPx * 0.5f,
                heightPx * LegacyGame.EGG_CENTER_Y_FRACTION,
                8.5f * scale, palette.shark);
    }

    private void drawFish(Canvas canvas, LegacyGame game, LegacyPalette palette) {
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

    private void drawShark(Canvas canvas, LegacyGame game, LegacyPalette palette) {
        int frame = ((int) (game.time * 2.4f)) % 2;
        String art = game.facingRight ? sharkRight[frame] : sharkLeft[frame];
        drawArtCentered(canvas, art, game.sharkX, game.sharkY, 5.2f * scale, palette.shark);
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
            plant.x = (i + 0.5f) / plantCount
                    + (ambientRandom.nextFloat() - 0.5f) * 0.08f;
            plant.height = (0.10f + ambientRandom.nextFloat() * 0.09f)
                    * Math.max(1f, heightPx);
            plant.phase = ambientRandom.nextFloat() * 6.2832f;
            plants.add(plant);
        }
    }
}
