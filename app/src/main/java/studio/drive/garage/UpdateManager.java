package studio.drive.garage;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.util.Base64;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

final class UpdateManager {
    private static final String GITEE_OWNER = "subwayrs";
    private static final String GITEE_REPO = "pocket-garage";
    private static final String RELEASES_API =
            "https://gitee.com/api/v5/repos/" + GITEE_OWNER + "/" + GITEE_REPO + "/releases/latest";
    private static final String MANIFEST_API =
            "https://gitee.com/api/v5/repos/" + GITEE_OWNER + "/" + GITEE_REPO + "/contents/update.json";
    static final String RELEASES_PAGE =
            "https://gitee.com/" + GITEE_OWNER + "/" + GITEE_REPO + "/releases";
    private static final String USER_AGENT = "PocketGarage/" + BuildConfig.VERSION_NAME + " (Android)";

    static final class UpdateInfo {
        int versionCode;
        String versionName = "";
        String changelog = "";
        String apkUrl = "";
        String releaseUrl = RELEASES_PAGE;
    }

    static String currentVersionName(Context context) {
        try {
            PackageInfo info = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
            return info.versionName != null ? info.versionName : BuildConfig.VERSION_NAME;
        } catch (PackageManager.NameNotFoundException ignored) {
            return BuildConfig.VERSION_NAME;
        }
    }

    @SuppressWarnings("deprecation")
    private static int currentVersionCode(Context context) {
        try {
            PackageInfo info = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
            return Build.VERSION.SDK_INT >= 28 ? (int) info.getLongVersionCode() : info.versionCode;
        } catch (PackageManager.NameNotFoundException ignored) {
            return 0;
        }
    }

    static void checkUpdate(Activity activity, boolean silent) {
        final int localCode = currentVersionCode(activity);
        final String localName = currentVersionName(activity);

        new Thread(() -> {
            UpdateInfo fromRelease = null;
            UpdateInfo fromManifest = null;
            try {
                fromRelease = fetchFromReleases();
            } catch (Throwable ignored) {
            }
            try {
                fromManifest = fetchFromManifest();
            } catch (Throwable ignored) {
            }

            final UpdateInfo best = pickBest(fromRelease, fromManifest);
            activity.runOnUiThread(() -> {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                if (best == null || best.versionName.isEmpty()) {
                    if (!silent) {
                        Toast.makeText(activity, "检查更新失败，请检查网络后重试", Toast.LENGTH_SHORT).show();
                    }
                    return;
                }

                boolean hasNew = (best.versionCode > 0 && best.versionCode > localCode)
                        || compareSemver(best.versionName, localName) > 0;
                if (hasNew) {
                    showUpdateDialog(activity, localName, best);
                } else if (!silent) {
                    new AlertDialog.Builder(activity)
                            .setTitle("已是最新版本")
                            .setMessage("当前版本：v" + localName + "（已与 Gitee 最新发布同步）")
                            .setNegativeButton("查看发布页", (d, w) -> openBrowser(activity, RELEASES_PAGE))
                            .setPositiveButton("确定", null)
                            .show();
                }
            });
        }).start();
    }

    private static UpdateInfo pickBest(UpdateInfo a, UpdateInfo b) {
        if (a == null) return b;
        if (b == null) return a;
        int cmp = compareSemver(a.versionName, b.versionName);
        if (cmp > 0) {
            if (a.apkUrl.isEmpty() && !b.apkUrl.isEmpty()) a.apkUrl = b.apkUrl;
            if (a.changelog.isEmpty() && !b.changelog.isEmpty()) a.changelog = b.changelog;
            return a;
        }
        if (cmp < 0) {
            if (b.apkUrl.isEmpty() && !a.apkUrl.isEmpty()) b.apkUrl = a.apkUrl;
            if (b.changelog.isEmpty() && !a.changelog.isEmpty()) b.changelog = a.changelog;
            return b;
        }
        // Same version: merge metadata and prefer manifest versionCode + release asset URL
        UpdateInfo merged = new UpdateInfo();
        merged.versionName = !a.versionName.isEmpty() ? a.versionName : b.versionName;
        merged.versionCode = Math.max(a.versionCode, b.versionCode);
        merged.changelog = !b.changelog.isEmpty() ? b.changelog : a.changelog;
        merged.apkUrl = !a.apkUrl.isEmpty() ? a.apkUrl : b.apkUrl;
        merged.releaseUrl = !a.releaseUrl.isEmpty() ? a.releaseUrl : b.releaseUrl;
        return merged;
    }

    private static UpdateInfo fetchFromReleases() throws Exception {
        String body = httpGetString(RELEASES_API);
        if (body == null || body.isEmpty()) return null;
        JSONObject obj = new JSONObject(body);
        String tag = stripV(obj.optString("tag_name", ""));
        if (tag.isEmpty()) return null;

        UpdateInfo info = new UpdateInfo();
        info.versionName = tag;
        info.changelog = obj.optString("body", "").trim();
        String htmlUrl = obj.optString("html_url", "");
        info.releaseUrl = htmlUrl.isEmpty() ? RELEASES_PAGE : htmlUrl;

        JSONArray assets = obj.optJSONArray("assets");
        if (assets != null) {
            for (int i = 0; i < assets.length(); i++) {
                JSONObject asset = assets.optJSONObject(i);
                if (asset == null) continue;
                String name = asset.optString("name", "");
                String url = asset.optString("browser_download_url", "");
                if (name.toLowerCase().endsWith(".apk") && !url.isEmpty()) {
                    info.apkUrl = url;
                    break;
                }
            }
        }
        return info;
    }

    private static UpdateInfo fetchFromManifest() throws Exception {
        String body = httpGetString(MANIFEST_API);
        if (body == null || body.isEmpty()) return null;
        JSONObject wrapper = new JSONObject(body);
        String encoded = wrapper.optString("content", "");
        if (encoded.isEmpty()) return null;
        byte[] decoded = Base64.decode(encoded, Base64.DEFAULT);
        JSONObject obj = new JSONObject(new String(decoded, StandardCharsets.UTF_8));

        UpdateInfo info = new UpdateInfo();
        info.versionCode = obj.optInt("versionCode", 0);
        info.versionName = stripV(obj.optString("versionName", ""));
        info.changelog = obj.optString("changelog", "").trim();
        info.apkUrl = obj.optString("apkUrl", "").trim();
        String relUrl = obj.optString("releaseUrl", "").trim();
        info.releaseUrl = relUrl.isEmpty() ? RELEASES_PAGE : relUrl;
        return info;
    }

    private static String httpGetString(String urlStr) throws Exception {
        HttpURLConnection conn = openFollowingRedirects(urlStr, 5);
        try {
            int code = conn.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) return null;
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line).append('\n');
                }
                return sb.toString();
            }
        } finally {
            conn.disconnect();
        }
    }

    private static HttpURLConnection openFollowingRedirects(String urlStr, int maxHops) throws Exception {
        String current = urlStr;
        for (int hop = 0; hop <= maxHops; hop++) {
            HttpURLConnection conn = (HttpURLConnection) new URL(current).openConnection();
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(12000);
            conn.setRequestProperty("User-Agent", USER_AGENT);
            int code = conn.getResponseCode();
            if (code == HttpURLConnection.HTTP_MOVED_TEMP
                    || code == HttpURLConnection.HTTP_MOVED_PERM
                    || code == HttpURLConnection.HTTP_SEE_OTHER
                    || code == 307 || code == 308) {
                String location = conn.getHeaderField("Location");
                conn.disconnect();
                if (location == null || location.isEmpty()) {
                    throw new Exception("Empty redirect location");
                }
                current = new URL(new URL(current), location).toString();
                continue;
            }
            return conn;
        }
        throw new Exception("Too many redirects");
    }

    private static void showUpdateDialog(Activity activity, String localName, UpdateInfo info) {
        StringBuilder msg = new StringBuilder();
        msg.append("当前版本：v").append(localName).append("  →  最新：v").append(info.versionName);
        if (!info.changelog.isEmpty()) {
            msg.append("\n\n").append(info.changelog);
        }
        AlertDialog.Builder b = new AlertDialog.Builder(activity)
                .setTitle("发现新版本 v" + info.versionName)
                .setMessage(msg.toString())
                .setNegativeButton("稍后", null)
                .setNeutralButton("浏览器下载", (d, w) -> openBrowser(activity, info.releaseUrl));
        if (!info.apkUrl.isEmpty()) {
            b.setPositiveButton("立即更新", (d, w) -> downloadAndInstall(activity, info));
        } else {
            b.setPositiveButton("前往下载", (d, w) -> openBrowser(activity, info.releaseUrl));
        }
        b.show();
    }

    private static void downloadAndInstall(Activity activity, UpdateInfo info) {
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(20 * activity.getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad / 2, pad, pad / 2);

        TextView status = new TextView(activity);
        status.setText("正在连接 Gitee 下载...");
        status.setTextColor(0xFF2B2E35);
        status.setTextSize(14);
        box.addView(status);

        ProgressBar bar = new ProgressBar(activity, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        bar.setIndeterminate(true);
        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(-1, -2);
        barLp.topMargin = pad / 2;
        box.addView(bar, barLp);

        AlertDialog progressDialog = new AlertDialog.Builder(activity)
                .setTitle("更新至 v" + info.versionName)
                .setView(box)
                .setCancelable(false)
                .show();

        new Thread(() -> {
            File target = new File(ApkFileProvider.updatesDir(activity),
                    "PocketGarage-v" + safeFileName(info.versionName) + ".apk");
            File temp = new File(target.getParentFile(), target.getName() + ".part");
            boolean ok = false;
            boolean badMagic = false;
            try {
                HttpURLConnection conn = openFollowingRedirects(info.apkUrl, 6);
                try {
                    if (conn.getResponseCode() != HttpURLConnection.HTTP_OK) {
                        throw new Exception("HTTP " + conn.getResponseCode());
                    }
                    long total = conn.getContentLengthLong();
                    try (InputStream in = new BufferedInputStream(conn.getInputStream());
                         FileOutputStream out = new FileOutputStream(temp)) {
                        byte[] buf = new byte[16384];
                        long readTotal = 0;
                        int n;
                        long lastUi = 0;
                        while ((n = in.read(buf)) != -1) {
                            out.write(buf, 0, n);
                            readTotal += n;
                            long now = System.currentTimeMillis();
                            if (now - lastUi > 120) {
                                lastUi = now;
                                final long cur = readTotal;
                                final long tot = total;
                                activity.runOnUiThread(() -> {
                                    if (tot > 0) {
                                        int pct = (int) Math.min(100, cur * 100 / tot);
                                        bar.setIndeterminate(false);
                                        bar.setProgress(pct);
                                        status.setText("已下载 " + pct + "%（" + (cur / 1024) + " / " + (tot / 1024) + " KB）");
                                    } else {
                                        status.setText("已下载 " + (cur / 1024) + " KB...");
                                    }
                                });
                            }
                        }
                    }
                } finally {
                    conn.disconnect();
                }

                if (temp.length() < 100 * 1024 || !hasApkZipMagic(temp)) {
                    badMagic = true;
                    //noinspection ResultOfMethodCallIgnored
                    temp.delete();
                } else {
                    if (target.exists()) {
                        //noinspection ResultOfMethodCallIgnored
                        target.delete();
                    }
                    ok = temp.renameTo(target);
                }
            } catch (Throwable ignored) {
                //noinspection ResultOfMethodCallIgnored
                temp.delete();
            }

            final boolean finalOk = ok;
            final boolean finalBadMagic = badMagic;
            activity.runOnUiThread(() -> {
                if (progressDialog.isShowing()) progressDialog.dismiss();
                if (activity.isFinishing() || activity.isDestroyed()) return;
                if (finalOk) {
                    installApk(activity, target);
                } else if (finalBadMagic) {
                    new AlertDialog.Builder(activity)
                            .setTitle("请使用浏览器下载")
                            .setMessage("Gitee 匿名直链限制了应用内下载，请点下方按钮打开 Gitee 发布页下载安装。")
                            .setNegativeButton("取消", null)
                            .setPositiveButton("打开 Gitee 下载页", (d, w) -> openBrowser(activity, info.releaseUrl))
                            .show();
                } else {
                    new AlertDialog.Builder(activity)
                            .setTitle("下载失败")
                            .setMessage("未能完成安装包下载，您可以重试或前往 Gitee 发布页手动下载。")
                            .setNegativeButton("取消", null)
                            .setPositiveButton("打开 Gitee 下载页", (d, w) -> openBrowser(activity, info.releaseUrl))
                            .show();
                }
            });
        }).start();
    }

    private static boolean hasApkZipMagic(File file) {
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] magic = new byte[4];
            if (fis.read(magic) != 4) return false;
            return magic[0] == 0x50 && magic[1] == 0x4B && magic[2] == 0x03 && magic[3] == 0x04;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void installApk(Activity activity, File apkFile) {
        if (Build.VERSION.SDK_INT >= 26 && !activity.getPackageManager().canRequestPackageInstalls()) {
            new AlertDialog.Builder(activity)
                    .setTitle("需要安装权限")
                    .setMessage("安装包已下载完成，请在系统设置中允许「随身车库」安装未知应用后返回重试。")
                    .setNegativeButton("取消", null)
                    .setPositiveButton("去授权", (d, w) -> {
                        try {
                            Intent perm = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                    Uri.parse("package:" + activity.getPackageName()));
                            activity.startActivity(perm);
                        } catch (Throwable ignored) {
                        }
                    })
                    .show();
            return;
        }
        try {
            Uri uri = ApkFileProvider.uriForFile(activity, apkFile);
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, "application/vnd.android.package-archive");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(intent);
        } catch (Throwable ignored) {
            Toast.makeText(activity, "无法调起系统安装器，请手动前往 Gitee 下载", Toast.LENGTH_LONG).show();
        }
    }

    private static void openBrowser(Context context, String url) {
        try {
            context.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Throwable ignored) {
            Toast.makeText(context, "无法打开浏览器", Toast.LENGTH_SHORT).show();
        }
    }

    private static String stripV(String v) {
        v = v == null ? "" : v.trim();
        if (v.startsWith("v") || v.startsWith("V")) v = v.substring(1);
        return v.trim();
    }

    private static String safeFileName(String v) {
        return v.replaceAll("[^0-9A-Za-z._-]", "_");
    }

    static int compareSemver(String a, String b) {
        String[] pa = stripV(a).split("\\.");
        String[] pb = stripV(b).split("\\.");
        int len = Math.max(pa.length, pb.length);
        for (int i = 0; i < len; i++) {
            int na = parsePart(i < pa.length ? pa[i] : "0");
            int nb = parsePart(i < pb.length ? pb[i] : "0");
            if (na != nb) return Integer.compare(na, nb);
        }
        return 0;
    }

    private static int parsePart(String s) {
        String digits = s.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) return 0;
        try {
            return Integer.parseInt(digits);
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }
}
