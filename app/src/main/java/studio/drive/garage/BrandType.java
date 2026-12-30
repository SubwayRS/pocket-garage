package studio.drive.garage;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.text.TextPaint;
import android.text.TextUtils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

final class BrandType {
    private static Typeface bmwBold;
    private static Typeface bmwRegular;
    private static Typeface mbCorpoA;
    private static Typeface mbCorpoSReg;

    private static Bitmap mbBgMercPure;
    private static Bitmap mbBgMercBar;
    private static Bitmap mbBgMaybachPure;
    private static Bitmap mbBgMaybachBar;

    private static Typeface loadFont(Context ctx, String asset, Typeface fallback) {
        try {
            return Typeface.createFromAsset(ctx.getAssets(), asset);
        } catch (Throwable ignored) {
            return fallback;
        }
    }

    private static Typeface bmwBold(Context c) {
        if (bmwBold == null) bmwBold = loadFont(c, "fonts/bmw_type_next_bold.ttf", Typeface.DEFAULT_BOLD);
        return bmwBold;
    }

    private static Typeface bmwReg(Context c) {
        if (bmwRegular == null) bmwRegular = loadFont(c, "fonts/bmw_type_next_regular.ttf", Typeface.SANS_SERIF);
        return bmwRegular;
    }

    private static Typeface mbSerif(Context c) {
        if (mbCorpoA == null) mbCorpoA = loadFont(c, "fonts/mb_corpo_a_cond.ttf", Typeface.SERIF);
        return mbCorpoA;
    }

    private static Typeface mbSans(Context c) {
        if (mbCorpoSReg == null) mbCorpoSReg = loadFont(c, "fonts/mb_corpo_s_regular.ttf", Typeface.SANS_SERIF);
        return mbCorpoSReg;
    }

    private static Bitmap mbBg(Context c, CarModel m, boolean bar) {
        if (m == CarModel.BENZ_MAYBACH) {
            if (bar) {
                if (mbBgMaybachBar == null) {
                    mbBgMaybachBar = BitmapFactory.decodeResource(c.getResources(), R.drawable.mb_bg_maybach_bar);
                }
                return mbBgMaybachBar;
            } else {
                if (mbBgMaybachPure == null) {
                    mbBgMaybachPure = BitmapFactory.decodeResource(c.getResources(), R.drawable.mb_bg_maybach_pure);
                }
                return mbBgMaybachPure;
            }
        }
        if (bar) {
            if (mbBgMercBar == null) {
                mbBgMercBar = BitmapFactory.decodeResource(c.getResources(), R.drawable.mb_bg_mercedes_bar);
            }
            return mbBgMercBar;
        } else {
            if (mbBgMercPure == null) {
                mbBgMercPure = BitmapFactory.decodeResource(c.getResources(), R.drawable.mb_bg_mercedes_pure);
            }
            return mbBgMercPure;
        }
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static Paint fillPaint(int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        return p;
    }

    private static void drawEllipticalShadow(Canvas canvas, float cx, float cy, float rx, float ry, int alpha) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        canvas.save();
        canvas.translate(cx, cy);
        canvas.scale(1f, ry / Math.max(1f, rx));
        int center = Color.argb(alpha, 0, 0, 0);
        int mid = Color.argb(Math.round(alpha * 0.42f), 0, 0, 0);
        p.setShader(new RadialGradient(0f, 0f, rx,
                new int[]{center, mid, 0x00000000},
                new float[]{0f, 0.56f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawCircle(0f, 0f, rx, p);
        canvas.restore();
    }

    // My BMW 6.11.1 uses BMWIconLibrary glyphs, including the offset open shackle.
    private static Typeface bmwIconFont;
    private static final String LOCK = "\ue96d", UNLOCK = "\ue959", FAN = "\ue955",
            FLASH = "\ue974", HORN = "\ue972", FIND = "\ue956", FUEL = "\ue922",
            SHIELD = "\ueba5";
    private static final String[] CONTROLS = {LOCK, UNLOCK, FAN, FLASH, HORN, FIND};
    private static final String[] SHORTCUTS = {LOCK, UNLOCK, FAN, FIND};
    private static final int WHITE = Color.WHITE, AMBER = 0xFFFFDC8A;

    private static Paint text(Typeface face, float size, int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        p.setTypeface(face);
        p.setTextSize(size);
        p.setColor(color);
        return p;
    }

    private static Paint icons(Context context, float size) {
        if (bmwIconFont == null) {
            bmwIconFont = Typeface.createFromAsset(context.getAssets(), "fonts/bmw_widget_icons.ttf");
        }
        Paint p = text(bmwIconFont, size, WHITE);
        p.setTextAlign(Paint.Align.CENTER);
        return p;
    }

    private static void glyph(Canvas c, Paint p, String symbol, float x, float y, int color) {
        // The icon library's optical centre is 427 units above the baseline (1024 UPM).
        p.setColor(color);
        c.drawText(symbol, x, y + p.getTextSize() * (427f / 1024f), p);
    }

    private static void vector(Context context, Canvas c, int id, float x, float y, float height, int color) {
        Drawable icon = context.getDrawable(id).mutate();
        int h = Math.max(1, Math.round(height));
        int w = Math.round(height * icon.getIntrinsicWidth() / icon.getIntrinsicHeight());
        int l = Math.round(x - w / 2f), t = Math.round(y - h / 2f);
        icon.setTint(color);
        icon.setBounds(l, t, l + w, t + h);
        icon.draw(c);
    }

    private static float baseline(Paint p, float center) {
        return center - (p.ascent() + p.descent()) * .5f;
    }

    private static void title(Canvas c, String name, float x, float y, float available, Paint paint) {
        float measured = paint.measureText(name);
        if (measured > available) paint.setTextSize(paint.getTextSize() * Math.max(.75f, available / measured));
        TextPaint tp = new TextPaint(paint);
        c.drawText(TextUtils.ellipsize(name, tp, available, TextUtils.TruncateAt.END).toString(), x, y, tp);
    }

    private static Canvas roundedCanvas(Bitmap out, float radius) {
        Canvas c = new Canvas(out);
        Path clip = new Path();
        clip.addRoundRect(0, 0, out.getWidth(), out.getHeight(), radius, radius, Path.Direction.CW);
        c.clipPath(clip);
        return c;
    }

    private static void photo(Canvas c, Bitmap car, float left, float top, float width, float height) {
        c.drawBitmap(car, null, new RectF(left, top, left + width, top + height),
                new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG));
    }

    // Keep the original aspect ratio even on launchers with non-standard cell sizes.
    private static Bitmap card(Context context, float width, float height) {
        float d = context.getResources().getDisplayMetrics().density;
        float scale = Math.min(d, Math.min(1440f / width, 1440f / height));
        return Bitmap.createBitmap(Math.max(1, Math.round(width * scale)),
                Math.max(1, Math.round(height * scale)), Bitmap.Config.ARGB_8888);
    }

    static Bitmap renderBmwControlCard(Context context, CarModel model,
                                       float widthDp, float heightDp, boolean locked, boolean climate,
                                       boolean flashed, boolean honked, boolean found) {
        Bitmap out = card(context, widthDp, heightDp);
        int w = out.getWidth(), h = out.getHeight();
        float u = Math.min(w / 336f, h / 158f);
        Canvas c = roundedCanvas(out, 20f * u);
        Paint bg = fillPaint(WHITE);
        bg.setShader(new LinearGradient(0, 0, 0, h, 0xFF204B9F, 0xFF153168, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, bg);

        // Keep each model's real studio photograph. Crop to the nose at the right edge.
        Bitmap car = CarPrefs.photo(context, model);
        float ch = Math.min(h * .72f, w * .38f);
        float cw = ch * car.getWidth() / car.getHeight();
        float left = w * (model == CarModel.BMW_X7 ? .72f : .696f) - cw * .012f;
        float top = (h - ch) * .50f;
        photo(c, car, left, top, cw, ch);

        boolean[] active = {false, !locked, climate, flashed, honked, found};
        Paint icons = icons(context, 28f * u);
        for (int i = 0; i < CONTROLS.length; i++) {
            float x = w * (.14f + (i % 3) * .194f);
            float y = h * (i < 3 ? .296f : .684f);
            if (active[i]) c.drawCircle(x, y, 22f * u, fillPaint(i == 1 ? 0x40FBBF24 : 0x33FFFFFF));
            glyph(c, icons, CONTROLS[i], x, y, i == 1 && active[i] ? AMBER : WHITE);
        }
        return out;
    }

    static boolean expandedOverview(float width, float height) {
        return height >= width * .80f;
    }

    static Bitmap renderBmwOverviewCard(Context context, CarModel model,
                                        float widthDp, float heightDp, boolean cn, boolean locked,
                                        int fuelPct, String rangeText, String unit, long updatedMs) {
        Bitmap out = card(context, widthDp, heightDp);
        int w = out.getWidth(), h = out.getHeight();
        boolean large = expandedOverview(widthDp, heightDp);
        float u = Math.min(w / 336f, h / (large ? 352f : 168f));
        Canvas c = roundedCanvas(out, 20f * u);
        Paint bg = fillPaint(WHITE);
        bg.setShader(new RadialGradient(w * .40f, h * .38f, w * .66f,
                new int[]{0xFF224EAA, 0xFF20468B, 0xFF152F60}, null, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, bg);

        String date = new SimpleDateFormat("yyyy/M/d H:mm", Locale.US).format(new Date(updatedMs));
        Paint datePaint = text(bmwReg(context), 10.8f * u, 0xFFB0BFDA);
        datePaint.setTextAlign(Paint.Align.RIGHT);
        float headerY = h * (large ? .084f : .14f);
        c.drawText(date, w * .95f, headerY, datePaint);
        title(c, CarPrefs.displayName(context, model, cn), w * .049f, headerY - u,
                w * .87f - datePaint.measureText(date), text(bmwBold(context), 13f * u, WHITE));

        float statusY = h * (large ? .188f : .242f);
        Paint icons = icons(context, (large ? 20f : 15f) * u);
        int statusColor = locked ? WHITE : AMBER;
        glyph(c, icons, SHIELD, w * .854f, statusY, statusColor);
        glyph(c, icons, locked ? LOCK : UNLOCK, w * .92f, statusY, statusColor);

        Paint hero = text(bmwBold(context), (large ? 53f : 39f) * u, statusColor);
        hero.setLetterSpacing(-.02f);
        String first = locked ? "ALL" : "CHECK";
        if (!locked && hero.measureText(first) > w * .51f) hero.setTextSize(hero.getTextSize() * w * .51f / hero.measureText(first));
        c.drawText(first, w * .047f, h * (large ? .284f : .412f), hero);
        c.drawText(locked ? "GOOD" : "LOCK", w * .047f, h * (large ? .418f : .612f), hero);

        Bitmap car = CarPrefs.photo(context, model);
        float maxH = h * (large ? .275f : .41f);
        float sc = Math.min(w * (large ? .66f : .55f) / car.getWidth(), maxH / car.getHeight());
        float cw = car.getWidth() * sc, ch = car.getHeight() * sc;
        photo(c, car, w * .94f - cw, h * (large ? .548f : .672f) - ch, cw, ch);

        RectF glass = new RectF(w * .049f, h * (large ? .56f : .682f),
                w * .951f, h * (large ? .745f : .952f));
        c.drawRoundRect(glass, 6f * u, 6f * u, fillPaint(0x24FFFFFF));
        float l = glass.left + 12f * u, r = glass.right - 12f * u;
        float y = glass.top + glass.height() * .26f;
        float bar = (large ? 4f : 3.2f) * u;
        float end = l + (r - l) * clamp(fuelPct / 100f, 0f, 1f);
        if (end < r) c.drawRect(Math.min(r, end + 3f * u), y, r, y + u, fillPaint(0x50FFFFFF));
        if (end > l) {
            Path fill = new Path();
            fill.moveTo(l, y);
            fill.lineTo(end, y);
            fill.lineTo(fuelPct == 100 ? end : Math.max(l, end - bar), y + bar);
            fill.lineTo(l, y + bar);
            fill.close();
            c.drawPath(fill, fillPaint(WHITE));
        }

        float mid = glass.top + glass.height() * .65f;
        float size = (large ? 13f : 10.5f) * u;
        glyph(c, icons(context, 1.45f * size), FUEL, l + .7f * size, mid, WHITE);
        Paint label = text(bmwReg(context), size, WHITE);
        c.drawText(cn ? "剩余油量" : "Fuel level", l + 1.8f * size, baseline(label, mid), label);
        Paint num = text(bmwBold(context), (large ? 24f : 17f) * u, WHITE);
        String[] fields = {String.valueOf(fuelPct), " % / ", rangeText, " " + unit};
        float base = baseline(num, mid);
        for (int i = fields.length - 1; i >= 0; i--) {
            Paint paint = (i & 1) == 0 ? num : label;
            r -= paint.measureText(fields[i]);
            c.drawText(fields[i], r, base, paint);
        }
        if (large) {
            boolean climate = CarPrefs.prefs(context, model).getBoolean("climate", false);
            Paint actions = icons(context, 31f * u);
            for (int i = 0; i < SHORTCUTS.length; i++) {
                float x = w * (.143f + i * .238f);
                boolean active = (i == 1 && !locked) || (i == 2 && climate);
                c.drawRoundRect(x - .094f * w, .791f * h, x + .094f * w, .953f * h,
                        6f * u, 6f * u, fillPaint(active ? 0x55FFFFFF : 0x24FFFFFF));
                glyph(c, actions, SHORTCUTS[i], x, h * .872f, i == 1 && !locked ? AMBER : WHITE);
            }
        }
        return out;
    }

    // Mercedes-Benz China 1.74.1 medium widget. Keep the model-specific ICE / Maybach
    // background and report lock state on the second line instead of EV charging time.
    static Bitmap renderBenzCard(Context context, CarModel model,
                                 float widthDp, float heightDp, boolean cn, boolean showShortcuts,
                                 boolean locked, boolean engine, boolean climate, boolean windowOpen,
                                 boolean found, int fuelPct, String rangeText, String unit, String elapsed) {
        Bitmap out = card(context, widthDp, heightDp);
        int w = out.getWidth(), h = out.getHeight();
        float u = Math.min(w / 336f, h / 190f);
        Canvas c = roundedCanvas(out, 21f * u);
        photo(c, mbBg(context, model, showShortcuts), 0, 0, w, h);

        float left = w * .05f;
        title(c, CarPrefs.displayName(context, model, cn), left, h * .19f, w * .78f,
                text(mbSerif(context), 23f * u, WHITE));
        vector(context, c, R.drawable.mb_widget_refresh, w * .924f, h * .114f, 18f * u, 0xFFDDDDDD);

        float rangeY = h * .30f;
        float iconX = left + 9f * u, textX = left + 23f * u;
        vector(context, c, R.drawable.mb_widget_range, iconX, rangeY, 18f * u, WHITE);
        Paint value = text(mbSans(context), 16.5f * u, WHITE);
        String distance = rangeText + unit;
        String percent = fuelPct + "%";
        float total = value.measureText(distance) + value.measureText(percent);
        float avail = w * .415f - textX - 18f * u;
        if (total > avail) value.setTextSize(value.getTextSize() * avail / total);
        value.setStrokeWidth(.28f * u);
        value.setStyle(Paint.Style.FILL_AND_STROKE);
        float base = baseline(value, rangeY);
        c.drawText(distance, textX, base, value);
        float divider = textX + value.measureText(distance) + 9f * u;
        c.drawRect(divider, rangeY - 8f * u, divider + u, rangeY + 8f * u, fillPaint(0x80FFFFFF));
        c.drawText(percent, divider + 9f * u, base, value);

        float lockY = h * .426f;
        int lockColor = locked ? WHITE : 0xFFFF6868;
        vector(context, c, locked ? R.drawable.mb_widget_locked : R.drawable.mb_widget_unlocked,
                iconX, lockY, 19f * u, lockColor);
        Paint status = text(mbSans(context), 13f * u, lockColor);
        String lockText = cn ? (locked ? "已锁止" : "未锁止") : (locked ? "Locked" : "Unlocked");
        c.drawText(lockText, textX, baseline(status, lockY), status);

        Bitmap car = CarPrefs.photo(context, model);
        float bottom = h * (showShortcuts ? .689f : .838f);
        float maxH = h * (showShortcuts ? .435f : .495f);
        float sc = Math.min(w * .575f / car.getWidth(), maxH / car.getHeight());
        float cw = car.getWidth() * sc, ch = car.getHeight() * sc;
        float carLeft = w * .981f - cw;
        drawEllipticalShadow(c, carLeft + cw * .50f, bottom - ch * .08f, cw * .46f, ch * .14f, 150);
        photo(c, car, carLeft, bottom - ch, cw, ch);

        Paint time = text(mbSans(context), 9.7f * u, 0xFFADB3BB);
        time.setTextAlign(Paint.Align.RIGHT);
        String ago = (cn ? "车辆更新于 " : "Vehicle updated ") + elapsed;
        c.drawText(ago, w * .958f, h * (showShortcuts ? .769f : .92f), time);

        if (showShortcuts) {
            float top = h * .805f, mid = (h + top) * .5f;
            c.drawRect(0, top, w, h, fillPaint(Color.BLACK));
            int[] ids = {locked ? R.drawable.mb_widget_lock : R.drawable.mb_widget_unlocked,
                    R.drawable.mb_widget_engine_off, R.drawable.mb_widget_climate,
                    R.drawable.mb_widget_windows, R.drawable.mb_widget_pin};
            boolean[] active = {!locked, engine, climate, windowOpen, found};
            float[] sizes = {locked ? 23f : 17f, 17f, 23f, 23f, 22f};
            for (int i = 0; i < ids.length; i++) {
                if (i > 0) {
                    float x = w * i / 5f;
                    c.drawRect(x, mid - 9f * u, x + Math.max(1f, .65f * u), mid + 9f * u, fillPaint(0x88FFFFFF));
                }
                int color = active[i] ? (i == 0 ? AMBER : 0xFF38BDF8) : WHITE;
                vector(context, c, ids[i], (i + .5f) * w / 5f, mid, sizes[i] * u, color);
            }
        }
        return out;
    }
}
