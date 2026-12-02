package com.taha.controlcenterhonor;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.WindowManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.TextClock;
import android.widget.Toast;
import android.widget.Button;
import android.os.Handler;
import android.os.Looper;

public class MainActivity extends Activity {
    private int INK = Color.rgb(35, 34, 48);
    private int MUTED = Color.rgb(105, 103, 120);
    private int PURPLE = Color.rgb(112, 91, 190);
    private int surfaceTop = Color.argb(225, 255, 255, 255);
    private int surfaceBottom = Color.argb(165, 255, 255, 255);
    private LinearLayout content;
    private String cameraId;
    private boolean torchOn = false;
    private AudioManager audio;
    private TextView mediaTrack;
    private TextView mediaArtist;
    private TextView mediaTime;
    private ImageView mediaCover;
    private SeekBar mediaProgress;
    private boolean userSeeking = false;
    private final Handler mediaHandler = new Handler(Looper.getMainLooper());
    private final Runnable mediaTicker = new Runnable() {
        @Override public void run() { refreshMediaInfo(); mediaHandler.postDelayed(this, 1000); }
    };
    private int themeBackgroundTop, themeBackgroundBottom, themeAccent, themeInk, themeMuted;
    private final String[] tileKeys = {"wifi", "bluetooth", "internet", "torch", "location", "dnd", "battery", "settings"};
    private final String[] tileNames = {"Wi-Fi", "Bluetooth", "Internet", "Flashlight", "Location", "Do not disturb", "Battery", "Settings"};

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        audio = (AudioManager)getSystemService(AUDIO_SERVICE);
        applyTheme();
        getWindow().setStatusBarColor(themeBackgroundTop);
        getWindow().setNavigationBarColor(themeBackgroundBottom);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        buildUi();
    }

    @Override protected void onResume() {
        super.onResume();
        refreshMediaInfo();
        mediaHandler.removeCallbacks(mediaTicker);
        mediaHandler.post(mediaTicker);
    }

    @Override protected void onPause() { super.onPause(); mediaHandler.removeCallbacks(mediaTicker); }

    private void applyTheme() {
        int theme = getPreferences(MODE_PRIVATE).getInt("theme", 0);
        if (theme == 1) { // Ocean blue
            themeBackgroundTop = Color.rgb(218, 237, 250); themeBackgroundBottom = Color.rgb(205, 222, 248);
            themeAccent = Color.rgb(54, 112, 190); themeInk = Color.rgb(24, 43, 65); themeMuted = Color.rgb(87, 111, 139);
        } else if (theme == 2) { // Midnight
            themeBackgroundTop = Color.rgb(23, 24, 37); themeBackgroundBottom = Color.rgb(35, 37, 57);
            themeAccent = Color.rgb(164, 143, 255); themeInk = Color.rgb(245, 243, 255); themeMuted = Color.rgb(184, 181, 205);
        } else { // Lavender
            themeBackgroundTop = Color.rgb(238, 235, 250); themeBackgroundBottom = Color.rgb(220, 230, 246);
            themeAccent = Color.rgb(112, 91, 190); themeInk = Color.rgb(35, 34, 48); themeMuted = Color.rgb(105, 103, 120);
        }
        INK = themeInk; MUTED = themeMuted; PURPLE = themeAccent;
        if (theme == 2) { surfaceTop = Color.argb(220, 53, 54, 75); surfaceBottom = Color.argb(190, 39, 41, 60); }
        else { surfaceTop = Color.argb(225, 255, 255, 255); surfaceBottom = Color.argb(165, 255, 255, 255); }
    }

    private void showThemePicker() {
        String[] themes = {"Lavender glass", "Ocean blue", "Midnight dark"};
        new AlertDialog.Builder(this).setTitle("Choose appearance")
                .setSingleChoiceItems(themes, getPreferences(MODE_PRIVATE).getInt("theme", 0), (dialog, which) -> {
                    getPreferences(MODE_PRIVATE).edit().putInt("theme", which).apply();
                    dialog.dismiss(); recreate();
                }).setNegativeButton("Cancel", null).show();
    }

    private String timeText(long millis) {
        long total = Math.max(0L, millis / 1000L);
        return String.format(java.util.Locale.getDefault(), "%d:%02d", total / 60L, total % 60L);
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        d.setStroke(dp(1), Color.argb(45, 255, 255, 255));
        return d;
    }

    private GradientDrawable gradient(int top, int bottom, int radius) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{top, bottom});
        d.setCornerRadius(dp(radius));
        d.setStroke(dp(1), Color.argb(90, 255, 255, 255));
        return d;
    }

    private TextView label(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackground(gradient(themeBackgroundTop, themeBackgroundBottom, 0));
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(28), dp(20), dp(30));
        scroll.addView(content);

        TextView eyebrow = label("HONOR  •  MAGICOS", 11, PURPLE, true);
        content.addView(eyebrow);
        TextView title = label("Control Center", 30, themeInk, true);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1, -2); tp.topMargin = dp(5);
        content.addView(title, tp);
        TextView subtitle = label("Your phone, one beautiful panel.", 13, themeMuted, false);
        LinearLayout.LayoutParams subp = new LinearLayout.LayoutParams(-1, -2); subp.topMargin = dp(3); subp.bottomMargin = dp(8);
        content.addView(subtitle, subp);

        TextClock clock = new TextClock(this);
        clock.setFormat24Hour("HH:mm"); clock.setFormat12Hour("h:mm a");
        clock.setTextSize(42); clock.setTextColor(INK); clock.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        clock.setTextColor(themeInk);
        content.addView(clock);
        TextView date = label(java.text.DateFormat.getDateInstance(java.text.DateFormat.FULL).format(new java.util.Date()), 13, themeMuted, false);
        LinearLayout.LayoutParams datep = new LinearLayout.LayoutParams(-1, -2); datep.bottomMargin = dp(14);
        content.addView(date, datep);

        LinearLayout tileActions = new LinearLayout(this);
        tileActions.setOrientation(LinearLayout.HORIZONTAL);
        Button customize = new Button(this);
        customize.setText("Show / hide tiles"); customize.setAllCaps(false);
        customize.setOnClickListener(v -> showTileCustomizer());
        Button reorder = new Button(this);
        reorder.setText("Reorder"); reorder.setAllCaps(false);
        reorder.setOnClickListener(v -> showTileOrderDialog());
        Button themes = new Button(this);
        themes.setText("Theme"); themes.setAllCaps(false);
        themes.setOnClickListener(v -> showThemePicker());
        tileActions.addView(customize, new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout.LayoutParams reorderParams = new LinearLayout.LayoutParams(0, -2, 1f);
        reorderParams.leftMargin = dp(4);
        tileActions.addView(reorder, reorderParams);
        LinearLayout.LayoutParams themeParams = new LinearLayout.LayoutParams(0, -2, 1f);
        themeParams.leftMargin = dp(4);
        tileActions.addView(themes, themeParams);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2); cp.bottomMargin = dp(12);
        content.addView(tileActions, cp);

        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL); hero.setPadding(dp(18), dp(17), dp(18), dp(17));
        hero.setBackground(gradient(surfaceTop, surfaceBottom, 26));
        TextView heroTitle = label("Quick access", 17, INK, true);
        TextView heroSub = label("Tap a tile to open or control a feature", 12, MUTED, false);
        hero.addView(heroTitle); LinearLayout.LayoutParams hsp = new LinearLayout.LayoutParams(-1,-2); hsp.topMargin=dp(4); hero.addView(heroSub,hsp);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1,-2); hp.bottomMargin=dp(17); content.addView(hero,hp);

        GridLayout grid = new GridLayout(this); grid.setColumnCount(2); content.addView(grid, new LinearLayout.LayoutParams(-1,-2));
        for (String key : getTileOrder()) {
            if (!tileEnabled(key)) continue;
            switch (key) {
                case "wifi": addTile(grid,"◉","Wi-Fi","Network controls",()->openPanel(Settings.Panel.ACTION_WIFI),false); break;
                case "bluetooth": addTile(grid,"ᛒ","Bluetooth","Connected devices",()->start(Settings.ACTION_BLUETOOTH_SETTINGS),false); break;
                case "internet": addTile(grid,"⇅","Internet","Mobile & Wi-Fi",()->openPanel(Settings.Panel.ACTION_INTERNET_CONNECTIVITY),true); break;
                case "torch": addTile(grid,"ϟ","Flashlight","Camera torch",()->toggleTorch(),true); break;
                case "location": addTile(grid,"⌖","Location","Location settings",()->start(Settings.ACTION_LOCATION_SOURCE_SETTINGS),false); break;
                case "dnd": addTile(grid,"☾","Do not disturb","Sound interruptions",()->start(Settings.ACTION_SOUND_SETTINGS),false); break;
                case "battery": addTile(grid,"▣","Battery","Power & battery",()->start(Settings.ACTION_BATTERY_SAVER_SETTINGS),false); break;
                case "settings": addTile(grid,"⚙","Settings","System settings",()->start(Settings.ACTION_SETTINGS),false); break;
            }
        }

        addSectionTitle("Brightness", "Display level");
        SeekBar brightness = new SeekBar(this); brightness.setMax(255);
        try { brightness.setProgress(Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS)); } catch (Exception ignored) {}
        brightness.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar b,int v,boolean user) {
                if (user && Settings.System.canWrite(MainActivity.this)) {
                    try { Settings.System.putInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, Math.max(1,v)); } catch(Exception ignored) {}
                }
            }
            public void onStartTrackingTouch(SeekBar b) {}
            public void onStopTrackingTouch(SeekBar b) {
                if (!Settings.System.canWrite(MainActivity.this)) {
                    Toast.makeText(MainActivity.this,"Allow Modify system settings to control brightness",Toast.LENGTH_LONG).show();
                    Intent i = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:"+getPackageName())); startActivity(i);
                }
            }
        });
        addSliderCard(brightness, "☀", "Screen brightness");

        addSectionTitle("Volume", "Media volume");
        SeekBar volume = new SeekBar(this); volume.setMax(audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
        volume.setProgress(audio.getStreamVolume(AudioManager.STREAM_MUSIC));
        volume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar b,int v,boolean user) { if(user) audio.setStreamVolume(AudioManager.STREAM_MUSIC,v,0); }
            public void onStartTrackingTouch(SeekBar b) {}
            public void onStopTrackingTouch(SeekBar b) {}
        });
        addSliderCard(volume, "♫", "Music and media");

        addSectionTitle("Now playing", "Track details from your active media session");
        LinearLayout nowPlaying = new LinearLayout(this);
        nowPlaying.setOrientation(LinearLayout.VERTICAL);
        nowPlaying.setPadding(dp(16), dp(14), dp(16), dp(14));
        nowPlaying.setBackground(gradient(Color.argb(225,255,255,255), Color.argb(165,255,255,255), 22));
        LinearLayout mediaHeader = new LinearLayout(this);
        mediaHeader.setGravity(Gravity.CENTER_VERTICAL);
        mediaCover = new ImageView(this);
        mediaCover.setScaleType(ImageView.ScaleType.CENTER_CROP);
        mediaCover.setBackground(shape(Color.argb(55, 112, 91, 190), 16));
        LinearLayout.LayoutParams coverParams = new LinearLayout.LayoutParams(dp(76), dp(76));
        coverParams.rightMargin = dp(12);
        mediaHeader.addView(mediaCover, coverParams);
        LinearLayout trackTexts = new LinearLayout(this);
        trackTexts.setOrientation(LinearLayout.VERTICAL);
        mediaTrack = label("No active media", 16, themeInk, true);
        mediaArtist = label("Enable access to show track details", 12, themeMuted, false);
        trackTexts.addView(mediaTrack);
        LinearLayout.LayoutParams artistParams = new LinearLayout.LayoutParams(-1, -2);
        artistParams.topMargin = dp(4);
        trackTexts.addView(mediaArtist, artistParams);
        mediaHeader.addView(trackTexts, new LinearLayout.LayoutParams(0, -2, 1f));
        nowPlaying.addView(mediaHeader);
        mediaProgress = new SeekBar(this);
        mediaProgress.setMax(1000);
        mediaProgress.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar bar, int value, boolean fromUser) { if (fromUser) userSeeking = true; }
            public void onStartTrackingTouch(SeekBar bar) { userSeeking = true; }
            public void onStopTrackingTouch(SeekBar bar) {
                long duration = MediaInfoListener.duration;
                if (duration > 0) MediaInfoListener.seekTo(duration * bar.getProgress() / 1000L);
                userSeeking = false;
            }
        });
        nowPlaying.addView(mediaProgress);
        mediaTime = label("0:00 / 0:00", 11, themeMuted, false);
        mediaTime.setGravity(Gravity.END);
        nowPlaying.addView(mediaTime);
        Button mediaAccess = new Button(this);
        mediaAccess.setText("Enable media information");
        mediaAccess.setAllCaps(false);
        mediaAccess.setOnClickListener(v -> {
            try { startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)); }
            catch (Exception e) { Toast.makeText(this, "Open Notification access in Settings", Toast.LENGTH_LONG).show(); }
        });
        LinearLayout.LayoutParams accessParams = new LinearLayout.LayoutParams(-1, -2);
        accessParams.topMargin = dp(8);
        nowPlaying.addView(mediaAccess, accessParams);
        LinearLayout.LayoutParams nowParams = new LinearLayout.LayoutParams(-1, -2);
        nowParams.bottomMargin = dp(8);
        content.addView(nowPlaying, nowParams);
        refreshMediaInfo();

        addSectionTitle("Media controls", "Control the currently active player");
        LinearLayout media = new LinearLayout(this);
        media.setGravity(Gravity.CENTER);
        media.setPadding(dp(10), dp(12), dp(10), dp(12));
        media.setBackground(gradient(surfaceTop,surfaceBottom,22));
        addMediaButton(media, "|◀", KeyEvent.KEYCODE_MEDIA_PREVIOUS);
        addMediaButton(media, "▶ / ❚❚", KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);
        addMediaButton(media, "▶|", KeyEvent.KEYCODE_MEDIA_NEXT);
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-1, -2);
        mp.bottomMargin = dp(8);
        content.addView(media, mp);

        Button bubble = new Button(this);
        bubble.setText("Enable floating bubble");
        bubble.setAllCaps(false);
        bubble.setOnClickListener(v -> enableFloatingBubble());
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
        bp.topMargin = dp(12);
        content.addView(bubble, bp);

        TextView foot = label("Standalone panel • No root required\nSome protected Android controls open system settings instead of switching directly.", 11, MUTED, false);
        foot.setGravity(Gravity.CENTER); LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1,-2); fp.topMargin=dp(22); content.addView(foot,fp);
        setContentView(scroll);

        content.setAlpha(0f); content.setTranslationY(dp(14));
        content.animate().alpha(1f).translationY(0).setDuration(420).setInterpolator(new DecelerateInterpolator()).start();
    }

    private boolean tileEnabled(String key) {
        return getPreferences(MODE_PRIVATE).getBoolean("tile_" + key, true);
    }

    private void showTileCustomizer() {
        boolean[] checked = new boolean[tileKeys.length];
        for (int i = 0; i < tileKeys.length; i++) checked[i] = tileEnabled(tileKeys[i]);
        new AlertDialog.Builder(this)
                .setTitle("Choose visible tiles")
                .setMultiChoiceItems(tileNames, checked, (dialog, which, isChecked) -> checked[which] = isChecked)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", (dialog, which) -> {
                    android.content.SharedPreferences.Editor editor = getPreferences(MODE_PRIVATE).edit();
                    for (int i = 0; i < tileKeys.length; i++) editor.putBoolean("tile_" + tileKeys[i], checked[i]);
                    editor.apply();
                    buildUi();
                }).show();
    }

    private java.util.ArrayList<String> getTileOrder() {
        String saved = getPreferences(MODE_PRIVATE).getString("tile_order", "wifi,bluetooth,internet,torch,location,dnd,battery,settings");
        java.util.ArrayList<String> order = new java.util.ArrayList<>();
        for (String key : saved.split(",")) if (java.util.Arrays.asList(tileKeys).contains(key) && !order.contains(key)) order.add(key);
        for (String key : tileKeys) if (!order.contains(key)) order.add(key);
        return order;
    }

    private void showTileOrderDialog() {
        java.util.ArrayList<String> order = getTileOrder();
        String[] names = new String[order.size()];
        for (int i = 0; i < order.size(); i++) names[i] = tileName(order.get(i));
        new AlertDialog.Builder(this).setTitle("Choose a tile to move")
                .setItems(names, (dialog, which) -> {
                    String key = order.get(which);
                    String[] actions = {"Move up", "Move down"};
                    new AlertDialog.Builder(this).setTitle(tileName(key)).setItems(actions, (d, action) -> {
                        int target = action == 0 ? which - 1 : which + 1;
                        if (target < 0 || target >= order.size()) {
                            Toast.makeText(this, "Tile is already at that edge", Toast.LENGTH_SHORT).show();
                            return;
                        }
                        java.util.Collections.swap(order, which, target);
                        getPreferences(MODE_PRIVATE).edit().putString("tile_order", android.text.TextUtils.join(",", order)).apply();
                        buildUi();
                    }).show();
                }).setNegativeButton("Close", null).show();
    }

    private String tileName(String key) {
        for (int i = 0; i < tileKeys.length; i++) if (tileKeys[i].equals(key)) return tileNames[i];
        return key;
    }

    private void addMediaButton(LinearLayout parent, String text, int keyCode) {
        TextView button = label(text, 16, themeAccent, true);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(12), dp(12), dp(12), dp(12));
        button.setBackground(shape(Color.argb(90, 112, 91, 190), 16));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(52), 1f);
        p.setMargins(dp(4), 0, dp(4), 0);
        button.setOnClickListener(v -> dispatchMediaKey(keyCode));
        parent.addView(button, p);
    }


    private void refreshMediaInfo() {
        if (mediaTrack == null || mediaArtist == null) return;
        mediaTrack.setText(MediaInfoListener.title);
        mediaArtist.setText(MediaInfoListener.artist);
        if (mediaCover != null) {
            android.graphics.Bitmap art = MediaInfoListener.artwork;
            if (art != null) mediaCover.setImageBitmap(art); else {
                mediaCover.setImageDrawable(null);
                mediaCover.setBackground(gradient(themeAccent, themeBackgroundBottom, 16));
            }
        }
        long duration = MediaInfoListener.duration;
        long position = MediaInfoListener.currentPosition();
        if (mediaProgress != null && !userSeeking) mediaProgress.setProgress(duration > 0 ? (int)Math.min(1000L, position * 1000L / duration) : 0);
        if (mediaTime != null) mediaTime.setText(timeText(position) + " / " + timeText(duration));
    }

    private void dispatchMediaKey(int keyCode) {
        long now = android.os.SystemClock.uptimeMillis();
        KeyEvent down = new KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0);
        KeyEvent up = new KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0);
        audio.dispatchMediaKeyEvent(down);
        audio.dispatchMediaKeyEvent(up);
        Toast.makeText(this, "Media command sent", Toast.LENGTH_SHORT).show();
    }

    private void enableFloatingBubble() {
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()));
            startActivity(i);
            Toast.makeText(this, "Allow display over other apps, then tap Enable floating bubble again", Toast.LENGTH_LONG).show();
            return;
        }
        try {
            startService(new Intent(this, FloatingBubbleService.class));
            Toast.makeText(this, "Floating bubble enabled", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Could not start floating bubble", Toast.LENGTH_SHORT).show();
        }
    }

    private void addSectionTitle(String title, String sub) {
        TextView t = label(title,18,themeInk,true);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,-2); p.topMargin=dp(22); p.bottomMargin=dp(2); content.addView(t,p);
        TextView s = label(sub,12,themeMuted,false); LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1,-2); sp.bottomMargin=dp(8); content.addView(s,sp);
    }

    private void addSliderCard(SeekBar seek, String icon, String name) {
        LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL); card.setPadding(dp(15),dp(10),dp(15),dp(8));
        card.setBackground(gradient(surfaceTop,surfaceBottom,22));
        LinearLayout line = new LinearLayout(this); line.setGravity(Gravity.CENTER_VERTICAL);
        TextView glyph = label(icon,20,themeAccent,true); line.addView(glyph);
        TextView title = label(name,13,themeInk,true); LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1,-2); lp.leftMargin=dp(10); line.addView(title,lp);
        card.addView(line); card.addView(seek);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,-2); p.bottomMargin=dp(8); content.addView(card,p);
    }

    private void addTile(GridLayout grid, String icon, String title, String desc, Runnable action, boolean accent) {
        LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL); card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(15),dp(14),dp(12),dp(13));
        card.setBackground(accent ? gradient(Color.rgb(218,211,247),Color.rgb(190,205,240),22) : gradient(surfaceTop,surfaceBottom,22));
        TextView glyph = label(icon,23,accent?themeAccent:themeAccent,true);
        TextView h = label(title,15,themeInk,true); TextView d = label(desc,10,themeMuted,false);
        card.addView(glyph); LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,-2); hp.topMargin=dp(5); card.addView(h,hp);
        LinearLayout.LayoutParams dp2=new LinearLayout.LayoutParams(-1,-2); dp2.topMargin=dp(2); card.addView(d,dp2);
        GridLayout.LayoutParams p = new GridLayout.LayoutParams(); p.width=0; p.height=dp(112); p.columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f); p.setMargins(dp(4),dp(4),dp(4),dp(4));
        card.setOnClickListener(v -> { v.animate().scaleX(.96f).scaleY(.96f).setDuration(80).withEndAction(()->v.animate().scaleX(1f).scaleY(1f).setDuration(130).start()).start(); action.run(); });
        grid.addView(card,p);
    }

    private void start(String action) {
        try { startActivity(new Intent(action)); }
        catch(Exception e) { Toast.makeText(this,"This setting is unavailable on this device",Toast.LENGTH_SHORT).show(); }
    }

    private void openPanel(String action) {
        try { if(Build.VERSION.SDK_INT>=29) startActivity(new Intent(action)); else start(Settings.ACTION_SETTINGS); }
        catch(Exception e) { start(Settings.ACTION_SETTINGS); }
    }

    private void toggleTorch() {
        if(checkSelfPermission(Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED) { requestPermissions(new String[]{Manifest.permission.CAMERA},7); return; }
        try {
            CameraManager cm=(CameraManager)getSystemService(CAMERA_SERVICE);
            if(cameraId==null) { String[] ids=cm.getCameraIdList(); if(ids.length==0) throw new Exception(); cameraId=ids[0]; }
            torchOn=!torchOn; cm.setTorchMode(cameraId,torchOn);
            Toast.makeText(this,torchOn?"Flashlight on":"Flashlight off",Toast.LENGTH_SHORT).show();
        } catch(Exception e) { torchOn=false; Toast.makeText(this,"Flashlight is unavailable",Toast.LENGTH_SHORT).show(); }
    }

    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] grantResults) {
        super.onRequestPermissionsResult(requestCode,permissions,grantResults);
        if(requestCode==7 && grantResults.length>0 && grantResults[0]==PackageManager.PERMISSION_GRANTED) toggleTorch();
    }
}
