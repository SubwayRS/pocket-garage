package studio.drive.garage;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;

final class CarPrefs {
    private static final Bitmap[] photos = new Bitmap[CarModel.values().length];
    private static final Bitmap[] shadowed = new Bitmap[CarModel.values().length * 2];

    static SharedPreferences display(Context context) {
        return context.getSharedPreferences("display", Context.MODE_PRIVATE);
    }

    static boolean isDark(Context context) {
        return display(context).getBoolean("dark", true);
    }

    static void setDark(Context context, boolean dark) {
        display(context).edit().putBoolean("dark", dark).apply();
        redrawEverything(context);
    }

    static boolean isMetric(Context context) {
        return display(context).getBoolean("metric", true);
    }

    static void setMetric(Context context, boolean metric) {
        display(context).edit().putBoolean("metric", metric).apply();
        redrawEverything(context);
    }

    static boolean showCompactControls(Context context) {
        return display(context).getBoolean("compact_controls", false);
    }

    static void setShowCompactControls(Context context, boolean show) {
        display(context).edit().putBoolean("compact_controls", show).apply();
        redrawEverything(context);
    }

    static boolean showBenzShortcuts(Context context) {
        return display(context).getBoolean("benz_shortcuts", false);
    }

    static void setShowBenzShortcuts(Context context, boolean show) {
        display(context).edit().putBoolean("benz_shortcuts", show).apply();
        redrawEverything(context);
    }

    // Legacy Porsche helpers (kept for full compatibility with CarWidget & RemoteWidget)
    static SharedPreferences prefs(Context context, boolean electric) {
        return prefs(context, electric ? CarModel.TAYCAN : CarModel.CARRERA);
    }

    static String defaultModel(boolean electric) {
        return electric ? "Taycan" : "911 Carrera S";
    }

    static String name(Context context, boolean electric, boolean cn) {
        return displayName(context, electric ? CarModel.TAYCAN : CarModel.CARRERA, cn);
    }

    static String statusTitle(Context context, boolean electric) {
        CarModel m = electric ? CarModel.TAYCAN : CarModel.CARRERA;
        String custom = prefs(context, m).getString("name", "").trim();
        return custom.isEmpty() ? m.label : custom;
    }

    static int energy(Context context, boolean electric) {
        return energy(context, electric ? CarModel.TAYCAN : CarModel.CARRERA);
    }

    static int rangeKm(Context context, boolean electric) {
        return rangeKm(context, electric ? CarModel.TAYCAN : CarModel.CARRERA);
    }

    static int mileageKm(Context context, boolean electric) {
        return mileageKm(context, electric ? CarModel.TAYCAN : CarModel.CARRERA);
    }

    static String formatRange(Context context, boolean electric, boolean cn) {
        return formatRange(context, electric ? CarModel.TAYCAN : CarModel.CARRERA, cn);
    }

    static String formatMileage(Context context, boolean electric, boolean cn) {
        return formatMileage(context, electric ? CarModel.TAYCAN : CarModel.CARRERA, cn);
    }

    static long updatedTimestamp(Context context, boolean electric) {
        return updatedTimestamp(context, electric ? CarModel.TAYCAN : CarModel.CARRERA);
    }

    static Bitmap photo(Context context, boolean electric) {
        return photo(context, electric ? CarModel.TAYCAN : CarModel.CARRERA);
    }

    static Bitmap photoWithShadow(Context context, boolean electric, boolean dark) {
        return photoWithShadow(context, electric ? CarModel.TAYCAN : CarModel.CARRERA, dark);
    }

    static void saveCustom(Context context, boolean electric, String name, int energy, int rangeKm, int mileageKm) {
        saveCustom(context, electric ? CarModel.TAYCAN : CarModel.CARRERA, name, energy, rangeKm, mileageKm);
    }

    static void redrawAll(Context context, boolean electric) {
        redrawModel(context, electric ? CarModel.TAYCAN : CarModel.CARRERA);
    }

    // Generic CarModel helpers
    static SharedPreferences prefs(Context context, CarModel model) {
        return context.getSharedPreferences(model.key, Context.MODE_PRIVATE);
    }

    static String displayName(Context context, CarModel model, boolean cn) {
        String custom = prefs(context, model).getString("name", "").trim();
        if (!custom.isEmpty()) return custom;
        return cn ? model.defaultCn : model.defaultEn;
    }

    static int energy(Context context, CarModel model) {
        return Math.max(0, Math.min(100, prefs(context, model).getInt("energy", model.defaultEnergy)));
    }

    static int rangeKm(Context context, CarModel model) {
        return Math.max(0, prefs(context, model).getInt("range_km", model.defaultRangeKm));
    }

    static int mileageKm(Context context, CarModel model) {
        return Math.max(0, prefs(context, model).getInt("mileage_km", model.defaultMileageKm));
    }

    static String formatRange(Context context, CarModel model, boolean cn) {
        int km = rangeKm(context, model);
        return String.valueOf(cn ? km : Math.round(km * 0.621371));
    }

    static String formatMileage(Context context, CarModel model, boolean cn) {
        int km = mileageKm(context, model);
        return String.valueOf(cn ? km : Math.round(km * 0.621371));
    }

    static long updatedTimestamp(Context context, CarModel model) {
        SharedPreferences p = prefs(context, model);
        long now = System.currentTimeMillis();
        long updated = p.getLong("updated", 0);
        if (updated == 0) {
            updated = now;
            p.edit().putLong("updated", now).apply();
        }
        return updated;
    }

    static String elapsed(long minutes, boolean cn) {
        if (minutes < 1) return cn ? "刚刚" : "Just now";
        if (minutes < 60) return minutes + (cn ? " 分钟前" : minutes == 1 ? " min ago" : " mins ago");
        long hours = minutes / 60;
        if (hours < 24) return hours + (cn ? " 小时前" : hours == 1 ? " hour ago" : " hours ago");
        long days = hours / 24;
        return days + (cn ? " 天前" : days == 1 ? " day ago" : " days ago");
    }

    static Bitmap photo(Context context, CarModel model) {
        int idx = model.ordinal();
        if (photos[idx] == null) {
            Bitmap source = BitmapFactory.decodeResource(context.getResources(), model.photoRes);
            if (model == CarModel.TAYCAN) {
                Rect f = new Rect(24, 92, 800, 478);
                photos[idx] = Bitmap.createBitmap(source, f.left, f.top, f.width(), f.height());
            } else if (model == CarModel.CARRERA) {
                Rect f = new Rect(98, 129, 1065, 565);
                photos[idx] = Bitmap.createBitmap(source, f.left, f.top, f.width(), f.height());
            } else {
                photos[idx] = source;
            }
        }
        return photos[idx];
    }

    static Bitmap photoWithShadow(Context context, CarModel model, boolean dark) {
        int slot = model.ordinal() * 2 + (dark ? 0 : 1);
        if (shadowed[slot] != null) return shadowed[slot];

        Bitmap car = photo(context, model);
        // Official BMW & Mercedes cutouts already carry crisp studio shadows; only add subtle grounding for Porsche
        if (model.brand != CarModel.BRAND_PORSCHE) {
            shadowed[slot] = car;
            return car;
        }

        int padX = 30;
        int padBottom = 26;
        int w = car.getWidth() + padX * 2;
        int h = car.getHeight() + padBottom;
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

        float cx = w * 0.50f;
        float cy = car.getHeight() * 0.895f;
        float rxAmbient = car.getWidth() * 0.49f;
        float rxCore = car.getWidth() * 0.41f;

        canvas.save();
        canvas.translate(cx, cy);
        // Fade to transparent before the bitmap edge, including the wider 911.
        canvas.scale(1f, Math.min(0.24f, (h - cy - 1f) / rxAmbient));
        paint.setShader(new RadialGradient(
                0f, 0f, rxAmbient,
                dark ? new int[]{0xB8000000, 0x48000000, 0x00000000}
                     : new int[]{0x52000000, 0x22000000, 0x00000000},
                new float[]{0f, 0.58f, 1f},
                Shader.TileMode.CLAMP));
        canvas.drawCircle(0f, 0f, rxAmbient, paint);
        canvas.restore();

        canvas.save();
        canvas.translate(cx + 4f, cy - 6f);
        canvas.scale(1f, 0.14f);
        paint.setShader(new RadialGradient(
                0f, 0f, rxCore,
                dark ? new int[]{0xD8000000, 0x00000000}
                     : new int[]{0x6E000000, 0x00000000},
                new float[]{0f, 1f},
                Shader.TileMode.CLAMP));
        canvas.drawCircle(0f, 0f, rxCore, paint);
        canvas.restore();

        paint.setShader(null);
        canvas.drawBitmap(car, padX, 0f, paint);
        shadowed[slot] = out;
        return out;
    }

    static void saveCustom(Context context, CarModel model, String name, int energy, int rangeKm, int mileageKm) {
        prefs(context, model).edit()
                .putString("name", name.trim())
                .putInt("energy", Math.max(0, Math.min(100, energy)))
                .putInt("range_km", Math.max(0, rangeKm))
                .putInt("mileage_km", Math.max(0, mileageKm))
                .putLong("updated", System.currentTimeMillis())
                .apply();
        redrawModel(context, model);
    }

    static void redrawModel(Context context, CarModel model) {
        switch (model) {
            case TAYCAN:
                new CarWidget.Taycan().redraw(context);
                new RemoteWidget.Taycan().redraw(context);
                break;
            case CARRERA:
                new CarWidget.Carrera().redraw(context);
                new RemoteWidget.Carrera().redraw(context);
                break;
            case BMW_M4:
                new BmwWidget.M4().redraw(context);
                new BmwOverviewWidget.M4().redraw(context);
                break;
            case BMW_M3:
                new BmwWidget.M3().redraw(context);
                new BmwOverviewWidget.M3().redraw(context);
                break;
            case BMW_X7:
                new BmwWidget.X7().redraw(context);
                new BmwOverviewWidget.X7().redraw(context);
                break;
            case BENZ_G:
                new BenzWidget.GClass().redraw(context);
                break;
            case BENZ_MAYBACH:
                new BenzWidget.Maybach().redraw(context);
                break;
            case BENZ_E:
                new BenzWidget.EClass().redraw(context);
                break;
        }
    }

    static void redrawEverything(Context context) {
        for (CarModel m : CarModel.values()) {
            redrawModel(context, m);
        }
    }
}
