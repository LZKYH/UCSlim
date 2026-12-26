package com.lzkyhc.ucslim;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.Bundle;

import org.json.JSONObject;

import java.util.Map;

public class ConfigProvider extends ContentProvider {
    @Override
    public boolean onCreate() {
        return true;
    }

    private SharedPreferences prefs() {
        return getContext().getSharedPreferences(Config.PREFS, Context.MODE_PRIVATE);
    }

    private String allJson() {
        JSONObject obj = new JSONObject();
        try {
            for (Map.Entry<String, ?> e : prefs().getAll().entrySet()) {
                if (!Config.isValidKey(e.getKey())) continue;
                Object v = e.getValue();
                if (v instanceof Boolean || v instanceof String || v instanceof Integer) {
                    obj.put(e.getKey(), v);
                } else if (v != null) {
                    obj.put(e.getKey(), String.valueOf(v));
                }
            }
        } catch (Throwable ignored) {
        }
        return obj.toString();
    }

    @Override
    public Bundle call(String method, String arg, Bundle extras) {
        Bundle out = new Bundle();
        if ("getAll".equals(method)) {
            out.putString("json", allJson());
            long mtime = 0;
            try {
                Context ctx = getContext();
                if (ctx != null) {
                    java.io.File f = new java.io.File(ctx.getApplicationInfo().dataDir,
                            "shared_prefs/" + Config.PREFS + ".xml");
                    if (f.exists()) mtime = f.lastModified();
                }
            } catch (Throwable ignored) {
            }
            out.putLong("mtime", mtime);
            return out;
        }
        if ("set".equals(method) && extras != null) {
            String key = extras.getString("key");
            if (Config.isValidKey(key)) {
                SharedPreferences.Editor ed = prefs().edit();
                if (extras.containsKey("bool")) {
                    ed.putBoolean(key, extras.getBoolean("bool"));
                } else {
                    ed.putString(key, extras.getString("value"));
                }
                ed.apply();
                if (getContext() != null) {
                    getContext().getContentResolver().notifyChange(Config.URI, null);
                }
                out.putBoolean("ok", true);
                return out;
            }
        }
        out.putBoolean("ok", false);
        return out;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        MatrixCursor c = new MatrixCursor(new String[]{"json"});
        c.addRow(new Object[]{allJson()});
        return c;
    }

    @Override
    public String getType(Uri uri) {
        return "application/json";
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        return 0;
    }
}
