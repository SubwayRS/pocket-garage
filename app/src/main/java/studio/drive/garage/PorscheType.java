package studio.drive.garage;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;

final class PorscheType {
    static final int WEIGHT_REGULAR = 0;
    static final int WEIGHT_SEMIBOLD = 1;
    static final int WEIGHT_THIN = 2;

    private static final Typeface[] cache = new Typeface[3];

    private static Typeface font(Context context, int weight) {
        int idx = Math.max(0, Math.min(2, weight));
        if (cache[idx] == null) {
            String asset = idx == WEIGHT_SEMIBOLD ? "fonts/porsche_next_semibold.otf"
                    : idx == WEIGHT_THIN ? "fonts/porsche_next_thin.otf"
                    : "fonts/porsche_next_regular.otf";
            try {
                cache[idx] = Typeface.createFromAsset(context.getAssets(), asset);
            } catch (Throwable ignored) {
                cache[idx] = Typeface.SANS_SERIF;
            }
        }
        return cache[idx];
    }

    private static Paint makePaint(Context context, int weight, float textSizePx, int color, Paint.Align align) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG | Paint.LINEAR_TEXT_FLAG);
        p.setTypeface(font(context, weight));
        p.setTextSize(textSizePx);
        p.setColor(color);
        p.setTextAlign(align);
        return p;
    }

    static Bitmap renderLine(Context context, String text, float textSizeDp, int color, int weight,
                             float boxWidthDp, float boxHeightDp, Paint.Align align) {
        float d = context.getResources().getDisplayMetrics().density;
        float sizePx = Math.max(8f, textSizeDp * d);
        Paint p = makePaint(context, weight, sizePx, color, align);

        int h = Math.max(12, Math.round(boxHeightDp * d));
        float measured = p.measureText(text);
        int w;
        if (boxWidthDp <= 0f) {
            w = Math.max(12, (int) Math.ceil(measured) + Math.round(4f * d));
        } else {
            w = Math.max(12, Math.round(boxWidthDp * d));
            float avail = w - 2f * d;
            if (measured > avail && measured > 0f) {
                p.setTextScaleX(Math.max(0.70f, avail / measured));
            }
        }

        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint.FontMetrics fm = p.getFontMetrics();
        float baseline = h * 0.5f - (fm.ascent + fm.descent) * 0.5f;
        float x = align == Paint.Align.CENTER ? w * 0.5f
                : align == Paint.Align.RIGHT ? w - d
                : 0f;
        c.drawText(text, x, baseline, p);
        return bmp;
    }

    static Bitmap renderStatsBlock(Context context, String[] labels, String[] values, String[] units,
                                   float blockWidthDp, float blockHeightDp,
                                   float labelDp, float valueDp, float unitDp,
                                   int labelColor, int valueColor, int unitColor) {
        float d = context.getResources().getDisplayMetrics().density;
        int w = Math.max(60, Math.round(blockWidthDp * d));
        int h = Math.max(40, Math.round(blockHeightDp * d));

        Paint lp = makePaint(context, WEIGHT_REGULAR, labelDp * d, labelColor, Paint.Align.LEFT);
        Paint vp = makePaint(context, WEIGHT_REGULAR, valueDp * d, valueColor, Paint.Align.RIGHT);
        Paint up = makePaint(context, WEIGHT_REGULAR, unitDp * d, unitColor, Paint.Align.LEFT);

        float unitColW = Math.max(up.measureText("km"), up.measureText("mi")) + 2f * d;
        float unitX = w - unitColW;
        float valueRightX = unitX - 4.5f * d;

        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint.FontMetrics vfm = vp.getFontMetrics();
        float[] centers = {0.18f, 0.50f, 0.82f};

        for (int i = 0; i < 3; i++) {
            float cy = h * centers[i];
            float baseline = cy - (vfm.ascent + vfm.descent) * 0.5f;
            c.drawText(labels[i], 0f, baseline, lp);
            c.drawText(values[i], valueRightX, baseline, vp);
            c.drawText(units[i], unitX, baseline, up);
        }
        return bmp;
    }

    static Bitmap renderOdometer(Context context, String value, String unit,
                                 float valueDp, float unitDp,
                                 int valueColor, int unitColor, float heightDp) {
        float d = context.getResources().getDisplayMetrics().density;
        Paint vp = makePaint(context, WEIGHT_REGULAR, valueDp * d, valueColor, Paint.Align.LEFT);
        Paint up = makePaint(context, WEIGHT_REGULAR, unitDp * d, unitColor, Paint.Align.LEFT);

        float vw = vp.measureText(value);
        float gap = 3.5f * d;
        float uw = up.measureText(unit);
        int w = Math.max(24, (int) Math.ceil(vw + gap + uw) + Math.round(2f * d));
        int h = Math.max(12, Math.round(heightDp * d));

        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint.FontMetrics vfm = vp.getFontMetrics();
        float baseline = h * 0.5f - (vfm.ascent + vfm.descent) * 0.5f;
        c.drawText(value, 0f, baseline, vp);
        c.drawText(unit, vw + gap, baseline, up);
        return bmp;
    }

    static Bitmap renderRemoteMetrics(Context context, String energy, String range, String unit,
                                      float widthDp, float heightDp, float numDp, float unitDp,
                                      int numColor, int unitColor, int dividerColor) {
        float d = context.getResources().getDisplayMetrics().density;
        int w = Math.max(80, Math.round(widthDp * d));
        int h = Math.max(24, Math.round(heightDp * d));

        Paint np = makePaint(context, WEIGHT_REGULAR, numDp * d, numColor, Paint.Align.LEFT);
        Paint up = makePaint(context, WEIGHT_REGULAR, unitDp * d, unitColor, Paint.Align.LEFT);
        Paint dp = new Paint(Paint.ANTI_ALIAS_FLAG);
        dp.setColor(dividerColor);
        dp.setStrokeWidth(Math.max(1f, 1.1f * d));

        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint.FontMetrics nfm = np.getFontMetrics();
        float baseline = h * 0.52f - (nfm.ascent + nfm.descent) * 0.5f;

        float spacing = h / 36f;
        float x = 0f;
        c.drawText(energy, x, baseline, np);
        x += np.measureText(energy) + 4f * spacing;
        c.drawText("%", x, baseline, up);
        x += up.measureText("%") + 12f * spacing;

        float divTop = h * 0.30f;
        float divBot = h * 0.75f;
        c.drawLine(x, divTop, x, divBot, dp);
        x += 12f * spacing;

        c.drawText(range, x, baseline, np);
        x += np.measureText(range) + 4f * spacing;
        c.drawText(unit, x, baseline, up);

        return bmp;
    }
}
