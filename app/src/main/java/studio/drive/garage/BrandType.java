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
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

final class BrandType {
    private static Typeface bmwBold;
    private static Typeface bmwRegular;
    private static Typeface mbCorpoA;
    private static Typeface mbCorpoSReg;
    private static Typeface mbCorpoSBold;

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

    private static Typeface mbSansBold(Context c) {
        if (mbCorpoSBold == null) mbCorpoSBold = loadFont(c, "fonts/mb_corpo_s_bold.ttf", Typeface.DEFAULT_BOLD);
        return mbCorpoSBold;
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

    private static Paint strokePaint(int color, float strokePx) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(color);
        p.setStrokeWidth(strokePx);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        return p;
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

    // -------------------------------------------------------------------------
    // 1. Official My BMW 6.11.0 4x2 Control Card (6 wireframe icons + car nose)
    // -------------------------------------------------------------------------
    static Bitmap renderBmwControlCard(Context context, CarModel model,
                                       float widthDp, float heightDp,
                                       boolean locked, boolean climate,
                                       boolean flashed, boolean honked, boolean found) {
        float d = clamp(context.getResources().getDisplayMetrics().density, 2f, 3.5f);
        float targetW = clamp(widthDp, 220f, 460f);
        float targetH = clamp(heightDp, 108f, 240f);
        int w = Math.round(targetW * d);
        int h = Math.round(targetH * d);
        float s = Math.min(w / (336f * d), h / (158f * d));
        float u = s * d; // scaled dp

        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);

        Path clip = new Path();
        float radius = 24f * u;
        clip.addRoundRect(new RectF(0, 0, w, h), radius, radius, Path.Direction.CW);
        c.save();
        c.clipPath(clip);

        // Official My BMW cobalt blue vertical gradient
        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setShader(new LinearGradient(0f, 0f, 0f, h,
                new int[]{0xFF1F499D, 0xFF1A4089, 0xFF14336D},
                new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, bg);

        // Subtle vignette/glow behind right car zone
        Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
        glow.setShader(new RadialGradient(w * 0.86f, h * 0.50f, h * 0.80f,
                new int[]{0x286FA6FF, 0x0014336D},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, glow);

        // Right 36%: bold official BMW car nose extending off right edge
        Bitmap car = CarPrefs.photo(context, model);
        float carDrawH = h * 0.72f;
        float carScale = carDrawH / car.getHeight();
        float carDrawW = car.getWidth() * carScale;
        // Position nose at ~64.5% of card width, vertically centered slightly low
        float carLeft = w * 0.645f;
        float carTop = h * 0.175f;
        drawEllipticalShadow(c, carLeft + carDrawW * 0.48f, carTop + carDrawH * 0.90f,
                carDrawW * 0.46f, carDrawH * 0.12f, 165);
        Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        RectF carDst = new RectF(carLeft, carTop, carLeft + carDrawW, carTop + carDrawH);
        c.drawBitmap(car, null, carDst, bp);

        // Left 64%: 2 rows x 3 cols of pure white geometric wireframe icons
        float gridW = w * 0.635f;
        float[] colX = {gridW * 0.19f, gridW * 0.50f, gridW * 0.81f};
        float[] rowY = {h * 0.305f, h * 0.695f};
        float iconR = 16.5f * u;
        float strokeW = Math.max(1.6f, 2.0f * u);
        int white = 0xFFF5F8FF;

        boolean[] active = {
                false,          // lock icon stays clean outline (unlock highlights when open)
                !locked,        // unlock active when unlocked
                climate,        // fan active when ventilation on
                flashed,        // flash active briefly
                honked,         // horn active briefly
                found           // find car active briefly
        };

        for (int i = 0; i < 6; i++) {
            int r = i / 3;
            int col = i % 3;
            float cx = colX[col];
            float cy = rowY[r];
            if (active[i]) {
                int ringFill = (i == 1) ? 0x40FBBF24 : 0x33FFFFFF;
                c.drawCircle(cx, cy, iconR * 1.48f, fillPaint(ringFill));
            }
            int iconColor = (i == 1 && active[i]) ? 0xFFFDE68A : white;
            switch (i) {
                case 0: drawBmwLockIcon(c, cx, cy, iconR, strokeW, iconColor, false); break;
                case 1: drawBmwLockIcon(c, cx, cy, iconR, strokeW, iconColor, true); break;
                case 2: drawBmwFanIcon(c, cx, cy, iconR, strokeW, iconColor); break;
                case 3: drawBmwFlashIcon(c, cx, cy, iconR, strokeW, iconColor); break;
                case 4: drawBmwHornIcon(c, cx, cy, iconR, strokeW, iconColor); break;
                case 5: drawBmwCarFrontIcon(c, cx, cy, iconR, strokeW, iconColor); break;
            }
        }

        c.restore();
        return out;
    }

    private static void drawBmwLockIcon(Canvas c, float cx, float cy, float r, float sw, int color, boolean open) {
        Paint sp = strokePaint(color, sw);
        Paint fp = fillPaint(color);
        RectF body = new RectF(cx - r * 0.62f, cy - r * 0.14f, cx + r * 0.62f, cy + r * 0.72f);
        c.drawRoundRect(body, r * 0.10f, r * 0.10f, sp);
        // Keyhole
        c.drawCircle(cx, cy + r * 0.22f, r * 0.12f, fp);
        Path kh = new Path();
        kh.moveTo(cx - r * 0.06f, cy + r * 0.26f);
        kh.lineTo(cx + r * 0.06f, cy + r * 0.26f);
        kh.lineTo(cx + r * 0.10f, cy + r * 0.50f);
        kh.lineTo(cx - r * 0.10f, cy + r * 0.50f);
        kh.close();
        c.drawPath(kh, fp);
        // Shackle
        Path sh = new Path();
        if (!open) {
            sh.moveTo(cx - r * 0.40f, cy - r * 0.14f);
            sh.lineTo(cx - r * 0.40f, cy - r * 0.50f);
            sh.arcTo(new RectF(cx - r * 0.40f, cy - r * 0.86f, cx + r * 0.40f, cy - r * 0.14f),
                    180f, 180f, false);
            sh.lineTo(cx + r * 0.40f, cy - r * 0.14f);
        } else {
            float sx = cx + r * 0.42f;
            sh.moveTo(sx - r * 0.40f, cy - r * 0.14f);
            sh.lineTo(sx - r * 0.40f, cy - r * 0.50f);
            sh.arcTo(new RectF(sx - r * 0.40f, cy - r * 0.88f, sx + r * 0.40f, cy - r * 0.16f),
                    180f, 180f, false);
            sh.lineTo(sx + r * 0.40f, cy - r * 0.34f);
        }
        c.drawPath(sh, sp);
    }

    private static void drawBmwFanIcon(Canvas c, float cx, float cy, float r, float sw, int color) {
        Paint sp = strokePaint(color, sw);
        c.drawCircle(cx, cy, r * 0.17f, sp);
        for (int i = 0; i < 4; i++) {
            c.save();
            c.translate(cx, cy);
            c.rotate(i * 90f - 18f);
            Path blade = new Path();
            blade.moveTo(0f, -r * 0.18f);
            blade.cubicTo(-r * 0.28f, -r * 0.58f, -r * 0.16f, -r * 0.92f, r * 0.20f, -r * 0.84f);
            blade.cubicTo(r * 0.48f, -r * 0.76f, r * 0.42f, -r * 0.34f, r * 0.17f, -r * 0.14f);
            c.drawPath(blade, sp);
            c.restore();
        }
    }

    private static void drawBmwFlashIcon(Canvas c, float cx, float cy, float r, float sw, int color) {
        Paint sp = strokePaint(color, sw);
        // D-shaped lamp housing on right
        Path lamp = new Path();
        float lx = cx + r * 0.08f;
        lamp.moveTo(lx, cy - r * 0.58f);
        lamp.lineTo(lx, cy + r * 0.58f);
        lamp.cubicTo(cx + r * 0.98f, cy + r * 0.54f, cx + r * 0.98f, cy - r * 0.54f, lx, cy - r * 0.58f);
        c.drawPath(lamp, sp);
        // 5 horizontal crisp beams on left
        for (int i = -2; i <= 2; i++) {
            float y = cy + i * r * 0.26f;
            float xStart = (Math.abs(i) == 2) ? cx - r * 0.72f : cx - r * 0.86f;
            c.drawLine(xStart, y, cx - r * 0.18f, y, sp);
        }
    }

    private static void drawBmwHornIcon(Canvas c, float cx, float cy, float r, float sw, int color) {
        Paint sp = strokePaint(color, sw);
        // Bugle cone
        Path horn = new Path();
        horn.moveTo(cx - r * 0.90f, cy - r * 0.24f);
        horn.lineTo(cx - r * 0.90f, cy + r * 0.18f);
        c.drawPath(horn, sp);
        Path body = new Path();
        body.moveTo(cx - r * 0.90f, cy - r * 0.10f);
        body.lineTo(cx + r * 0.16f, cy - r * 0.10f);
        body.cubicTo(cx + r * 0.52f, cy - r * 0.10f, cx + r * 0.72f, cy - r * 0.42f, cx + r * 0.84f, cy - r * 0.54f);
        body.lineTo(cx + r * 0.84f, cy + r * 0.42f);
        body.cubicTo(cx + r * 0.72f, cy + r * 0.30f, cx + r * 0.52f, cy + r * 0.04f, cx + r * 0.16f, cy + r * 0.04f);
        body.lineTo(cx - r * 0.90f, cy + r * 0.04f);
        c.drawPath(body, sp);
        // Lower loop
        RectF loop = new RectF(cx - r * 0.48f, cy + r * 0.04f, cx + r * 0.20f, cy + r * 0.46f);
        c.drawArc(loop, 0f, 180f, false, sp);
    }

    private static void drawBmwCarFrontIcon(Canvas c, float cx, float cy, float r, float sw, int color) {
        Paint sp = strokePaint(color, sw);
        Paint fp = fillPaint(color);
        // Roof & hood silhouette
        Path body = new Path();
        body.moveTo(cx - r * 0.68f, cy - r * 0.04f);
        body.lineTo(cx - r * 0.44f, cy - r * 0.56f);
        body.quadTo(cx, cy - r * 0.66f, cx + r * 0.44f, cy - r * 0.56f);
        body.lineTo(cx + r * 0.68f, cy - r * 0.04f);
        body.lineTo(cx + r * 0.80f, cy + r * 0.10f);
        body.lineTo(cx + r * 0.80f, cy + r * 0.48f);
        body.lineTo(cx - r * 0.80f, cy + r * 0.48f);
        body.lineTo(cx - r * 0.80f, cy + r * 0.10f);
        body.close();
        c.drawPath(body, sp);
        // Windshield base line
        c.drawLine(cx - r * 0.66f, cy - r * 0.04f, cx + r * 0.66f, cy - r * 0.04f, sp);
        // Mirrors
        c.drawLine(cx - r * 0.64f, cy - r * 0.14f, cx - r * 0.88f, cy - r * 0.18f, sp);
        c.drawLine(cx + r * 0.64f, cy - r * 0.14f, cx + r * 0.88f, cy - r * 0.18f, sp);
        // Wheels
        c.drawRoundRect(new RectF(cx - r * 0.78f, cy + r * 0.48f, cx - r * 0.48f, cy + r * 0.68f), r * 0.06f, r * 0.06f, fp);
        c.drawRoundRect(new RectF(cx + r * 0.48f, cy + r * 0.48f, cx + r * 0.78f, cy + r * 0.68f), r * 0.06f, r * 0.06f, fp);
        // Twin kidney grilles
        c.drawRoundRect(new RectF(cx - r * 0.22f, cy + r * 0.14f, cx - r * 0.03f, cy + r * 0.34f), r * 0.05f, r * 0.05f, sp);
        c.drawRoundRect(new RectF(cx + r * 0.03f, cy + r * 0.14f, cx + r * 0.22f, cy + r * 0.34f), r * 0.05f, r * 0.05f, sp);
        // Headlights
        c.drawLine(cx - r * 0.62f, cy + r * 0.18f, cx - r * 0.38f, cy + r * 0.22f, sp);
        c.drawLine(cx + r * 0.62f, cy + r * 0.18f, cx + r * 0.38f, cy + r * 0.22f, sp);
    }

    // -------------------------------------------------------------------------
    // 2. Official My BMW 6.11.0 Blue Overview Card (4x2 condensed of official 4x4)
    // -------------------------------------------------------------------------
    static Bitmap renderBmwOverviewCard(Context context, CarModel model,
                                        float widthDp, float heightDp,
                                        boolean cn, boolean locked,
                                        int fuelPct, String rangeText, String unit,
                                        long updatedMs) {
        float d = clamp(context.getResources().getDisplayMetrics().density, 2f, 3.5f);
        float targetW = clamp(widthDp, 220f, 460f);
        float targetH = clamp(heightDp, 118f, 260f);
        int w = Math.round(targetW * d);
        int h = Math.round(targetH * d);
        float s = Math.min(w / (336f * d), h / (168f * d));
        float u = s * d;

        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);

        Path clip = new Path();
        clip.addRoundRect(new RectF(0, 0, w, h), 24f * u, 24f * u, Path.Direction.CW);
        c.save();
        c.clipPath(clip);

        // Cobalt blue gradient matching official 4x4 overview
        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setShader(new LinearGradient(0f, 0f, w, h,
                new int[]{0xFF1A3A7A, 0xFF204A98, 0xFF14316B},
                new float[]{0f, 0.48f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, bg);

        Paint topGlow = new Paint(Paint.ANTI_ALIAS_FLAG);
        topGlow.setShader(new RadialGradient(w * 0.30f, h * 0.35f, w * 0.65f,
                new int[]{0x2E4A84E8, 0x0014316B},
                new float[]{0f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, topGlow);

        // Top row: model name left, timestamp right
        Paint titleP = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        titleP.setTypeface(bmwBold(context));
        titleP.setTextSize(13.5f * u);
        titleP.setColor(0xFFFFFFFF);
        c.drawText(CarPrefs.displayName(context, model, cn), w * 0.052f, h * 0.145f, titleP);

        String dateStr = new SimpleDateFormat("yyyy/M/d H:mm", Locale.US).format(new Date(updatedMs));
        Paint dateP = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        dateP.setTypeface(bmwReg(context));
        dateP.setTextSize(10.5f * u);
        dateP.setColor(0xFFB8CFE8);
        dateP.setTextAlign(Paint.Align.RIGHT);
        c.drawText(dateStr, w * 0.948f, h * 0.142f, dateP);

        // Top-right mini status shield + lock icons (matching official 4x4)
        float icoY = h * 0.235f;
        float icoR = 7.4f * u;
        float icoSw = Math.max(1.2f, 1.4f * u);
        drawBmwShieldIcon(c, w * 0.864f, icoY, icoR, icoSw, locked ? 0xFFF2F6FF : 0xFFFDE68A, locked);
        drawBmwLockIcon(c, w * 0.924f, icoY, icoR, icoSw, locked ? 0xFFF2F6FF : 0xFFFDE68A, !locked);

        // Huge bold 2-line ALL GOOD behind the car
        Paint heroP = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        heroP.setTypeface(bmwBold(context));
        heroP.setTextSize(36f * u);
        heroP.setColor(locked ? 0xFFFFFFFF : 0xFFFDE68A);
        heroP.setLetterSpacing(-0.02f);
        String line1 = locked ? "ALL" : "CHECK";
        String line2 = locked ? "GOOD" : "LOCK";
        c.drawText(line1, w * 0.048f, h * 0.425f, heroP);
        c.drawText(line2, w * 0.048f, h * 0.625f, heroP);

        // Center-right: real official 3/4 BMW studio cutout overlapping right edge of GOOD
        Bitmap car = CarPrefs.photo(context, model);
        float maxW = w * 0.62f;
        float maxH = h * 0.40f;
        float sc = Math.min(maxW / car.getWidth(), maxH / car.getHeight());
        float cw = car.getWidth() * sc;
        float ch = car.getHeight() * sc;
        float cxLeft = w * 0.935f - cw;
        float cyTop = h * 0.672f - ch;
        drawEllipticalShadow(c, cxLeft + cw * 0.50f, cyTop + ch * 0.90f, cw * 0.48f, ch * 0.14f, 160);
        c.drawBitmap(car, null, new RectF(cxLeft, cyTop, cxLeft + cw, cyTop + ch),
                new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG));

        // Bottom frosted glass status card
        RectF glass = new RectF(w * 0.044f, h * 0.695f, w * 0.956f, h * 0.942f);
        c.drawRoundRect(glass, 11f * u, 11f * u, fillPaint(0x28FFFFFF));

        // Official 45-deg slanted-right-tip progress bar
        float barL = glass.left + 12f * u;
        float barR = glass.right - 12f * u;
        float barTop = glass.top + 8.5f * u;
        float barH = Math.max(2.5f, 3.2f * u);
        float barBot = barTop + barH;
        c.drawRect(barL, barTop, barR, barBot, fillPaint(0x3DFFFFFF));
        float frac = clamp(fuelPct / 100f, 0.02f, 1f);
        float fillR = barL + (barR - barL) * frac;
        float slant = Math.min(barH * 1.15f, fillR - barL);
        Path fp = new Path();
        fp.moveTo(barL, barTop);
        fp.lineTo(fillR, barTop);
        fp.lineTo(fillR - slant, barBot);
        fp.lineTo(barL, barBot);
        fp.close();
        c.drawPath(fp, fillPaint(0xFFFFFFFF));

        // Glass row bottom: icon + label left, "76 % / 485 km" right
        float rowMid = glass.top + glass.height() * 0.65f;
        drawFuelPumpIcon(c, barL + 6f * u, rowMid, 6.2f * u, Math.max(1.1f, 1.3f * u), 0xFFEAF2FF);
        Paint lblP = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        lblP.setTypeface(bmwReg(context));
        lblP.setTextSize(10.8f * u);
        lblP.setColor(0xFFEAF2FF);
        Paint.FontMetrics lfm = lblP.getFontMetrics();
        float lblBase = rowMid - (lfm.ascent + lfm.descent) * 0.5f;
        c.drawText(cn ? "剩余油量" : "Fuel level", barL + 16.5f * u, lblBase, lblP);

        // Right metrics built right-to-left for exact baseline alignment
        Paint numP = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        numP.setTypeface(bmwBold(context));
        numP.setTextSize(16.0f * u);
        numP.setColor(0xFFFFFFFF);
        Paint unitP = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        unitP.setTypeface(bmwReg(context));
        unitP.setTextSize(10.8f * u);
        unitP.setColor(0xFFDCE8FA);
        Paint.FontMetrics nfm = numP.getFontMetrics();
        float mBase = rowMid - (nfm.ascent + nfm.descent) * 0.46f;

        String p1 = String.valueOf(fuelPct);
        String p2 = " % / ";
        String p3 = rangeText;
        String p4 = " " + unit;
        float totalW = numP.measureText(p1) + unitP.measureText(p2) + numP.measureText(p3) + unitP.measureText(p4);
        float mx = barR - totalW;
        c.drawText(p1, mx, mBase, numP); mx += numP.measureText(p1);
        c.drawText(p2, mx, mBase, unitP); mx += unitP.measureText(p2);
        c.drawText(p3, mx, mBase, numP); mx += numP.measureText(p3);
        c.drawText(p4, mx, mBase, unitP);

        c.restore();
        return out;
    }

    private static void drawBmwShieldIcon(Canvas c, float cx, float cy, float r, float sw, int color, boolean ok) {
        Paint sp = strokePaint(color, sw);
        Path sh = new Path();
        sh.moveTo(cx, cy - r * 0.85f);
        sh.lineTo(cx + r * 0.68f, cy - r * 0.56f);
        sh.lineTo(cx + r * 0.68f, cy + r * 0.02f);
        sh.cubicTo(cx + r * 0.68f, cy + r * 0.46f, cx + r * 0.34f, cy + r * 0.72f, cx, cy + r * 0.88f);
        sh.cubicTo(cx - r * 0.34f, cy + r * 0.72f, cx - r * 0.68f, cy + r * 0.46f, cx - r * 0.68f, cy + r * 0.02f);
        sh.lineTo(cx - r * 0.68f, cy - r * 0.56f);
        sh.close();
        c.drawPath(sh, sp);
        if (ok) {
            c.drawLine(cx - r * 0.28f, cy - r * 0.24f, cx + r * 0.28f, cy + r * 0.28f, sp);
            c.drawLine(cx + r * 0.28f, cy - r * 0.24f, cx - r * 0.28f, cy + r * 0.28f, sp);
        } else {
            c.drawLine(cx, cy - r * 0.34f, cx, cy + r * 0.14f, sp);
            c.drawCircle(cx, cy + r * 0.40f, r * 0.07f, fillPaint(color));
        }
    }

    private static void drawFuelPumpIcon(Canvas c, float cx, float cy, float r, float sw, int color) {
        Paint sp = strokePaint(color, sw);
        c.drawRoundRect(new RectF(cx - r * 0.62f, cy - r * 0.82f, cx + r * 0.30f, cy + r * 0.82f),
                r * 0.12f, r * 0.12f, sp);
        c.drawRect(cx - r * 0.44f, cy - r * 0.60f, cx + r * 0.12f, cy - r * 0.14f, sp);
        Path hose = new Path();
        hose.moveTo(cx + r * 0.30f, cy - r * 0.26f);
        hose.lineTo(cx + r * 0.62f, cy - r * 0.26f);
        hose.lineTo(cx + r * 0.62f, cy + r * 0.50f);
        hose.quadTo(cx + r * 0.62f, cy + r * 0.72f, cx + r * 0.42f, cy + r * 0.72f);
        c.drawPath(hose, sp);
        c.drawLine(cx - r * 0.78f, cy + r * 0.82f, cx + r * 0.46f, cy + r * 0.82f, sp);
    }

    // -------------------------------------------------------------------------
    // 3. Official Mercedes-Benz China 4x2 Spotlight Card (+ optional bar)
    // -------------------------------------------------------------------------
    static Bitmap renderBenzCard(Context context, CarModel model,
                                 float widthDp, float heightDp,
                                 boolean cn, boolean showShortcuts,
                                 boolean locked, boolean engine, boolean climate,
                                 boolean windowOpen, boolean found,
                                 int fuelPct, String rangeText, String unit,
                                 String updatedAgoText) {
        float d = clamp(context.getResources().getDisplayMetrics().density, 2f, 3.5f);
        float targetW = clamp(widthDp, 220f, 460f);
        float targetH = clamp(heightDp, 120f, 270f);
        int w = Math.round(targetW * d);
        int h = Math.round(targetH * d);
        float s = Math.min(w / (336f * d), h / (190f * d));
        float u = s * d;

        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);

        Path clip = new Path();
        clip.addRoundRect(new RectF(0, 0, w, h), 24f * u, 24f * u, Path.Direction.CW);
        c.save();
        c.clipPath(clip);

        // Official Mercedes-Benz / Maybach spotlight background (978x555)
        Bitmap bg = mbBg(context, model, showShortcuts);
        c.drawBitmap(bg, null, new RectF(0, 0, w, h),
                new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG));

        // Top-left Condensed Serif model name (NO three-pointed star badge)
        String title = CarPrefs.displayName(context, model, cn);
        Paint titleP = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        titleP.setTypeface(mbSerif(context));
        titleP.setTextSize(23.5f * u);
        titleP.setColor(0xFFFFFFFF);
        float maxTitleW = w * 0.72f;
        float tw = titleP.measureText(title);
        if (tw > maxTitleW && tw > 0f) {
            titleP.setTextScaleX(Math.max(0.72f, maxTitleW / tw));
        }
        c.drawText(title, w * 0.056f, h * 0.215f, titleP);

        // Top-right thin circular refresh icon
        drawMbRefreshIcon(c, w * 0.916f, h * 0.165f, 8.2f * u, Math.max(1.2f, 1.55f * u), 0xE6FFFFFF);

        // Left telemetry: minimal pin icon + range | fuel% (NO progress bar)
        float telY = h * 0.355f;
        float leftX = w * 0.056f;
        drawMbPinIcon(c, leftX + 5.5f * u, telY, 6.2f * u, Math.max(1.1f, 1.35f * u), 0xF0FFFFFF);

        Paint telP = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        telP.setTypeface(mbSans(context));
        telP.setTextSize(14.5f * u);
        telP.setColor(0xF5FFFFFF);
        Paint.FontMetrics tfm = telP.getFontMetrics();
        float telBase = telY - (tfm.ascent + tfm.descent) * 0.5f;

        float tx = leftX + 16.5f * u;
        String rangePart = rangeText + unit;
        c.drawText(rangePart, tx, telBase, telP);
        tx += telP.measureText(rangePart) + 8f * u;
        c.drawLine(tx, telY - 6.5f * u, tx, telY + 6.5f * u, strokePaint(0x70FFFFFF, Math.max(1f, 1f * u)));
        tx += 8f * u;
        c.drawText(fuelPct + "%", tx, telBase, telP);

        // Subtle second line: lock status
        float lockY = h * 0.495f;
        int lockCol = locked ? 0xFFD0D8E4 : 0xFFF59E0B;
        drawBmwLockIcon(c, leftX + 5.5f * u, lockY, 5.4f * u, Math.max(1.0f, 1.15f * u), lockCol, !locked);
        Paint subP = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        subP.setTypeface(mbSans(context));
        subP.setTextSize(10.8f * u);
        subP.setColor(lockCol);
        Paint.FontMetrics sfm = subP.getFontMetrics();
        float subBase = lockY - (sfm.ascent + sfm.descent) * 0.5f;
        String lockStr = cn ? (locked ? "已锁止" : "未锁止") : (locked ? "Locked" : "Unlocked");
        c.drawText(lockStr, leftX + 16.5f * u, subBase, subP);

        // Car cutout on right spotlight floor (all 3 Mercedes cutouts naturally face front-right)
        Bitmap car = CarPrefs.photo(context, model);
        float boxL = showShortcuts ? w * 0.37f : w * 0.35f;
        float boxR = w * 0.965f;
        float boxT = showShortcuts ? h * 0.25f : h * 0.32f;
        float boxB = showShortcuts ? h * 0.725f : h * 0.875f;
        float sc = Math.min((boxR - boxL) / car.getWidth(), (boxB - boxT) / car.getHeight());
        float cw = car.getWidth() * sc;
        float ch = car.getHeight() * sc;
        float cLeft = boxR - cw;
        float cTop = boxB - ch;
        drawEllipticalShadow(c, cLeft + cw * 0.50f, cTop + ch * 0.92f, cw * 0.46f, ch * 0.14f, 185);
        c.drawBitmap(car, null, new RectF(cLeft, cTop, cLeft + cw, cTop + ch),
                new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG));

        // Bottom-right updated timestamp
        Paint timeP = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        timeP.setTypeface(mbSans(context));
        timeP.setTextSize(9.2f * u);
        timeP.setColor(0xFFA8B2C0);
        timeP.setTextAlign(Paint.Align.RIGHT);
        String ago = cn ? ("车辆更新于 " + updatedAgoText) : ("Vehicle updated " + updatedAgoText);
        c.drawText(ago, w * 0.946f, showShortcuts ? h * 0.772f : h * 0.935f, timeP);

        // Optional pure-black bottom hairline shortcut bar (matching official large widget)
        if (showShortcuts) {
            float barTop = h * 0.805f;
            float barMid = (barTop + h) * 0.5f;
            c.drawRect(0, barTop, w, h, fillPaint(0xF5000000));
            c.drawLine(0, barTop, w, barTop, strokePaint(0x22FFFFFF, Math.max(1f, 0.8f * u)));

            float colW = w / 5f;
            float divHalf = (h - barTop) * 0.22f;
            Paint divP = strokePaint(0x3DFFFFFF, Math.max(1f, 0.9f * u));
            for (int i = 1; i < 5; i++) {
                float dx = colW * i;
                c.drawLine(dx, barMid - divHalf, dx, barMid + divHalf, divP);
            }

            float ir = 8.2f * u;
            float isw = Math.max(1.2f, 1.4f * u);
            int idleCol = 0xFFF2F5FA;
            int activeCol = 0xFF38BDF8;
            int warnCol = 0xFFF59E0B;

            drawBmwLockIcon(c, colW * 0.5f, barMid, ir, isw, locked ? idleCol : warnCol, !locked);
            drawMbPowerIcon(c, colW * 1.5f, barMid, ir, isw, engine ? activeCol : idleCol);
            drawMbTempIcon(c, colW * 2.5f, barMid, ir, isw, climate ? activeCol : idleCol);
            drawMbWindowIcon(c, colW * 3.5f, barMid, ir, isw, windowOpen ? activeCol : idleCol);
            drawMbPinIcon(c, colW * 4.5f, barMid, ir, isw, found ? activeCol : idleCol);
        }

        c.restore();
        return out;
    }

    private static void drawMbRefreshIcon(Canvas c, float cx, float cy, float r, float sw, int color) {
        Paint sp = strokePaint(color, sw);
        RectF oval = new RectF(cx - r, cy - r, cx + r, cy + r);
        c.drawArc(oval, 200f, 130f, false, sp);
        c.drawArc(oval, 20f, 130f, false, sp);
        // Tiny arrowheads
        Path a1 = new Path();
        a1.moveTo(cx + r * 0.68f, cy - r * 0.72f);
        a1.lineTo(cx + r * 0.92f, cy - r * 0.36f);
        a1.lineTo(cx + r * 0.52f, cy - r * 0.34f);
        c.drawPath(a1, sp);
        Path a2 = new Path();
        a2.moveTo(cx - r * 0.68f, cy + r * 0.72f);
        a2.lineTo(cx - r * 0.92f, cy + r * 0.36f);
        a2.lineTo(cx - r * 0.52f, cy + r * 0.34f);
        c.drawPath(a2, sp);
    }

    private static void drawMbPinIcon(Canvas c, float cx, float cy, float r, float sw, int color) {
        Paint sp = strokePaint(color, sw);
        Path pin = new Path();
        pin.moveTo(cx, cy + r * 0.88f);
        pin.cubicTo(cx - r * 0.72f, cy + r * 0.16f, cx - r * 0.68f, cy - r * 0.82f, cx, cy - r * 0.82f);
        pin.cubicTo(cx + r * 0.68f, cy - r * 0.82f, cx + r * 0.72f, cy + r * 0.16f, cx, cy + r * 0.88f);
        c.drawPath(pin, sp);
        c.drawCircle(cx, cy - r * 0.18f, r * 0.24f, sp);
    }

    private static void drawMbPowerIcon(Canvas c, float cx, float cy, float r, float sw, int color) {
        Paint sp = strokePaint(color, sw);
        c.drawArc(new RectF(cx - r * 0.76f, cy - r * 0.68f, cx + r * 0.76f, cy + r * 0.84f),
                305f, 290f, false, sp);
        c.drawLine(cx, cy - r * 0.88f, cx, cy - r * 0.02f, sp);
    }

    private static void drawMbTempIcon(Canvas c, float cx, float cy, float r, float sw, int color) {
        Paint sp = strokePaint(color, sw);
        for (int i = -1; i <= 1; i++) {
            float x = cx + i * r * 0.48f;
            Path w = new Path();
            w.moveTo(x, cy + r * 0.56f);
            w.cubicTo(x - r * 0.18f, cy + r * 0.16f, x + r * 0.18f, cy - r * 0.18f, x, cy - r * 0.60f);
            c.drawPath(w, sp);
        }
        c.drawLine(cx - r * 0.66f, cy + r * 0.78f, cx + r * 0.66f, cy + r * 0.78f, sp);
    }

    private static void drawMbWindowIcon(Canvas c, float cx, float cy, float r, float sw, int color) {
        Paint sp = strokePaint(color, sw);
        Path p = new Path();
        p.moveTo(cx - r * 0.70f, cy + r * 0.72f);
        p.lineTo(cx - r * 0.70f, cy - r * 0.16f);
        p.lineTo(cx - r * 0.22f, cy - r * 0.72f);
        p.lineTo(cx + r * 0.70f, cy - r * 0.72f);
        p.lineTo(cx + r * 0.70f, cy + r * 0.72f);
        p.close();
        c.drawPath(p, sp);
        c.drawLine(cx - r * 0.70f, cy + r * 0.12f, cx + r * 0.70f, cy + r * 0.12f, sp);
    }
}
