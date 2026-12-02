package com.taha.controlcenterhonor;

import android.content.ComponentName;
import android.graphics.Bitmap;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import java.util.List;

/** Media-session bridge. Data is exposed only after the user enables Notification access. */
public class MediaInfoListener extends NotificationListenerService {
    public static volatile String title = "No active media";
    public static volatile String artist = "Play music in any app";
    public static volatile Bitmap artwork;
    public static volatile long duration = 0L;
    public static volatile long position = 0L;
    public static volatile boolean playing = false;
    private static volatile long stateUpdatedAt = 0L;
    private MediaSessionManager manager;
    private MediaSessionManager.OnActiveSessionsChangedListener sessionsListener;
    private static volatile MediaController activeController;
    private final MediaController.Callback controllerCallback = new MediaController.Callback() {
        @Override public void onMetadataChanged(MediaMetadata metadata) { publish(metadata); }
        @Override public void onPlaybackStateChanged(PlaybackState state) { publishState(state); }
    };

    @Override public void onListenerConnected() {
        super.onListenerConnected();
        manager = (MediaSessionManager) getSystemService(MEDIA_SESSION_SERVICE);
        sessionsListener = this::refresh;
        try {
            manager.addOnActiveSessionsChangedListener(sessionsListener, new ComponentName(this, MediaInfoListener.class));
            refresh(manager.getActiveSessions(new ComponentName(this, MediaInfoListener.class)));
        } catch (SecurityException ignored) { }
    }

    @Override public void onListenerDisconnected() {
        if (manager != null && sessionsListener != null) {
            try { manager.removeOnActiveSessionsChangedListener(sessionsListener); } catch (Exception ignored) { }
        }
        activeController = null;
        super.onListenerDisconnected();
    }

    @Override public void onNotificationPosted(StatusBarNotification sbn) {
        if (manager == null) return;
        try { refresh(manager.getActiveSessions(new ComponentName(this, MediaInfoListener.class))); }
        catch (SecurityException ignored) { }
    }

    private void refresh(List<MediaController> controllers) {
        if (controllers == null || controllers.isEmpty()) { reset(); return; }
        MediaController chosen = controllers.get(0);
        MediaController previous = activeController;
        if (previous != null && previous != chosen) {
            try { previous.unregisterCallback(controllerCallback); } catch (Exception ignored) { }
        }
        activeController = chosen;
        try { chosen.unregisterCallback(controllerCallback); } catch (Exception ignored) { }
        chosen.registerCallback(controllerCallback);
        publish(chosen.getMetadata());
        publishState(chosen.getPlaybackState());
    }

    private void reset() {
        activeController = null; title = "No active media"; artist = "Play music in any app";
        artwork = null; duration = 0L; position = 0L; playing = false;
    }

    private void publish(MediaMetadata metadata) {
        if (metadata == null) { reset(); return; }
        String t = metadata.getString(MediaMetadata.METADATA_KEY_TITLE);
        String a = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST);
        if (a == null || a.trim().isEmpty()) a = metadata.getString(MediaMetadata.METADATA_KEY_ALBUM);
        title = (t == null || t.trim().isEmpty()) ? "Unknown track" : t;
        artist = (a == null || a.trim().isEmpty()) ? "Unknown artist" : a;
        duration = Math.max(0L, metadata.getLong(MediaMetadata.METADATA_KEY_DURATION));
        Bitmap art = metadata.getBitmap(MediaMetadata.METADATA_KEY_ART);
        if (art == null) art = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
        artwork = art;
    }

    private void publishState(PlaybackState state) {
        if (state == null) { playing = false; position = 0L; return; }
        playing = state.getState() == PlaybackState.STATE_PLAYING || state.getState() == PlaybackState.STATE_BUFFERING;
        position = Math.max(0L, state.getPosition());
        stateUpdatedAt = android.os.SystemClock.elapsedRealtime();
    }

    public static long currentPosition() {
        long p = position;
        if (playing && stateUpdatedAt > 0L) p += Math.max(0L, android.os.SystemClock.elapsedRealtime() - stateUpdatedAt);
        return duration > 0L ? Math.min(duration, p) : p;
    }

    public static void seekTo(long millis) {
        MediaController c = activeController;
        if (c != null) try { c.getTransportControls().seekTo(Math.max(0L, millis)); } catch (Exception ignored) { }
    }
}
