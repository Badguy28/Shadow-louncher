package com.shadow.launcher;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.WallpaperManager;
import android.content.*;
import android.content.pm.ResolveInfo;
import android.graphics.*;
import android.graphics.drawable.*;
import android.hardware.camera2.*;
import android.os.SystemClock;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.net.URL;
import java.util.*;

public class MainActivity extends Activity {
    static final int[] COLORS = {0xFFE5152F, 0xFF8B3DFF, 0xFF00B8D9, 0xFF9E9E9E};
    int accent;
    boolean drawer;
    List<ResolveInfo> apps;

    @Override public void onCreate(Bundle b) { super.onCreate(b); }
    int level = 100;
    boolean charging, torch;
    final BroadcastReceiver battery = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            level = i.getIntExtra("level", 0) * 100 / Math.max(1, i.getIntExtra("scale", 100));
            charging = i.getIntExtra("plugged", 0) != 0;
        }
    };
    @Override public void onResume() {
        super.onResume();
        registerReceiver(battery, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        load(); showHome();
    }
    @Override public void onPause() { super.onPause(); unregisterReceiver(battery); }

    float downX, downY;
    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_DOWN) { downX = e.getX(); downY = e.getY(); }
        if (e.getAction() == MotionEvent.ACTION_UP && !drawer && downY - e.getY() > dp(90)
                && Math.abs(e.getX() - downX) < dp(100)) {
            showDrawer(); return true;
        }
        return super.dispatchTouchEvent(e);
    }
    @Override public void onNewIntent(Intent i) { super.onNewIntent(i); showHome(); }
    @Override public void onBackPressed() { if (drawer) showHome(); }

    void load() {
        accent = COLORS[getPreferences(0).getInt("theme", 0)];
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        apps = getPackageManager().queryIntentActivities(i, 0);
        Collections.sort(apps, new ResolveInfo.DisplayNameComparator(getPackageManager()));
    }

    int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    GradientDrawable glass(int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(0x55200810);
        g.setCornerRadius(dp(radius));
        g.setStroke(dp(1), (accent & 0x00FFFFFF) | 0x88000000);
        return g;
    }

    TextView text(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(color); t.setGravity(Gravity.CENTER);
        return t;
    }

    void open(Intent i) {
        try { startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
        catch (Exception e) { Toast.makeText(this, "Not available on this phone", Toast.LENGTH_SHORT).show(); }
    }

    LinearLayout tile(Drawable icon, String label, View.OnClickListener click) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setPadding(0, dp(8), 0, dp(8));
        ImageView img = new ImageView(this);
        img.setImageDrawable(icon);
        img.setPadding(dp(10), dp(10), dp(10), dp(10));
        img.setBackground(glass(18));
        box.addView(img, dp(62), dp(62));
        if (label != null) {
            TextView t = text(label, 12, Color.WHITE);
            t.setSingleLine(); t.setEllipsize(TextUtils.TruncateAt.END);
            box.addView(t);
        }
        box.setOnClickListener(click);
        box.setOnTouchListener((v, e) -> {
            float size = e.getAction() == MotionEvent.ACTION_DOWN ? .85f : 1f;
            if (e.getAction() != MotionEvent.ACTION_MOVE) v.animate().scaleX(size).scaleY(size).setDuration(100);
            return false;
        });
        return box;
    }

    Drawable sys(int id) { Drawable d = getDrawable(id).mutate(); d.setTint(accent); return d; }

    LinearLayout row(View... views) {
        LinearLayout r = new LinearLayout(this);
        for (View v : views) r.addView(v, new LinearLayout.LayoutParams(0, -2, 1));
        return r;
    }

    void showHome() {
        drawer = false;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);
        root.setPadding(dp(18), dp(20), dp(18), dp(12));
        

        TextClock time = new TextClock(this);
        time.setFormat12Hour("h:mm"); time.setFormat24Hour("HH:mm");
        time.setTextSize(68); time.setTextColor(Color.WHITE); time.setGravity(Gravity.CENTER);
        TextClock date = new TextClock(this);
        date.setFormat12Hour("EEE, MMM d, yyyy"); date.setFormat24Hour("EEE, MMM d, yyyy");
        date.setTextColor(Color.WHITE); date.setGravity(Gravity.CENTER);
        root.addView(date); root.addView(time);
        TextView title = text("S H A D O W", 20, accent);
        root.addView(title);
        root.addView(new Space(this), new LinearLayout.LayoutParams(1, 0, 1));

        TextView game = text("Gaming Mode: set Do Not Disturb", 15, Color.WHITE);
        game.setBackground(glass(20)); game.setPadding(dp(12), dp(16), dp(12), dp(16));
        game.setOnClickListener(v -> open(new Intent("android.settings.ZEN_MODE_SETTINGS")));
        root.addView(game);

        root.addView(row(
            tile(sys(android.R.drawable.ic_menu_gallery), "Gallery", v -> open(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_GALLERY))),
            tile(sys(android.R.drawable.ic_media_play), "Music", v -> open(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC))),
            tile(sys(android.R.drawable.ic_menu_edit), "Themes", v -> {
                int n = (getPreferences(0).getInt("theme", 0) + 1) % COLORS.length;
                getPreferences(0).edit().putInt("theme", n).apply();
                accent = COLORS[n]; showHome();
            }),
            tile(sys(android.R.drawable.ic_menu_view), "Torch", v -> flashlight()),
            tile(sys(android.R.drawable.ic_menu_preferences), "Settings", v -> open(new Intent(Settings.ACTION_SETTINGS)))));

        LinearLayout dock = row(
            slot(0, android.R.drawable.ic_menu_call, new Intent(Intent.ACTION_DIAL)),
            slot(1, android.R.drawable.ic_dialog_email, Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MESSAGING)),
            tile(sys(android.R.drawable.ic_dialog_dialer), null, v -> showDrawer()),
            slot(2, android.R.drawable.ic_menu_compass, new Intent(Intent.ACTION_VIEW, Uri.parse("https://google.com"))),
            slot(3, android.R.drawable.ic_menu_camera, new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)));
        dock.getChildAt(2).setOnLongClickListener(v -> {
            getPreferences(0).edit().remove("hidden").apply();
            toast("Hidden apps restored"); return true;
        });
        dock.setBackground(glass(32));
        root.addView(dock);

        TextView wall = text("Wallpaper", 14, accent);
        wall.setPadding(0, dp(12), 0, dp(4));
        wall.setOnClickListener(v -> wallpaperMenu());
        root.addView(wall);

        TextView def = text("Set as default launcher", 12, 0xAAFFFFFF);
        def.setPadding(0, dp(10), 0, 0);
        def.setOnClickListener(v -> open(new Intent(Settings.ACTION_HOME_SETTINGS)));
        root.addView(def);
        FrameLayout screen = new FrameLayout(this);
        screen.addView(new Sky(this));
        screen.addView(root);
        setContentView(screen);
    }

    Intent launch(ResolveInfo a) {
        return new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            .setClassName(a.activityInfo.packageName, a.activityInfo.name);
    }

    String key(ResolveInfo a) { return a.activityInfo.packageName + "/" + a.activityInfo.name; }

    View slot(int n, int fallback, Intent normal) {
        String saved = getPreferences(0).getString("dock" + n, "");
        ResolveInfo found = null;
        for (ResolveInfo a : apps) if (key(a).equals(saved)) found = a;
        final Intent target = found == null ? normal : launch(found);
        View t = tile(found == null ? sys(fallback) : found.loadIcon(getPackageManager()), null, v -> open(new Intent(target)));
        t.setOnLongClickListener(v -> { pick(n); return true; });
        return t;
    }

    void pick(int n) {
        String[] names = new String[apps.size()];
        for (int i = 0; i < names.length; i++) names[i] = apps.get(i).loadLabel(getPackageManager()).toString();
        new AlertDialog.Builder(this).setTitle("Choose dock app").setItems(names, (d, i) -> {
            getPreferences(0).edit().putString("dock" + n, key(apps.get(i))).apply();
            showHome();
        }).show();
    }

    void flashlight() {
        try {
            CameraManager m = (CameraManager) getSystemService(CAMERA_SERVICE);
            for (String id : m.getCameraIdList())
                if (Boolean.TRUE.equals(m.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE))) {
                    torch = !torch; m.setTorchMode(id, torch); return;
                }
        } catch (Exception e) { toast("Torch not available"); }
    }

    class Sky extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Bitmap wall = BitmapFactory.decodeFile(wallFile().getPath());
        Sky(Context c) { super(c); }

        void scene(Canvas c, float w, float h, float t) {
            p.setStyle(Paint.Style.FILL); p.setColor(Color.BLACK);
            if (wall != null) {
                c.drawBitmap(wall, null, new RectF(0, 0, w, h), p);
                return;
            }
            p.setShader(new LinearGradient(0, 0, 0, h, 0xFF22040A, 0xFF050204, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, p);
            float r = w * (.46f + .025f * (float) Math.sin(t * 1.5));
            p.setShader(new RadialGradient(w / 2, h * .26f, r, new int[]{accent, accent & 0x99FFFFFF, 0}, new float[]{0, .75f, 1}, Shader.TileMode.CLAMP));
            c.drawCircle(w / 2, h * .26f, r, p);
            p.setShader(null); p.setColor(0xFF090306);
            Path m = new Path();
            m.moveTo(0, h); m.lineTo(0, h * .55f); m.lineTo(w * .22f, h * .44f); m.lineTo(w * .45f, h * .57f);
            m.lineTo(w * .7f, h * .41f); m.lineTo(w, h * .53f); m.lineTo(w, h); m.close();
            c.drawPath(m, p);
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), t = (SystemClock.uptimeMillis() % 3600000) / 1000f;
            scene(c, w, h, t);
            p.setShader(null); p.setStyle(Paint.Style.FILL);
            int count = charging ? 60 : 25;
            for (int i = 0; i < count; i++) {
                float speed = (charging ? .12f : .03f) + (i % 7) * .006f;
                float y = h * (1 - (t * speed + i * .137f) % 1f);
                float x = w * ((i * .618f) % 1f) + dp(12) * (float) Math.sin(t + i);
                p.setColor((accent & 0x00FFFFFF) | 0xAA000000);
                c.drawCircle(x, y, dp(1 + i % 3), p);
            }
            // battery ring
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(3)); p.setColor(accent);
            RectF ring = new RectF(w / 2 - w * .4f, h * .26f - w * .4f, w / 2 + w * .4f, h * .26f + w * .4f);
            c.drawArc(ring, -90, 3.6f * level, false, p);
            if (charging) {
                p.setColor(Color.WHITE); p.setStrokeWidth(dp(5));
                c.drawArc(ring, (t * 180) % 360, 35, false, p);
            }
            p.setStyle(Paint.Style.FILL); p.setColor(Color.WHITE);
            p.setTextSize(dp(13)); p.setTextAlign(Paint.Align.CENTER);
            c.drawText((charging ? "\u26A1 Charging " : "Battery ") + level + "%", w / 2, h * .26f + w * .4f - dp(14), p);
            postInvalidateDelayed(33);
        }
    }

    File wallFile() { return new File(getFilesDir(), "wall.png"); }

    Bitmap current() {
        int w = getResources().getDisplayMetrics().widthPixels;
        int h = getResources().getDisplayMetrics().heightPixels;
        Bitmap b = BitmapFactory.decodeFile(wallFile().getPath());
        if (b != null) return b;
        b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        new Sky(this).scene(new Canvas(b), w, h, 0);
        return b;
    }

    void toast(String s) { runOnUiThread(() -> Toast.makeText(this, s, Toast.LENGTH_LONG).show()); }

    void wallpaperMenu() {
        String[] items = {"Set as phone wallpaper", "Save to gallery", "Download from link", "Choose from gallery", "Reset to Shadow"};
        new AlertDialog.Builder(this).setItems(items, (d, i) -> {
            if (i == 0) new Thread(() -> {
                try { WallpaperManager.getInstance(this).setBitmap(current()); toast("Wallpaper set"); }
                catch (Exception e) { toast("Could not set wallpaper"); }
            }).start();
            if (i == 1) save();
            if (i == 2) askLink();
            if (i == 3) startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*"), 1);
            if (i == 4) { wallFile().delete(); showHome(); }
        }).show();
    }

    void save() {
        if (Build.VERSION.SDK_INT < 29) { toast("Saving needs Android 10 or newer"); return; }
        ContentValues v = new ContentValues();
        v.put(MediaStore.Images.Media.DISPLAY_NAME, "shadow_" + System.currentTimeMillis() + ".png");
        v.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
        try {
            Uri u = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
            try (OutputStream out = getContentResolver().openOutputStream(u)) {
                current().compress(Bitmap.CompressFormat.PNG, 100, out);
            }
            toast("Saved to gallery");
        } catch (Exception e) { toast("Could not save"); }
    }

    void askLink() {
        EditText link = new EditText(this);
        link.setHint("https://... direct image link");
        new AlertDialog.Builder(this).setTitle("Download wallpaper").setView(link)
            .setPositiveButton("Download", (d, i) -> fetch(() -> new URL(link.getText().toString().trim()).openStream()))
            .setNegativeButton("Cancel", null).show();
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        if (req == 1 && res == RESULT_OK && data != null)
            fetch(() -> getContentResolver().openInputStream(data.getData()));
    }

    interface Source { InputStream open() throws Exception; }

    void fetch(Source source) {
        toast("Loading...");
        new Thread(() -> {
            try (InputStream in = source.open()) {
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                for (int n; (n = in.read(buf)) > 0; ) {
                    bytes.write(buf, 0, n);
                    if (bytes.size() > 20000000) throw new IOException("Too large");
                }
                byte[] data = bytes.toByteArray();
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inJustDecodeBounds = true;
                BitmapFactory.decodeByteArray(data, 0, data.length, o);
                o.inSampleSize = 1;
                while (Math.max(o.outWidth, o.outHeight) / o.inSampleSize > 2600) o.inSampleSize *= 2;
                o.inJustDecodeBounds = false;
                Bitmap b = BitmapFactory.decodeByteArray(data, 0, data.length, o);
                // center crop to the screen shape
                float ratio = (float) getResources().getDisplayMetrics().widthPixels / getResources().getDisplayMetrics().heightPixels;
                int w = Math.min(b.getWidth(), Math.round(b.getHeight() * ratio));
                int h = Math.min(b.getHeight(), Math.round(w / ratio));
                b = Bitmap.createBitmap(b, (b.getWidth() - w) / 2, (b.getHeight() - h) / 2, w, h);
                try (OutputStream out = new FileOutputStream(wallFile())) {
                    b.compress(Bitmap.CompressFormat.PNG, 100, out);
                }
                runOnUiThread(() -> { if (!drawer) showHome(); });
                toast("Applied. Open Wallpaper to set it on your phone");
            } catch (Exception e) { toast("Could not load that image"); }
        }).start();
    }

    void showDrawer() {
        drawer = true;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);
        root.setBackgroundColor(0xFF0B0407);
        root.setPadding(dp(14), dp(14), dp(14), 0);
        EditText search = new EditText(this);
        search.setHint("Search apps..."); search.setSingleLine();
        search.setBackground(glass(22)); search.setPadding(dp(18), dp(12), dp(18), dp(12));
        root.addView(search);
        GridView grid = new GridView(this);
        grid.setNumColumns(4);
        root.addView(grid, new LinearLayout.LayoutParams(-1, 0, 1));
        Set<String> hidden = getPreferences(0).getStringSet("hidden", new HashSet<>());
        final List<ResolveInfo> visible = new ArrayList<>();
        for (ResolveInfo a : apps) if (!hidden.contains(key(a))) visible.add(a);
        final List<ResolveInfo> shown = new ArrayList<>(visible);
        BaseAdapter adapter = new BaseAdapter() {
            public int getCount() { return shown.size(); }
            public Object getItem(int i) { return shown.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i, View old, ViewGroup parent) {
                ResolveInfo a = shown.get(i);
                View t = tile(a.loadIcon(getPackageManager()), a.loadLabel(getPackageManager()).toString(), v -> open(launch(a)));
                t.setOnLongClickListener(v -> { hide(a); return true; });
                return t;
            }
        };
        grid.setAdapter(adapter);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable e) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                shown.clear();
                for (ResolveInfo r : visible)
                    if (r.loadLabel(getPackageManager()).toString().toLowerCase().contains(s.toString().toLowerCase())) shown.add(r);
                adapter.notifyDataSetChanged();
            }
        });
        setContentView(root);
        root.setTranslationY(dp(300));
        root.animate().translationY(0).setDuration(220);
    }

    void hide(ResolveInfo a) {
        new AlertDialog.Builder(this).setTitle("Hide this app?")
            .setPositiveButton("Hide", (d, i) -> {
                Set<String> set = new HashSet<>(getPreferences(0).getStringSet("hidden", new HashSet<>()));
                set.add(key(a));
                getPreferences(0).edit().putStringSet("hidden", set).apply();
                showDrawer();
            }).setNegativeButton("Cancel", null).show();
    }
}
