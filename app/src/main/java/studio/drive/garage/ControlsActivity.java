package studio.drive.garage;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class ControlsActivity extends Activity {
    private CarModel model;
    private boolean dark;
    private SharedPreferences state;
    private TextView feedback;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        String key = getIntent().getStringExtra("car_key");
        if (key != null) {
            model = CarModel.fromKey(key);
        } else {
            model = getIntent().getBooleanExtra("electric", true) ? CarModel.TAYCAN : CarModel.CARRERA;
        }
        dark = CarPrefs.isDark(this);
        state = CarPrefs.prefs(this, model);
        getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        setFinishOnTouchOutside(true);

        int primary = dark ? Color.WHITE : 0xFF111214;
        int secondary = dark ? 0xFFC2CAD4 : 0xFF6B6E75;

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(12), dp(22), dp(12), dp(14));
        body.setBackgroundResource(dark ? R.drawable.surface : R.drawable.surface_light);

        TextView heading = new TextView(this);
        heading.setText(CarPrefs.displayName(this, model, CarPrefs.isMetric(this)));
        heading.setGravity(Gravity.CENTER);
        heading.setTextSize(20);
        heading.setTextColor(primary);
        body.addView(heading);

        feedback = new TextView(this);
        feedback.setGravity(Gravity.CENTER);
        feedback.setTextSize(14);
        feedback.setTextColor(secondary);
        feedback.setPadding(0, dp(6), 0, dp(12));
        body.addView(feedback);

        getLayoutInflater().inflate(R.layout.car_controls, body, true);

        TextView settings = new TextView(this);
        settings.setText("车辆参数与主题设置");
        settings.setGravity(Gravity.CENTER);
        settings.setTextSize(13);
        settings.setTextColor(secondary);
        settings.setPadding(0, dp(10), 0, dp(4));
        settings.setOnClickListener(v -> {
            startActivity(new Intent(this, MainActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP));
            finish();
        });
        body.addView(settings);

        setContentView(body);
        int width = Math.min(dp(370), getResources().getDisplayMetrics().widthPixels - dp(40));
        getWindow().setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        showState(state.getBoolean("locked", true) ? "车辆已锁止" : "车辆已解锁");
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private int brandAccent() {
        if (model.brand == CarModel.BRAND_BMW) return dark ? 0xFF4DA0FF : 0xFF1C69D4;
        if (model.brand == CarModel.BRAND_BENZ) return dark ? 0xFF2EC5FF : 0xFF0088C6;
        return dark ? 0xFF4ADE80 : 0xFF19874E;
    }

    private void showState(String message) {
        feedback.setText(message);
        boolean locked = state.getBoolean("locked", true);
        button(R.id.lock, locked ? R.drawable.unlock : R.drawable.lock, locked ? "解锁" : "锁止",
                !locked, true, () -> toggle("locked", locked, "车辆已锁止", "车辆已解锁"));
        boolean climate = state.getBoolean("climate", false);
        button(R.id.climate, R.drawable.climate, "控温", climate, false,
                () -> toggle("climate", climate, "远程控温 22°C", "远程控温已关"));
        boolean lights = state.getBoolean("lights", false);
        button(R.id.lights, R.drawable.lights, "车灯", lights, false,
                () -> toggle("lights", lights, "车灯已开启", "车灯已关闭"));
        button(R.id.horn, R.drawable.horn, "鸣笛", false, false, () -> {
            state.edit().putLong("honked_at", System.currentTimeMillis())
                    .putLong("found_at", System.currentTimeMillis())
                    .putLong("updated", System.currentTimeMillis()).apply();
            CarPrefs.redrawModel(this, model);
            showState("已发送鸣笛闪灯指令");
            feedback.announceForAccessibility("已发送鸣笛闪灯指令");
        });
    }

    private void button(int id, int icon, String text, boolean active, boolean warn, Runnable action) {
        TextView button = findViewById(id);
        int idle = dark ? Color.WHITE : 0xFF141518;
        int accent = warn ? (dark ? 0xFFF59E0B : 0xFFC27803) : brandAccent();
        int color = active ? accent : idle;
        Drawable drawable = getDrawable(icon).mutate();
        drawable.setTint(color);
        button.setTextColor(color);
        button.setText(text);
        button.setCompoundDrawablesWithIntrinsicBounds(null, drawable, null, null);
        button.setCompoundDrawablePadding(dp(8));
        button.setOnClickListener(view -> action.run());
    }

    private void toggle(String key, boolean previous, String on, String off) {
        state.edit().putBoolean(key, !previous).putLong("updated", System.currentTimeMillis()).apply();
        CarPrefs.redrawModel(this, model);
        showState(previous ? off : on);
    }
}
