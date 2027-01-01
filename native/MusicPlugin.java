package com.example.flex02;

import android.Manifest;
import android.database.Cursor;
import android.os.Build;
import android.provider.MediaStore;
import com.getcapacitor.*;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;

@CapacitorPlugin(name = "DeviceMusic", permissions = {
    @Permission(alias = "audio", strings = { Manifest.permission.READ_MEDIA_AUDIO }),
    @Permission(alias = "storage", strings = { Manifest.permission.READ_EXTERNAL_STORAGE })
})
public class MusicPlugin extends Plugin {
    private String alias() { return Build.VERSION.SDK_INT >= 33 ? "audio" : "storage"; }

    @PluginMethod
    public void scan(PluginCall call) {
        if (getPermissionState(alias()) != PermissionState.GRANTED) {
            requestPermissionForAlias(alias(), call, "done");
            return;
        }
        query(call);
    }

    static MusicPlugin instance;

    @Override
    public void load() { instance = this; }

    static void control(String action) {
        if (instance == null) return;
        JSObject o = new JSObject();
        o.put("action", action);
        instance.notifyListeners("control", o);
    }

    @PluginMethod
    public void keep(PluginCall call) {
        Intent i = new Intent(getContext(), MusicService.class);
        i.putExtra("title", call.getString("title", "Flex 02"));
        i.putExtra("artist", call.getString("artist", ""));
        i.putExtra("path", call.getString("path", ""));
        i.putExtra("playing", call.getBoolean("playing", false));
        try {
            ContextCompat.startForegroundService(getContext(), i);
        } catch (Exception e) {
            android.util.Log.w("Flex02", e);
        }
        call.resolve();
    }

    @PluginMethod
    public void scan(PluginCall call) {
        if (getPermissionState(alias()) != PermissionState.GRANTED) {
            requestPermissionForAlias(alias(), call, "done");
            return;
        }
        query(call);
    }

    @PluginMethod
    public void keep(PluginCall call) {
        android.content.Intent i = new android.content.Intent(getContext(), MusicService.class);
        try {
            if (!call.getBoolean("on", false)) getContext().stopService(i);
            else if (Build.VERSION.SDK_INT >= 26) getContext().startForegroundService(i);
            else getContext().startService(i);
            call.resolve();
        } catch (Exception e) {
            call.reject(e.getMessage());
        }
    }

    @PermissionCallback
    private void done(PluginCall call) {
        if (getPermissionState(alias()) == PermissionState.GRANTED) query(call);
        else call.reject("denied");
    }

    private void query(PluginCall call) {
        JSArray songs = new JSArray();
        String[] cols = { MediaStore.Audio.Media.DATA, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST };
        try (Cursor c = getContext().getContentResolver().query(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                cols, MediaStore.Audio.Media.IS_MUSIC + " != 0", null, null)) {
            while (c != null && c.moveToNext()) {
                JSObject o = new JSObject();
                o.put("path", c.getString(0));
                o.put("title", c.getString(1));
                o.put("artist", c.getString(2));
                songs.put(o);
            }
        }
        JSObject result = new JSObject();
        result.put("songs", songs);
        call.resolve(result);
    }
}
