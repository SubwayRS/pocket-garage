package studio.drive.garage;

import android.app.Activity;
import android.app.AlertDialog;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public final class MainActivity extends Activity {
    private int currentBrand = CarModel.BRAND_PORSCHE;
    private int contentWidth;
    private final TextView[] tabViews = new TextView[3];
    private LinearLayout listContainer;
    private boolean rebuilding;
    private final SharedPreferences.OnSharedPreferenceChangeListener listener = (prefs, key) -> {
        if (rebuilding || "updated".equals(key)) return;
        rebuildList();
    };

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private TextView label(String text, int size, int color) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextColor(color);
        view.setTextSize(size);
        return view;
    }

    private TextView button(String text, int bgColor, int textColor, Runnable onClick) {
        TextView btn = label(text, 14, textColor);
        btn.setGravity(Gravity.CENTER);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(bgColor);
        shape.setCornerRadius(dp(14));
        btn.setBackground(shape);
        btn.setOnClickListener(v -> onClick.run());
        return btn;
    }

    @Override
    public void onCreate(Bundle savedState) {
        super.onCreate(savedState);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFFEFF1F4);
        scroll.setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets;
        });
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        LinearLayout stack = new LinearLayout(this);
        stack.setOrientation(LinearLayout.VERTICAL);
        stack.setGravity(Gravity.CENTER_HORIZONTAL);
        stack.setPadding(dp(16), dp(22), dp(16), dp(28));
        scroll.addView(stack);

        contentWidth = Math.min(dp(420), getResources().getDisplayMetrics().widthPixels - dp(32));

        LinearLayout headerRow = new LinearLayout(this);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView heading = label("随身车库", 26, 0xFF14161A);
        heading.setTypeface(Typeface.DEFAULT_BOLD);
        headerRow.addView(heading, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView checkBtn = button("检查更新", 0xFFE1E5EC, 0xFF1B1D22,
                () -> UpdateManager.checkUpdate(this, false));
        checkBtn.setTextSize(12.5f);
        checkBtn.setPadding(dp(12), dp(6), dp(12), dp(6));
        headerRow.addView(checkBtn, -2, dp(34));
        stack.addView(headerRow, contentWidth, -2);

        TextView intro = label("保时捷 · 宝马 · 奔驰 离线高仿桌面小组件 · v" + UpdateManager.currentVersionName(this),
                13, 0xFF646974);
        intro.setPadding(0, dp(5), 0, dp(10));
        stack.addView(intro, contentWidth, -2);

        // Global options card
        LinearLayout opts = new LinearLayout(this);
        opts.setOrientation(LinearLayout.VERTICAL);
        opts.setPadding(dp(14), dp(8), dp(14), dp(8));
        GradientDrawable optsBg = new GradientDrawable();
        optsBg.setColor(0xFFFFFFFF);
        optsBg.setCornerRadius(dp(16));
        opts.setBackground(optsBg);

        Switch darkSwitch = new Switch(this);
        darkSwitch.setText("深色模式（关闭后为浅色）");
        darkSwitch.setTextSize(14);
        darkSwitch.setTextColor(0xFF2B2E35);
        darkSwitch.setChecked(CarPrefs.isDark(this));
        darkSwitch.setOnCheckedChangeListener((v, checked) -> {
            CarPrefs.setDark(this, checked);
            rebuildList();
        });
        opts.addView(darkSwitch, -1, dp(40));

        Switch metricSwitch = new Switch(this);
        metricSwitch.setText("中文和公里（关闭后显示英文和英里）");
        metricSwitch.setTextSize(14);
        metricSwitch.setTextColor(0xFF2B2E35);
        metricSwitch.setChecked(CarPrefs.isMetric(this));
        metricSwitch.setOnCheckedChangeListener((v, checked) -> {
            CarPrefs.setMetric(this, checked);
            rebuildList();
        });
        opts.addView(metricSwitch, -1, dp(40));

        Switch compactSwitch = new Switch(this);
        compactSwitch.setText("保时捷 4×2 显示快捷车控键（关闭为官方纯净版）");
        compactSwitch.setTextSize(13.5f);
        compactSwitch.setTextColor(0xFF2B2E35);
        compactSwitch.setChecked(CarPrefs.showCompactControls(this));
        compactSwitch.setOnCheckedChangeListener((v, checked) -> {
            CarPrefs.setShowCompactControls(this, checked);
            rebuildList();
        });
        opts.addView(compactSwitch, -1, dp(40));

        Switch benzBarSwitch = new Switch(this);
        benzBarSwitch.setText("奔驰 4×2 显示底部车控栏（关闭为官方纯净版）");
        benzBarSwitch.setTextSize(13.5f);
        benzBarSwitch.setTextColor(0xFF2B2E35);
        benzBarSwitch.setChecked(CarPrefs.showBenzShortcuts(this));
        benzBarSwitch.setOnCheckedChangeListener((v, checked) -> {
            CarPrefs.setShowBenzShortcuts(this, checked);
            rebuildList();
        });
        opts.addView(benzBarSwitch, -1, dp(40));

        stack.addView(opts, contentWidth, -2);

        // 3-Brand Segmented Tab Bar
        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setPadding(dp(4), dp(4), dp(4), dp(4));
        GradientDrawable tabsBg = new GradientDrawable();
        tabsBg.setColor(0xFFE1E5EC);
        tabsBg.setCornerRadius(dp(15));
        tabs.setBackground(tabsBg);
        LinearLayout.LayoutParams tabLp = new LinearLayout.LayoutParams(contentWidth, dp(46));
        tabLp.topMargin = dp(14);

        String[] names = {"保时捷", "宝马", "奔驰"};
        for (int i = 0; i < 3; i++) {
            final int brand = i;
            TextView tv = label(names[i], 14, 0xFF14161A);
            tv.setGravity(Gravity.CENTER);
            tv.setTypeface(Typeface.DEFAULT_BOLD);
            tv.setOnClickListener(v -> {
                currentBrand = brand;
                styleTabs();
                rebuildList();
            });
            tabViews[i] = tv;
            tabs.addView(tv, new LinearLayout.LayoutParams(0, -1, 1f));
        }
        stack.addView(tabs, tabLp);

        listContainer = new LinearLayout(this);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        stack.addView(listContainer, contentWidth, -2);

        TextView help = label("OPPO Find N5（ColorOS 15）也可以在桌面双指捏合 →「卡片」→ 滑到底部「插件」→「随身车库」中选择任意车型添加。", 12, 0xFF6B707B);
        help.setPadding(0, dp(20), 0, 0);
        stack.addView(help, contentWidth, -2);

        styleTabs();
        setContentView(scroll);
        UpdateManager.checkUpdate(this, true);
    }

    private void styleTabs() {
        for (int i = 0; i < 3; i++) {
            boolean active = (i == currentBrand);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(active ? 0xFF1B1D22 : 0x00000000);
            bg.setCornerRadius(dp(12));
            tabViews[i].setBackground(bg);
            tabViews[i].setTextColor(active ? 0xFFFFFFFF : 0xFF4B515C);
        }
    }

    private void rebuildList() {
        if (listContainer == null || rebuilding) return;
        rebuilding = true;
        try {
            rebuildListInner();
        } finally {
            rebuilding = false;
        }
    }

    private void rebuildListInner() {
        listContainer.removeAllViews();
        float density = getResources().getDisplayMetrics().density;
        float wDp = contentWidth / density;

        for (CarModel m : CarModel.values()) {
            if (m.brand != currentBrand) continue;

            LinearLayout secHeader = new LinearLayout(this);
            secHeader.setOrientation(LinearLayout.HORIZONTAL);
            secHeader.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams shParams = new LinearLayout.LayoutParams(contentWidth, -2);
            shParams.topMargin = dp(20);
            TextView secTitle = label(m.label, 18, 0xFF14161A);
            secTitle.setTypeface(Typeface.DEFAULT_BOLD);
            secHeader.addView(secTitle, new LinearLayout.LayoutParams(0, -2, 1f));

            TextView editBtn = button("自定义数据", 0xFFE1E5EC, 0xFF242830, () -> showEditDialog(m));
            editBtn.setPadding(dp(12), dp(6), dp(12), dp(6));
            secHeader.addView(editBtn, -2, dp(34));
            listContainer.addView(secHeader, shParams);

            if (m.brand == CarModel.BRAND_PORSCHE) {
                boolean elec = m.electric;
                CarWidget cw = elec ? new CarWidget.Taycan() : new CarWidget.Carrera();
                float ratio = CarPrefs.showCompactControls(this) ? .56f : .48f;
                FrameLayout sf = new FrameLayout(this);
                LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(contentWidth, Math.round(contentWidth * ratio));
                sLp.topMargin = dp(10);
                sf.addView(cw.render(this, wDp, wDp * ratio).apply(this, sf));
                listContainer.addView(sf, sLp);

                TextView pinStatus = button("＋  添加 4×2 小组件到桌面", 0xFF1B1D22, 0xFFFFFFFF,
                        () -> pinWidget(cw.getClass(), cw.render(this)));
                LinearLayout.LayoutParams psLp = new LinearLayout.LayoutParams(contentWidth, dp(45));
                psLp.topMargin = dp(9);
                listContainer.addView(pinStatus, psLp);

                RemoteWidget rw = elec ? new RemoteWidget.Taycan() : new RemoteWidget.Carrera();
                FrameLayout rf = new FrameLayout(this);
                float remoteHeight = wDp * RemoteWidget.HEIGHT / RemoteWidget.WIDTH;
                LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(contentWidth, Math.round(remoteHeight * density));
                rLp.topMargin = dp(14);
                rf.addView(rw.render(this, wDp, remoteHeight).apply(this, rf));
                listContainer.addView(rf, rLp);

                TextView pinRemote = button("＋  添加 4×4 远程控制到桌面", 0xFFFFFFFF, 0xFF1B1D22,
                        () -> pinWidget(rw.getClass(), rw.render(this)));
                LinearLayout.LayoutParams prLp = new LinearLayout.LayoutParams(contentWidth, dp(43));
                prLp.topMargin = dp(8);
                listContainer.addView(pinRemote, prLp);
            } else if (m.brand == CarModel.BRAND_BMW) {
                BmwWidget bw = BmwWidget.forModel(m);
                float cRatio = .47f;
                FrameLayout bf = new FrameLayout(this);
                LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(contentWidth, Math.round(contentWidth * cRatio));
                bLp.topMargin = dp(10);
                bf.addView(bw.render(this, wDp, wDp * cRatio).apply(this, bf));
                listContainer.addView(bf, bLp);

                TextView pinCtrl = button("＋  添加官方 4×2 车控到桌面", 0xFF1B499B, 0xFFFFFFFF,
                        () -> pinWidget(bw.getClass(), bw.render(this)));
                LinearLayout.LayoutParams pcLp = new LinearLayout.LayoutParams(contentWidth, dp(44));
                pcLp.topMargin = dp(8);
                listContainer.addView(pinCtrl, pcLp);

                BmwOverviewWidget ov = BmwOverviewWidget.forModel(m);
                float oRatio = .50f;
                FrameLayout of = new FrameLayout(this);
                LinearLayout.LayoutParams oLp = new LinearLayout.LayoutParams(contentWidth, Math.round(contentWidth * oRatio));
                oLp.topMargin = dp(12);
                of.addView(ov.render(this, wDp, wDp * oRatio).apply(this, of));
                listContainer.addView(of, oLp);

                TextView pinOv = button("＋  添加蓝底总览 4×2（拉高显示四键）", 0xFF1B1D22, 0xFFFFFFFF,
                        () -> pinWidget(ov.getClass(), ov.render(this)));
                LinearLayout.LayoutParams poLp = new LinearLayout.LayoutParams(contentWidth, dp(44));
                poLp.topMargin = dp(8);
                listContainer.addView(pinOv, poLp);
            } else {
                BenzWidget mw = BenzWidget.forModel(m);
                float ratio = 190f / 336f;
                FrameLayout mf = new FrameLayout(this);
                LinearLayout.LayoutParams mLp = new LinearLayout.LayoutParams(contentWidth, Math.round(contentWidth * ratio));
                mLp.topMargin = dp(10);
                mf.addView(mw.render(this, wDp, wDp * ratio).apply(this, mf));
                listContainer.addView(mf, mLp);

                TextView pinBtn = button("＋  添加 4×2 小组件到桌面", 0xFF14161A, 0xFFFFFFFF,
                        () -> pinWidget(mw.getClass(), mw.render(this)));
                LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(contentWidth, dp(45));
                pLp.topMargin = dp(9);
                listContainer.addView(pinBtn, pLp);
            }
        }
    }

    private void showEditDialog(CarModel model) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(20), dp(10), dp(20), 0);

        EditText nameInput = addField(form, "显示名称（留空恢复默认）",
                CarPrefs.prefs(this, model).getString("name", ""), InputType.TYPE_CLASS_TEXT);
        EditText energyInput = addField(form, model.electric ? "电量（%）" : "油量（%）",
                String.valueOf(CarPrefs.energy(this, model)), InputType.TYPE_CLASS_NUMBER);
        EditText rangeInput = addField(form, "续航里程（km）",
                String.valueOf(CarPrefs.rangeKm(this, model)), InputType.TYPE_CLASS_NUMBER);
        EditText mileageInput = addField(form, "总里程（km）",
                String.valueOf(CarPrefs.mileageKm(this, model)), InputType.TYPE_CLASS_NUMBER);

        new AlertDialog.Builder(this)
                .setTitle(model.label + " 自定义数据")
                .setView(form)
                .setNegativeButton("取消", null)
                .setPositiveButton("保存", (dialog, which) -> {
                    int energy = parseInt(energyInput, CarPrefs.energy(this, model));
                    int range = parseInt(rangeInput, CarPrefs.rangeKm(this, model));
                    int mileage = parseInt(mileageInput, CarPrefs.mileageKm(this, model));
                    CarPrefs.saveCustom(this, model, nameInput.getText().toString(), energy, range, mileage);
                    rebuildList();
                    Toast.makeText(this, "已保存并同步到桌面小组件", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private EditText addField(LinearLayout parent, String caption, String initial, int inputType) {
        TextView tv = label(caption, 12, 0xFF5A5F69);
        tv.setPadding(0, dp(8), 0, dp(2));
        parent.addView(tv);
        EditText et = new EditText(this);
        et.setText(initial);
        et.setInputType(inputType);
        et.setSingleLine(true);
        parent.addView(et);
        return et;
    }

    private int parseInt(EditText et, int fallback) {
        try {
            return Integer.parseInt(et.getText().toString().trim());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private void pinWidget(Class<?> provider, android.widget.RemoteViews preview) {
        AppWidgetManager manager = getSystemService(AppWidgetManager.class);
        Bundle options = new Bundle();
        options.putParcelable(AppWidgetManager.EXTRA_APPWIDGET_PREVIEW, preview);
        if (!manager.isRequestPinAppWidgetSupported() ||
                !manager.requestPinAppWidget(new ComponentName(this, provider), options, null)) {
            Toast.makeText(this, "请从桌面插件列表添加随身车库", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        rebuildList();
        CarPrefs.display(this).registerOnSharedPreferenceChangeListener(listener);
        for (CarModel m : CarModel.values()) {
            CarPrefs.prefs(this, m).registerOnSharedPreferenceChangeListener(listener);
        }
    }

    @Override
    protected void onStop() {
        CarPrefs.display(this).unregisterOnSharedPreferenceChangeListener(listener);
        for (CarModel m : CarModel.values()) {
            CarPrefs.prefs(this, m).unregisterOnSharedPreferenceChangeListener(listener);
        }
        super.onStop();
    }
}
