package studio.drive.garage;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Build;
import android.os.Bundle;
import android.util.SizeF;
import android.util.TypedValue;
import android.widget.RemoteViews;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.HashMap;

public abstract class RemoteWidget extends AppWidgetProvider {
    public static final class Taycan extends RemoteWidget {}
    public static final class Carrera extends RemoteWidget {}

    private static final String ACTION_TICK = "studio.drive.garage.rc.TICK";
    private static final String ACTION_REFRESH = "studio.drive.garage.rc.REFRESH";
    private static final String ACTION_LOCK = "studio.drive.garage.rc.LOCK";
    private static final String ACTION_HONK = "studio.drive.garage.rc.HONK";
    private static final String ACTION_CLIMATE = "studio.drive.garage.rc.CLIMATE";

    boolean electric() {
        return this instanceof Taycan;
    }

    SharedPreferences state(Context context) {
        return CarPrefs.prefs(context, electric());
    }

    RemoteViews render(Context context) {
        return render(context, 336, 340);
    }

    RemoteViews render(Context context, float width, float height) {
        boolean elec = electric();
        boolean dark = CarPrefs.isDark(context);
        boolean cn = CarPrefs.isMetric(context);
        SharedPreferences prefs = state(context);
        boolean locked = prefs.getBoolean("locked", true);
        boolean climate = prefs.getBoolean("climate", false);
        long now = System.currentTimeMillis();
        long updated = CarPrefs.updatedTimestamp(context, elec);
        boolean honked = (now - prefs.getLong("honked_at", 0)) < 4000;
        int energy = CarPrefs.energy(context, elec);

        float scale = Math.max(0.72f, Math.min(1.25f, Math.min(width / 336f, height / 340f)));
        float density = context.getResources().getDisplayMetrics().density;
        int dp = TypedValue.COMPLEX_UNIT_DIP;

        RemoteViews card = new RemoteViews(context.getPackageName(), R.layout.widget_remote);

        int bgRes = dark ? R.drawable.bg_remote_dark : R.drawable.bg_remote_light;
        int primary = dark ? 0xFFFFFFFF : 0xFF111214;
        int secondary = dark ? 0xFF9A9DA3 : 0xFF6B6E75;
        int divider = dark ? 0xFF3C3E44 : 0xFFD4D6DA;
        int tileNormal = dark ? R.drawable.tile_dark : R.drawable.tile_light;
        int tileActive = dark ? R.drawable.tile_dark_active : R.drawable.tile_light_active;
        int tileWarn = dark ? R.drawable.tile_dark_warn : R.drawable.tile_light_warn;
        int iconNormal = dark ? 0xFFF2F4F7 : 0xFF141518;
        int labelNormal = dark ? 0xFFE5E7EB : 0xFF1C1E22;
        int activeAccent = dark ? 0xFF4ADE80 : 0xFF19874E;
        int warnAccent = dark ? 0xFFF59E0B : 0xFFC27803;

        float padHDp = 16f * scale;
        int padH = Math.round(padHDp * density);
        int padV = Math.round(14f * scale * density);
        card.setInt(android.R.id.background, "setBackgroundResource", bgRes);
        card.setViewPadding(android.R.id.background, padH, padV, padH, padV);

        // Header (Porsche Next SemiBold title)
        String title = CarPrefs.name(context, elec, cn);
        float titleBoxW = Math.max(100f, width * 0.48f);
        float titleBoxH = 26f * scale;
        card.setImageViewBitmap(R.id.rc_title_img, PorscheType.renderLine(
                context, title, 20f * scale, primary, PorscheType.WEIGHT_SEMIBOLD,
                titleBoxW, titleBoxH, Paint.Align.LEFT));
        card.setContentDescription(R.id.rc_title_img, title);

        String time = CarPrefs.elapsed((now - updated) / 60000L, cn);
        card.setImageViewBitmap(R.id.rc_time_img, PorscheType.renderLine(
                context, time, 11.5f * scale, secondary, PorscheType.WEIGHT_REGULAR,
                0f, 15f * scale, Paint.Align.LEFT));
        card.setContentDescription(R.id.rc_time_img, time);
        card.setInt(R.id.rc_clock, "setColorFilter", secondary);
        card.setInt(R.id.rc_divider_top, "setBackgroundColor", divider);
        card.setInt(R.id.rc_settings, "setColorFilter", primary);

        if (Build.VERSION.SDK_INT >= 31) {
            card.setViewLayoutHeight(R.id.rc_title_img, titleBoxH, dp);
            card.setViewLayoutHeight(R.id.rc_time_img, 15f * scale, dp);
            card.setViewLayoutWidth(R.id.rc_clock, 13f * scale, dp);
            card.setViewLayoutHeight(R.id.rc_clock, 13f * scale, dp);
            card.setViewLayoutHeight(R.id.rc_divider_top, 13f * scale, dp);
            card.setViewLayoutWidth(R.id.rc_settings, 20f * scale, dp);
            card.setViewLayoutHeight(R.id.rc_settings, 20f * scale, dp);
            card.setViewLayoutWidth(R.id.rc_crest, 24f * scale, dp);
            card.setViewLayoutHeight(R.id.rc_crest, 29f * scale, dp);
            card.setViewLayoutWidth(R.id.rc_status, 30f * scale, dp);
            card.setViewLayoutHeight(R.id.rc_status, 22f * scale, dp);
            card.setViewLayoutHeight(R.id.rc_mileage_img, 18f * scale, dp);
            card.setViewLayoutHeight(R.id.rc_metrics_img, 40f * scale, dp);
            card.setViewLayoutHeight(R.id.rc_bar, 9.5f * scale, dp);
        }

        // Sub-header
        int statusRes = locked
                ? (dark ? R.drawable.ic_car_locked_dark : R.drawable.ic_car_locked_light)
                : (dark ? R.drawable.ic_car_unlocked_dark : R.drawable.ic_car_unlocked_light);
        card.setImageViewResource(R.id.rc_status, statusRes);
        card.setContentDescription(R.id.rc_status, locked ? "已锁止" : "未锁止");

        String unit = cn ? "km" : "mi";
        String odo = CarPrefs.formatMileage(context, elec, cn);
        card.setImageViewBitmap(R.id.rc_mileage_img, PorscheType.renderOdometer(
                context, odo, unit, 13f * scale, 12f * scale, primary, secondary, 18f * scale));
        card.setContentDescription(R.id.rc_mileage_img, odo + " " + unit);

        // Hero photo
        card.setImageViewBitmap(R.id.rc_photo, CarPrefs.photo(context, elec));

        // Metrics readout (Porsche Next Regular)
        String rangeStr = CarPrefs.formatRange(context, elec, cn);
        float metricsW = Math.max(180f, width - padHDp * 2f);
        card.setImageViewBitmap(R.id.rc_metrics_img, PorscheType.renderRemoteMetrics(
                context, String.valueOf(energy), rangeStr, unit,
                metricsW, 40f * scale, 33f * scale, 14.5f * scale,
                primary, secondary, divider));
        card.setContentDescription(R.id.rc_metrics_img, energy + "% | " + rangeStr + unit);

        // Progress bar
        card.setImageViewBitmap(R.id.rc_bar, drawProgressBar(energy, elec, dark));

        // Action tiles
        int tilePadTop = Math.round(11f * scale * density);
        int tilePadBot = Math.round(10f * scale * density);
        int[] btnIds = {R.id.rc_btn_lock, R.id.rc_btn_horn, R.id.rc_btn_climate, R.id.rc_btn_scan};
        int[] iconIds = {R.id.rc_icon_lock, R.id.rc_icon_horn, R.id.rc_icon_climate, R.id.rc_icon_scan};
        int[] labelIds = {R.id.rc_label_lock, R.id.rc_label_horn, R.id.rc_label_climate, R.id.rc_label_scan};
        for (int i = 0; i < 4; i++) {
            card.setViewPadding(btnIds[i], 0, tilePadTop, 0, tilePadBot);
            card.setTextViewTextSize(labelIds[i], dp, 11f * scale);
            if (Build.VERSION.SDK_INT >= 31) {
                card.setViewLayoutWidth(iconIds[i], 22f * scale, dp);
                card.setViewLayoutHeight(iconIds[i], 22f * scale, dp);
            }
        }

        card.setInt(R.id.rc_btn_lock, "setBackgroundResource", locked ? tileNormal : tileWarn);
        card.setInt(R.id.rc_icon_lock, "setColorFilter", locked ? iconNormal : warnAccent);
        card.setTextColor(R.id.rc_label_lock, locked ? labelNormal : warnAccent);
        card.setTextViewText(R.id.rc_label_lock,
                cn ? (locked ? "锁止解锁" : "已解锁") : (locked ? "Lock" : "Unlocked"));

        card.setInt(R.id.rc_btn_horn, "setBackgroundResource", honked ? tileActive : tileNormal);
        card.setInt(R.id.rc_icon_horn, "setColorFilter", honked ? activeAccent : iconNormal);
        card.setTextColor(R.id.rc_label_horn, honked ? activeAccent : labelNormal);
        card.setTextViewText(R.id.rc_label_horn, cn ? "鸣笛闪灯" : "Honk");

        card.setInt(R.id.rc_btn_climate, "setBackgroundResource", climate ? tileActive : tileNormal);
        card.setInt(R.id.rc_icon_climate, "setColorFilter", climate ? activeAccent : iconNormal);
        card.setTextColor(R.id.rc_label_climate, climate ? activeAccent : labelNormal);
        card.setTextViewText(R.id.rc_label_climate,
                cn ? (climate ? "控温 22°C" : "远程控温") : (climate ? "22°C On" : "Climate"));

        card.setInt(R.id.rc_btn_scan, "setBackgroundResource", tileNormal);
        card.setInt(R.id.rc_icon_scan, "setColorFilter", iconNormal);
        card.setTextColor(R.id.rc_label_scan, labelNormal);
        card.setTextViewText(R.id.rc_label_scan, cn ? "扫一扫" : "Scan");

        int base = elec ? 100 : 200;
        int flags = PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT;
        card.setOnClickPendingIntent(R.id.rc_refresh_area, broadcast(context, ACTION_REFRESH, base + 1, flags));
        card.setOnClickPendingIntent(R.id.rc_btn_lock, broadcast(context, ACTION_LOCK, base + 2, flags));
        card.setOnClickPendingIntent(R.id.rc_btn_horn, broadcast(context, ACTION_HONK, base + 3, flags));
        card.setOnClickPendingIntent(R.id.rc_btn_climate, broadcast(context, ACTION_CLIMATE, base + 4, flags));

        Intent openSettings = new Intent(context, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        card.setOnClickPendingIntent(R.id.rc_settings,
                PendingIntent.getActivity(context, base + 5, openSettings, flags));

        Intent openControls = new Intent(context, ControlsActivity.class)
                .putExtra("electric", elec)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent controlsPi = PendingIntent.getActivity(context, base + 6, openControls, flags);
        card.setOnClickPendingIntent(R.id.rc_car_box, controlsPi);
        card.setOnClickPendingIntent(R.id.rc_btn_scan, controlsPi);

        return card;
    }

    private PendingIntent broadcast(Context context, String action, int requestCode, int flags) {
        return PendingIntent.getBroadcast(context, requestCode, new Intent(context, getClass()).setAction(action), flags);
    }

    private static Bitmap drawProgressBar(int percent, boolean electric, boolean dark) {
        int w = 720;
        int h = 24;
        float r = h / 2f;
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        RectF track = new RectF(0, 0, w, h);
        paint.setColor(dark ? 0xFF2B2D31 : 0xFFE5E6EA);
        canvas.drawRoundRect(track, r, r, paint);

        float frac = Math.max(0f, Math.min(1f, percent / 100f));
        float fillW = Math.max(0f, w * frac);
        if (fillW > 0f) {
            Path clip = new Path();
            clip.addRoundRect(track, r, r, Path.Direction.CW);
            canvas.save();
            canvas.clipPath(clip);

            Shader shader = dark
                    ? new LinearGradient(0, 0, Math.max(1f, fillW), 0,
                        new int[]{0xFF1A4B31, 0xFF22A05B, 0xFF34CC78},
                        new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP)
                    : new LinearGradient(0, 0, Math.max(1f, fillW), 0,
                        new int[]{0xFF83D0A3, 0xFF38BF74, 0xFF24AD61},
                        new float[]{0f, 0.6f, 1f}, Shader.TileMode.CLAMP);
            paint.setShader(shader);
            canvas.drawRect(0, 0, fillW, h, paint);
            paint.setShader(null);

            paint.setColor(dark ? 0xFF6CF0A6 : 0xFF1B8F4F);
            canvas.drawRect(Math.max(0f, fillW - 3f), 0, fillW, h, paint);
            canvas.restore();
        }

        if (electric) {
            float targetX = w * 0.80f;
            float gapHalf = 14f;
            paint.setColor(dark ? 0xFF121315 : 0xFFFFFFFF);
            canvas.drawRect(targetX - gapHalf, 0, targetX + gapHalf, h, paint);

            paint.setColor(dark ? 0xFFFFFFFF : 0xFF141518);
            canvas.drawCircle(targetX, h / 2f, 6.2f, paint);
        }

        return bmp;
    }

    private PendingIntent tick(Context context) {
        int code = electric() ? 199 : 299;
        return PendingIntent.getBroadcast(context, code,
                new Intent(context, getClass()).setAction(ACTION_TICK),
                PendingIntent.FLAG_IMMUTABLE);
    }

    @Override
    public void onDisabled(Context context) {
        context.getSystemService(AlarmManager.class).cancel(tick(context));
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        if (ids.length == 0) return;
        for (int id : ids) {
            Bundle options = manager.getAppWidgetOptions(id);
            if (Build.VERSION.SDK_INT >= 31) {
                ArrayList<SizeF> sizes = options.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES);
                if (sizes != null && !sizes.isEmpty() && sizes.size() <= 16) {
                    HashMap<SizeF, RemoteViews> variants = new HashMap<>();
                    for (SizeF size : sizes) {
                        variants.put(size, render(context, size.getWidth(), size.getHeight()));
                    }
                    manager.updateAppWidget(id, new RemoteViews(variants));
                    continue;
                }
            }
            manager.updateAppWidget(id, render(context,
                    options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 320),
                    options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 330)));
        }
        long now = System.currentTimeMillis();
        long stamp = CarPrefs.updatedTimestamp(context, electric());
        long age = Math.max(0, now - stamp);
        long step = age < 3600000L ? 60000L : age < 86400000L ? 3600000L : 86400000L;
        context.getSystemService(AlarmManager.class).set(AlarmManager.RTC,
                now + step - age % step, tick(context));
    }

    void redraw(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        onUpdate(context, manager, manager.getAppWidgetIds(new ComponentName(context, getClass())));
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int id, Bundle options) {
        onUpdate(context, manager, new int[]{id});
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (action == null) {
            super.onReceive(context, intent);
            return;
        }
        SharedPreferences prefs = state(context);
        boolean elec = electric();
        switch (action) {
            case ACTION_TICK:
                redraw(context);
                break;
            case ACTION_REFRESH:
                prefs.edit().putLong("updated", System.currentTimeMillis()).apply();
                CarPrefs.redrawAll(context, elec);
                Toast.makeText(context, "车辆状态已刷新", Toast.LENGTH_SHORT).show();
                break;
            case ACTION_LOCK: {
                boolean next = !prefs.getBoolean("locked", true);
                prefs.edit().putBoolean("locked", next).putLong("updated", System.currentTimeMillis()).apply();
                CarPrefs.redrawAll(context, elec);
                Toast.makeText(context, next ? "车辆已锁止" : "车辆已解锁", Toast.LENGTH_SHORT).show();
                break;
            }
            case ACTION_HONK:
                prefs.edit().putLong("honked_at", System.currentTimeMillis())
                        .putLong("updated", System.currentTimeMillis()).apply();
                CarPrefs.redrawAll(context, elec);
                Toast.makeText(context, "已发送鸣笛闪灯指令", Toast.LENGTH_SHORT).show();
                break;
            case ACTION_CLIMATE: {
                boolean next = !prefs.getBoolean("climate", false);
                prefs.edit().putBoolean("climate", next).putLong("updated", System.currentTimeMillis()).apply();
                CarPrefs.redrawAll(context, elec);
                Toast.makeText(context, next ? "已开启远程控温 (22°C)" : "已关闭远程控温", Toast.LENGTH_SHORT).show();
                break;
            }
            default:
                super.onReceive(context, intent);
                break;
        }
    }
}
