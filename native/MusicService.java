package com.example.flex02;

import android.app.*;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.BitmapFactory;
import android.media.MediaMetadata;
import android.media.MediaMetadataRetriever;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

public class MusicService extends Service {
    private PowerManager.WakeLock lock;
    private MediaSession session;
    private String title = "Flex 02", artist = "", path = "";
    private boolean playing;
    private android.graphics.Bitmap art;

    @Override
    public void onCreate() {
        super.onCreate();
        session = new MediaSession(this, "flex02");
        session.setCallback(new MediaSession.Callback() {
            @Override public void onPlay() { MusicPlugin.control("toggle"); }
            @Override public void onPause() { MusicPlugin.control("toggle"); }
            @Override public void onSkipToNext() { MusicPlugin.control("next"); }
            @Override public void onSkipToPrevious() { MusicPlugin.control("prev"); }
        });
        session.setActive(true);
        lock = getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "flex02:music");
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel("music", "Music", NotificationManager.IMPORTANCE_LOW));
        }
    }

    private Notification.Action action(int icon, String name) {
        PendingIntent p = PendingIntent.getService(this, name.hashCode(),
            new Intent(this, MusicService.class).setAction(name), PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Action.Builder(icon, name, p).build();
    }

    private void loadArt() {
        art = null;
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
            r.setDataSource(path);
            byte[] b = r.getEmbeddedPicture();
            if (b != null) {
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inSampleSize = 2;
                art = BitmapFactory.decodeByteArray(b, 0, b.length, o);
            }
        } catch (Exception e) {
            art = null;
        } finally {
            try { r.release(); } catch (Exception ignored) { }
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && intent.getAction() != null) {
            MusicPlugin.control(intent.getAction());
            return START_NOT_STICKY;
        }
        if (intent != null) {
            title = intent.getStringExtra("title");
            artist = intent.getStringExtra("artist");
            playing = intent.getBooleanExtra("playing", false);
            String next = intent.getStringExtra("path");
            if (next != null && !next.equals(path)) { path = next; loadArt(); }
        }
        session.setMetadata(new MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, title)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, artist)
            .putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, art).build());
        session.setPlaybackState(new PlaybackState.Builder()
            .setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE | PlaybackState.ACTION_PLAY_PAUSE
                | PlaybackState.ACTION_SKIP_TO_NEXT | PlaybackState.ACTION_SKIP_TO_PREVIOUS)
            .setState(playing ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED,
                PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1f).build());
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, "music") : new Notification.Builder(this);
        Notification n = b.setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(title).setContentText(artist).setLargeIcon(art)
            .setContentIntent(PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE))
            .setVisibility(Notification.VISIBILITY_PUBLIC).setOnlyAlertOnce(true)
            .addAction(action(android.R.drawable.ic_media_previous, "prev"))
            .addAction(action(playing ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play, "toggle"))
            .addAction(action(android.R.drawable.ic_media_next, "next"))
            .setStyle(new Notification.MediaStyle().setMediaSession(session.getSessionToken()).setShowActionsInCompactView(0, 1, 2))
            .build();
        if (Build.VERSION.SDK_INT >= 29) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        else startForeground(1, n);
        if (playing && !lock.isHeld()) lock.acquire();
        if (!playing && lock.isHeld()) lock.release();
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        if (lock.isHeld()) lock.release();
        session.release();
        super.onDestroy();
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) { stopSelf(); }

    @Override
    public IBinder onBind(Intent intent) { return null; }
}
