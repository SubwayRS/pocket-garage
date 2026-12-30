package studio.drive.garage;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.util.SizeF;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.HashMap;

public abstract class BenzWidget extends AppWidgetProvider {
    public static final class GClass extends BenzWidget {
        @Override CarModel model() { return CarModel.BENZ_G; }
    }
    public static final class Maybach extends BenzWidget {
        @Override CarModel model() { return CarModel.BENZ_MAYBACH; }
    }
    public static final class EClass extends BenzWidget {
        @Override CarModel model() { return CarModel.BENZ_E; }
    }

    private static final String ACTION_TICK = "studio.drive.garage.mb.TICK";
    private static final String ACTION_REFRESH = "studio.drive.garage.mb.REFRESH";
    private static final String ACTION_LOCK = "studio.drive.garage.mb.LOCK";
    private static final String ACTION_ENGINE = "studio.drive.garage.mb.ENGINE";
    private static final String ACTION_CLIMATE = "studio.drive.garage.mb.CLIMATE";
    private static final String ACTION_WINDOW = "studio.drive.garage.mb.WINDOW";
    private static final String ACTION_FIND = "studio.drive.garage.mb.FIND";

    abstract CarModel model();

    static BenzWidget forModel(CarModel m) {
        if (m == CarModel.BENZ_MAYBACH) return new Maybach();
        if (m == CarModel.BENZ_E) return new EClass();
        return new GClass();
    }

    RemoteViews render(Context context) {
        return render(context, 336, 190);
    }

    RemoteViews render(Context context, float width, float height) {
        CarModel m = model();
        boolean cn = CarPrefs.isMetric(context);
        boolean showShortcuts = CarPrefs.showBenzShortcuts(context);
        SharedPreferences prefs = CarPrefs.prefs(context, m);
        boolean locked = prefs.getBoolean("locked", true);
        boolean engine = prefs.getBoolean("engine", false);
        boolean climate = prefs.getBoolean("climate", false);
        boolean windowOpen = prefs.getBoolean("window", false);
        long now = System.currentTimeMillis();
        boolean found = (now - prefs.getLong("found_at", 0)) < 4000;
        long updated = CarPrefs.updatedTimestamp(context, m);
        int fuel = CarPrefs.energy(context, m);
        String range = CarPrefs.formatRange(context, m, cn);
        String unit = cn ? "km" : "mi";
        String ago = CarPrefs.elapsed((now - updated) / 60000L, cn);

        RemoteViews card = new RemoteViews(context.getPackageName(), R.layout.widget_benz);
        card.setImageViewBitmap(R.id.mb_canvas,
                BrandType.renderBenzCard(context, m, width, height,
                        cn, showShortcuts, locked, engine, climate, windowOpen, found,
                        fuel, range, unit, ago));

        card.setViewVisibility(R.id.mb_shortcut_bar, showShortcuts ? View.VISIBLE : View.GONE);

        if (Build.VERSION.SDK_INT >= 31) {
            int dp = TypedValue.COMPLEX_UNIT_DIP;
            card.setViewLayoutHeight(R.id.mb_shortcut_bar, height * .195f, dp);
            card.setViewLayoutHeight(R.id.mb_lock_area, height * .18f, dp);
            card.setViewLayoutMargin(R.id.mb_lock_area, RemoteViews.MARGIN_TOP, height * .336f, dp);
        }

        int base = 500 + m.ordinal() * 20;
        int flags = PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT;
        card.setOnClickPendingIntent(R.id.mb_refresh_area, broadcast(context, ACTION_REFRESH, base + 1, flags));
        card.setOnClickPendingIntent(R.id.mb_lock_area, broadcast(context, ACTION_LOCK, base + 2, flags));
        card.setOnClickPendingIntent(R.id.mb_btn_lock, broadcast(context, ACTION_LOCK, base + 2, flags));
        card.setOnClickPendingIntent(R.id.mb_btn_engine, broadcast(context, ACTION_ENGINE, base + 3, flags));
        card.setOnClickPendingIntent(R.id.mb_btn_climate, broadcast(context, ACTION_CLIMATE, base + 4, flags));
        card.setOnClickPendingIntent(R.id.mb_btn_window, broadcast(context, ACTION_WINDOW, base + 5, flags));
        card.setOnClickPendingIntent(R.id.mb_btn_find, broadcast(context, ACTION_FIND, base + 6, flags));

        Intent open = new Intent(context, ControlsActivity.class)
                .putExtra("car_key", m.key)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent openPi = PendingIntent.getActivity(context, base + 7, open, flags);
        card.setOnClickPendingIntent(R.id.mb_car_box, openPi);
        return card;
    }

    private PendingIntent broadcast(Context context, String action, int requestCode, int flags) {
        return PendingIntent.getBroadcast(context, requestCode,
                new Intent(context, getClass()).setAction(action), flags);
    }

    private PendingIntent tick(Context context) {
        return PendingIntent.getBroadcast(context, 500 + model().ordinal() * 20 + 19,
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
                    options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 190)));
        }
        long now = System.currentTimeMillis();
        long stamp = CarPrefs.updatedTimestamp(context, model());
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
        CarModel m = model();
        SharedPreferences prefs = CarPrefs.prefs(context, m);
        long now = System.currentTimeMillis();
        switch (action) {
            case ACTION_TICK:
                redraw(context);
                break;
            case ACTION_REFRESH:
                prefs.edit().putLong("updated", now).apply();
                redraw(context);
                Toast.makeText(context, "梅赛德斯-奔驰：车辆状态已刷新", Toast.LENGTH_SHORT).show();
                break;
            case ACTION_LOCK: {
                boolean next = !prefs.getBoolean("locked", true);
                prefs.edit().putBoolean("locked", next).putLong("updated", now).apply();
                redraw(context);
                Toast.makeText(context, next ? "车辆已锁止" : "车辆已解锁", Toast.LENGTH_SHORT).show();
                break;
            }
            case ACTION_ENGINE: {
                boolean next = !prefs.getBoolean("engine", false);
                prefs.edit().putBoolean("engine", next).putLong("updated", now).apply();
                redraw(context);
                Toast.makeText(context, next ? "已远程启动发动机" : "已关闭发动机", Toast.LENGTH_SHORT).show();
                break;
            }
            case ACTION_CLIMATE: {
                boolean next = !prefs.getBoolean("climate", false);
                prefs.edit().putBoolean("climate", next).putLong("updated", now).apply();
                redraw(context);
                Toast.makeText(context, next ? "已开启空调预调温 (22°C)" : "已关闭空调", Toast.LENGTH_SHORT).show();
                break;
            }
            case ACTION_WINDOW: {
                boolean next = !prefs.getBoolean("window", false);
                prefs.edit().putBoolean("window", next).putLong("updated", now).apply();
                redraw(context);
                Toast.makeText(context, next ? "已开启车窗通风" : "已关闭全部车窗", Toast.LENGTH_SHORT).show();
                break;
            }
            case ACTION_FIND:
                prefs.edit().putLong("found_at", now).putLong("updated", now).apply();
                redraw(context);
                Toast.makeText(context, "已发送闪灯鸣笛寻车指令", Toast.LENGTH_SHORT).show();
                break;
            default:
                super.onReceive(context, intent);
                break;
        }
    }
}
