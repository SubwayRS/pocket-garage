package studio.drive.garage;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Paint;
import android.os.Build;
import android.os.Bundle;
import android.util.SizeF;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.HashMap;

public abstract class CarWidget extends AppWidgetProvider {
    public static final class Taycan extends CarWidget {}
    public static final class Carrera extends CarWidget {}

    private static final String ACTION_TICK = "studio.drive.garage.TICK";
    private static final String ACTION_REFRESH = "studio.drive.garage.REFRESH";
    private static final String ACTION_LOCK = "studio.drive.garage.c.LOCK";
    private static final String ACTION_HONK = "studio.drive.garage.c.HONK";
    private static final String ACTION_CLIMATE = "studio.drive.garage.c.CLIMATE";

    boolean electric() {
        return this instanceof Taycan;
    }

    String model() {
        return CarPrefs.defaultModel(electric());
    }

    SharedPreferences state(Context context) {
        return CarPrefs.prefs(context, electric());
    }

    static boolean metric(Context context) {
        return CarPrefs.isMetric(context);
    }

    RemoteViews render(Context context) {
        return render(context, 336, 160);
    }

    RemoteViews render(Context context, float width, float height) {
        boolean elec = electric();
        boolean dark = CarPrefs.isDark(context);
        boolean cn = CarPrefs.isMetric(context);
        boolean showControls = CarPrefs.showCompactControls(context);
        SharedPreferences prefs = state(context);
        boolean locked = prefs.getBoolean("locked", true);
        boolean climate = prefs.getBoolean("climate", false);
        boolean lights = prefs.getBoolean("lights", false);
        long now = System.currentTimeMillis();
        long updated = CarPrefs.updatedTimestamp(context, elec);
        boolean honked = (now - prefs.getLong("honked_at", 0)) < 4000;

        int primary = dark ? 0xFFFFFFFF : 0xFF121417;
        int labelColor = dark ? 0xFFE6E9ED : 0xFF1E2024;
        int unitColor = dark ? 0xFF7E848C : 0xFF858A92;
        int timeColor = dark ? 0xFF6E747C : 0xFF8E939B;
        int tileNormal = dark ? R.drawable.tile_dark : R.drawable.tile_light;
        int tileActive = dark ? R.drawable.tile_dark_active : R.drawable.tile_light_active;
        int tileWarn = dark ? R.drawable.tile_dark_warn : R.drawable.tile_light_warn;
        int iconNormal = dark ? 0xFFF2F4F7 : 0xFF141518;
        int labelNormal = dark ? 0xFFE5E7EB : 0xFF1C1E22;
        int activeAccent = dark ? 0xFF4ADE80 : 0xFF19874E;
        int warnAccent = dark ? 0xFFF59E0B : 0xFFC27803;

        float scale = Math.max(0.76f, Math.min(1.18f, Math.min(width / 336f, height / 160f)));
        float density = context.getResources().getDisplayMetrics().density;
        int dp = TypedValue.COMPLEX_UNIT_DIP;

        RemoteViews card = new RemoteViews(context.getPackageName(), R.layout.widget);
        card.setInt(android.R.id.background, "setBackgroundResource",
                dark ? R.drawable.surface : R.drawable.surface_light);

        float padHDp = 17f * scale;
        int padH = Math.round(padHDp * density);
        int padTop = Math.round((showControls ? 9f : 10f) * scale * density);
        int padBot = Math.round((showControls ? 8f : 6.5f) * scale * density);
        card.setViewPadding(android.R.id.background, padH, padTop, padH, padBot);

        // Header: Porsche Next Title + Crest only
        String title = showControls ? CarPrefs.name(context, elec, cn) : CarPrefs.statusTitle(context, elec);
        float titleBoxW = Math.max(120f, width - padHDp * 2f - 28f * scale);
        float titleBoxH = (showControls ? 22f : 25f) * scale;
        card.setImageViewBitmap(R.id.model_img, PorscheType.renderLine(
                context, title, (showControls ? 16.5f : 19f) * scale,
                primary, PorscheType.WEIGHT_REGULAR, titleBoxW, titleBoxH, Paint.Align.LEFT));
        card.setContentDescription(R.id.model_img, title);

        if (Build.VERSION.SDK_INT >= 31) {
            card.setViewLayoutHeight(R.id.model_img, titleBoxH, dp);
            card.setViewLayoutWidth(R.id.crest, (showControls ? 19f : 20f) * scale, dp);
            card.setViewLayoutHeight(R.id.crest, (showControls ? 24f : 25f) * scale, dp);
            card.setViewLayoutWidth(R.id.status, (showControls ? 22f : 24f) * scale, dp);
            card.setViewLayoutHeight(R.id.status, (showControls ? 16f : 17f) * scale, dp);
            card.setViewLayoutWidth(R.id.clock_icon, 10.5f * scale, dp);
            card.setViewLayoutHeight(R.id.clock_icon, 10.5f * scale, dp);
            card.setViewLayoutHeight(R.id.update_img, 13f * scale, dp);
        }

        // Subtle status indicators
        int statusRes = locked
                ? (dark ? R.drawable.ic_car_locked_dark : R.drawable.ic_car_locked_light)
                : (dark ? R.drawable.ic_car_unlocked_dark : R.drawable.ic_car_unlocked_light);
        card.setImageViewResource(R.id.status, statusRes);
        card.setContentDescription(R.id.status, locked ? "已锁止" : "未锁止");

        card.setViewVisibility(R.id.climate, climate ? View.VISIBLE : View.GONE);
        card.setInt(R.id.climate, "setColorFilter", dark ? 0xFF38BDF8 : 0xFF0284C7);
        card.setViewVisibility(R.id.lights, lights ? View.VISIBLE : View.GONE);
        card.setInt(R.id.lights, "setColorFilter", 0xFFF59E0B);

        // Grounded studio car photo with floor contact shadow
        card.setImageViewBitmap(R.id.photo, CarPrefs.photoWithShadow(context, elec, dark));
        card.setContentDescription(R.id.photo, model() + " 模拟车控");

        // 3-row Porsche Next stats block (exact baseline alignment across label / value / unit)
        String[] labels = cn ? new String[]{elec ? "电量" : "油量", "续航", "总里程"}
                : new String[]{elec ? "Battery" : "Fuel level", "Range", "Total"};
        String[] values = {
                String.valueOf(CarPrefs.energy(context, elec)),
                CarPrefs.formatRange(context, elec, cn),
                CarPrefs.formatMileage(context, elec, cn)
        };
        String[] units = {"%", cn ? "km" : "mi", cn ? "km" : "mi"};
        float blockW = Math.max(120f, (width - padHDp * 2f) * 0.51f);
        float blockH = Math.max(66f, (showControls ? height * 0.44f : height * 0.58f));
        float labelDp = (showControls ? 12f : 13.5f) * scale;
        float valueDp = (showControls ? 16.5f : 19.5f) * scale;
        float unitDp = (showControls ? 11.5f : 13f) * scale;
        card.setImageViewBitmap(R.id.stats_img, PorscheType.renderStatsBlock(
                context, labels, values, units, blockW, blockH,
                labelDp, valueDp, unitDp, labelColor, primary, unitColor));
        card.setContentDescription(R.id.stats_img,
                labels[0] + " " + values[0] + units[0] + ", "
                        + labels[1] + " " + values[1] + units[1] + ", "
                        + labels[2] + " " + values[2] + units[2]);

        // Bottom-center Porsche Next timestamp
        boolean showTimestamp = !(showControls && height < 165f);
        card.setViewVisibility(R.id.refresh_area, showTimestamp ? View.VISIBLE : View.GONE);
        String time = CarPrefs.elapsed((now - updated) / 60000L, cn);
        card.setInt(R.id.clock_icon, "setColorFilter", timeColor);
        card.setImageViewBitmap(R.id.update_img, PorscheType.renderLine(
                context, time, 10f * scale, timeColor, PorscheType.WEIGHT_REGULAR, 0f, 13f * scale, Paint.Align.LEFT));
        card.setContentDescription(R.id.update_img, time);

        // Optional compact 4-button strip
        card.setViewVisibility(R.id.c_actions, showControls ? View.VISIBLE : View.GONE);
        if (showControls) {
            int padTopBtn = Math.round(7f * scale * density);
            int padBotBtn = Math.round(7f * scale * density);
            int[] btnIds = {R.id.c_btn_lock, R.id.c_btn_horn, R.id.c_btn_climate, R.id.c_btn_scan};
            int[] iconIds = {R.id.c_icon_lock, R.id.c_icon_horn, R.id.c_icon_climate, R.id.c_icon_scan};
            int[] labelIds = {R.id.c_label_lock, R.id.c_label_horn, R.id.c_label_climate, R.id.c_label_scan};
            for (int i = 0; i < 4; i++) {
                card.setViewPadding(btnIds[i], 0, padTopBtn, 0, padBotBtn);
                card.setTextViewTextSize(labelIds[i], dp, 11f * scale);
                if (Build.VERSION.SDK_INT >= 31) {
                    card.setViewLayoutWidth(iconIds[i], 14f * scale, dp);
                    card.setViewLayoutHeight(iconIds[i], 14f * scale, dp);
                }
            }

            card.setInt(R.id.c_btn_lock, "setBackgroundResource", locked ? tileNormal : tileWarn);
            card.setInt(R.id.c_icon_lock, "setColorFilter", locked ? iconNormal : warnAccent);
            card.setTextColor(R.id.c_label_lock, locked ? labelNormal : warnAccent);
            card.setTextViewText(R.id.c_label_lock,
                    cn ? (locked ? "锁止" : "已解锁") : (locked ? "Lock" : "Open"));

            card.setInt(R.id.c_btn_horn, "setBackgroundResource", honked ? tileActive : tileNormal);
            card.setInt(R.id.c_icon_horn, "setColorFilter", honked ? activeAccent : iconNormal);
            card.setTextColor(R.id.c_label_horn, honked ? activeAccent : labelNormal);
            card.setTextViewText(R.id.c_label_horn, cn ? "鸣笛" : "Honk");

            card.setInt(R.id.c_btn_climate, "setBackgroundResource", climate ? tileActive : tileNormal);
            card.setInt(R.id.c_icon_climate, "setColorFilter", climate ? activeAccent : iconNormal);
            card.setTextColor(R.id.c_label_climate, climate ? activeAccent : labelNormal);
            card.setTextViewText(R.id.c_label_climate,
                    cn ? (climate ? "22°C" : "控温") : (climate ? "22°C" : "Temp"));

            card.setInt(R.id.c_btn_scan, "setBackgroundResource", tileNormal);
            card.setInt(R.id.c_icon_scan, "setColorFilter", iconNormal);
            card.setTextColor(R.id.c_label_scan, labelNormal);
            card.setTextViewText(R.id.c_label_scan, cn ? "更多" : "More");
        }

        int flags = PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT;
        int base = elec ? 10 : 50;
        card.setOnClickPendingIntent(R.id.refresh_area, broadcast(context, ACTION_REFRESH, base + 1, flags));
        card.setOnClickPendingIntent(R.id.c_btn_lock, broadcast(context, ACTION_LOCK, base + 2, flags));
        card.setOnClickPendingIntent(R.id.c_btn_horn, broadcast(context, ACTION_HONK, base + 3, flags));
        card.setOnClickPendingIntent(R.id.c_btn_climate, broadcast(context, ACTION_CLIMATE, base + 4, flags));

        Intent open = new Intent(context, ControlsActivity.class).putExtra("electric", elec)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent openPi = PendingIntent.getActivity(context, base + 5, open, flags);
        card.setOnClickPendingIntent(android.R.id.background, openPi);
        card.setOnClickPendingIntent(R.id.car_box, openPi);
        card.setOnClickPendingIntent(R.id.c_btn_scan, openPi);

        return card;
    }

    private PendingIntent broadcast(Context context, String action, int requestCode, int flags) {
        return PendingIntent.getBroadcast(context, requestCode,
                new Intent(context, getClass()).setAction(action), flags);
    }

    private PendingIntent tick(Context context) {
        return PendingIntent.getBroadcast(context, electric() ? 9 : 49,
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
                    options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 336),
                    options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 160)));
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
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager,
            int id, Bundle options) {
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
