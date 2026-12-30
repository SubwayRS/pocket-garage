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

public abstract class BmwOverviewWidget extends AppWidgetProvider {
    public static final class M4 extends BmwOverviewWidget {
        @Override CarModel model() { return CarModel.BMW_M4; }
    }
    public static final class M3 extends BmwOverviewWidget {
        @Override CarModel model() { return CarModel.BMW_M3; }
    }
    public static final class X7 extends BmwOverviewWidget {
        @Override CarModel model() { return CarModel.BMW_X7; }
    }

    private static final String ACTION_TICK = "studio.drive.garage.bmwov.TICK";
    private static final String ACTION_REFRESH = "studio.drive.garage.bmwov.REFRESH";
    private static final String ACTION_LOCK = "studio.drive.garage.bmwov.LOCK";

    abstract CarModel model();

    static BmwOverviewWidget forModel(CarModel m) {
        if (m == CarModel.BMW_M3) return new M3();
        if (m == CarModel.BMW_X7) return new X7();
        return new M4();
    }

    RemoteViews render(Context context) {
        return render(context, 336, 168);
    }

    RemoteViews render(Context context, float width, float height) {
        CarModel m = model();
        boolean cn = CarPrefs.isMetric(context);
        SharedPreferences prefs = CarPrefs.prefs(context, m);
        boolean locked = prefs.getBoolean("locked", true);
        int fuel = CarPrefs.energy(context, m);
        String range = CarPrefs.formatRange(context, m, cn);
        String unit = cn ? "km" : "mi";
        long updated = CarPrefs.updatedTimestamp(context, m);

        RemoteViews card = new RemoteViews(context.getPackageName(), R.layout.widget_bmw_overview);
        card.setImageViewBitmap(R.id.bmw_ov_canvas,
                BrandType.renderBmwOverviewCard(context, m, width, height,
                        cn, locked, fuel, range, unit, updated));

        boolean large = BrandType.expandedOverview(width, height);
        card.setViewVisibility(R.id.bmw_ov_actions, large ? View.VISIBLE : View.GONE);
        if (large) {
            int pad = Math.round(width * .024f * context.getResources().getDisplayMetrics().density);
            card.setViewPadding(R.id.bmw_ov_actions, pad, 0, pad, 0);
            BmwWidget.forModel(m).bindShortcuts(context, card);
        }
        if (Build.VERSION.SDK_INT >= 31) {
            int dp = TypedValue.COMPLEX_UNIT_DIP;
            float split = height * (large ? .135f : .19f);
            card.setViewLayoutHeight(R.id.bmw_ov_refresh, split, dp);
            card.setViewLayoutMargin(R.id.bmw_ov_lock, RemoteViews.MARGIN_TOP, split, dp);
            card.setViewLayoutHeight(R.id.bmw_ov_lock, height * .13f, dp);
        }

        int base = 700 + m.ordinal() * 20;
        int flags = PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT;
        card.setOnClickPendingIntent(R.id.bmw_ov_refresh, broadcast(context, ACTION_REFRESH, base + 1, flags));
        card.setOnClickPendingIntent(R.id.bmw_ov_lock, broadcast(context, ACTION_LOCK, base + 2, flags));

        Intent open = new Intent(context, ControlsActivity.class)
                .putExtra("car_key", m.key)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        card.setOnClickPendingIntent(R.id.bmw_ov_body, PendingIntent.getActivity(context, base + 3, open, flags));
        return card;
    }

    private PendingIntent broadcast(Context context, String action, int requestCode, int flags) {
        return PendingIntent.getBroadcast(context, requestCode,
                new Intent(context, getClass()).setAction(action), flags);
    }

    private PendingIntent tick(Context context) {
        return PendingIntent.getBroadcast(context, 700 + model().ordinal() * 20 + 19,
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
                    options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 168)));
        }
        long now = System.currentTimeMillis();
        long stamp = CarPrefs.updatedTimestamp(context, model());
        long age = Math.max(0, now - stamp);
        long step = age < 3600000L ? 60000L : 3600000L;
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
                CarPrefs.redrawModel(context, m);
                Toast.makeText(context, "My BMW：车辆状态已刷新", Toast.LENGTH_SHORT).show();
                break;
            case ACTION_LOCK: {
                boolean next = !prefs.getBoolean("locked", true);
                prefs.edit().putBoolean("locked", next).putLong("updated", now).apply();
                CarPrefs.redrawModel(context, m);
                Toast.makeText(context, next ? "My BMW：已锁止车辆" : "My BMW：已解锁车辆", Toast.LENGTH_SHORT).show();
                break;
            }
            default:
                super.onReceive(context, intent);
                break;
        }
    }
}
