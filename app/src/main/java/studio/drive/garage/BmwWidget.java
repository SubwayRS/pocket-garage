package studio.drive.garage;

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
import android.widget.RemoteViews;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.HashMap;

public abstract class BmwWidget extends AppWidgetProvider {
    public static final class M4 extends BmwWidget {
        @Override CarModel model() { return CarModel.BMW_M4; }
    }
    public static final class M3 extends BmwWidget {
        @Override CarModel model() { return CarModel.BMW_M3; }
    }
    public static final class X7 extends BmwWidget {
        @Override CarModel model() { return CarModel.BMW_X7; }
    }

    private static final String ACTION_LOCK = "studio.drive.garage.bmw.LOCK";
    private static final String ACTION_UNLOCK = "studio.drive.garage.bmw.UNLOCK";
    private static final String ACTION_CLIMATE = "studio.drive.garage.bmw.CLIMATE";
    private static final String ACTION_FLASH = "studio.drive.garage.bmw.FLASH";
    private static final String ACTION_HORN = "studio.drive.garage.bmw.HORN";
    private static final String ACTION_FIND = "studio.drive.garage.bmw.FIND";

    abstract CarModel model();

    static BmwWidget forModel(CarModel m) {
        if (m == CarModel.BMW_M3) return new M3();
        if (m == CarModel.BMW_X7) return new X7();
        return new M4();
    }

    RemoteViews render(Context context) {
        return render(context, 336, 158);
    }

    RemoteViews render(Context context, float width, float height) {
        CarModel m = model();
        SharedPreferences prefs = CarPrefs.prefs(context, m);
        boolean locked = prefs.getBoolean("locked", true);
        boolean climate = prefs.getBoolean("climate", false);
        long now = System.currentTimeMillis();
        boolean flashed = (now - prefs.getLong("flashed_at", 0)) < 4000;
        boolean honked = (now - prefs.getLong("honked_at", 0)) < 4000;
        boolean found = (now - prefs.getLong("found_at", 0)) < 4000;

        RemoteViews card = new RemoteViews(context.getPackageName(), R.layout.widget_bmw);
        card.setImageViewBitmap(R.id.bmw_canvas,
                BrandType.renderBmwControlCard(context, m, width, height,
                        locked, climate, flashed, honked, found));

        int base = 300 + m.ordinal() * 20;
        int flags = PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT;
        bindShortcuts(context, card);
        card.setOnClickPendingIntent(R.id.bmw_btn_flash, broadcast(context, ACTION_FLASH, base + 4, flags));
        card.setOnClickPendingIntent(R.id.bmw_btn_horn, broadcast(context, ACTION_HORN, base + 5, flags));

        Intent open = new Intent(context, ControlsActivity.class)
                .putExtra("car_key", m.key)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent openPi = PendingIntent.getActivity(context, base + 7, open, flags);
        card.setOnClickPendingIntent(R.id.bmw_car_box, openPi);
        return card;
    }

    void bindShortcuts(Context context, RemoteViews card) {
        int base = 300 + model().ordinal() * 20;
        int flags = PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT;
        card.setOnClickPendingIntent(R.id.bmw_btn_lock, broadcast(context, ACTION_LOCK, base + 1, flags));
        card.setOnClickPendingIntent(R.id.bmw_btn_unlock, broadcast(context, ACTION_UNLOCK, base + 2, flags));
        card.setOnClickPendingIntent(R.id.bmw_btn_climate, broadcast(context, ACTION_CLIMATE, base + 3, flags));
        card.setOnClickPendingIntent(R.id.bmw_btn_find, broadcast(context, ACTION_FIND, base + 6, flags));
    }

    private PendingIntent broadcast(Context context, String action, int requestCode, int flags) {
        return PendingIntent.getBroadcast(context, requestCode,
                new Intent(context, getClass()).setAction(action), flags);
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
                    options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 158)));
        }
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
            case ACTION_LOCK:
                prefs.edit().putBoolean("locked", true).putLong("updated", now).apply();
                CarPrefs.redrawModel(context, m);
                Toast.makeText(context, "My BMW：已锁止车辆", Toast.LENGTH_SHORT).show();
                break;
            case ACTION_UNLOCK:
                prefs.edit().putBoolean("locked", false).putLong("updated", now).apply();
                CarPrefs.redrawModel(context, m);
                Toast.makeText(context, "My BMW：已解锁车辆", Toast.LENGTH_SHORT).show();
                break;
            case ACTION_CLIMATE: {
                boolean next = !prefs.getBoolean("climate", false);
                prefs.edit().putBoolean("climate", next).putLong("updated", now).apply();
                CarPrefs.redrawModel(context, m);
                Toast.makeText(context, next ? "My BMW：已开启通风" : "My BMW：已关闭通风", Toast.LENGTH_SHORT).show();
                break;
            }
            case ACTION_FLASH:
                prefs.edit().putLong("flashed_at", now).putLong("updated", now).apply();
                CarPrefs.redrawModel(context, m);
                Toast.makeText(context, "My BMW：已闪灯", Toast.LENGTH_SHORT).show();
                break;
            case ACTION_HORN:
                prefs.edit().putLong("honked_at", now).putLong("updated", now).apply();
                CarPrefs.redrawModel(context, m);
                Toast.makeText(context, "My BMW：已鸣笛", Toast.LENGTH_SHORT).show();
                break;
            case ACTION_FIND:
                prefs.edit().putLong("found_at", now).putLong("updated", now).apply();
                CarPrefs.redrawModel(context, m);
                Toast.makeText(context, "My BMW：已发送寻车指令", Toast.LENGTH_SHORT).show();
                break;
            default:
                super.onReceive(context, intent);
                break;
        }
    }
}
