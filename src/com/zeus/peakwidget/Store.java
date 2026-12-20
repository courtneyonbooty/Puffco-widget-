package com.zeus.peakwidget;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

final class Store {

    static final class Profile {
        int color;
        int duration;
        String name;
        int slot;
        boolean valid;
        String lighting = "Lighting data unavailable";
        float temp = Float.NaN;

        Profile(int i) {
            this.slot = i;
            this.name = "Profile " + (i + 1);
        }

        String details(boolean z) {
            return this.valid ? Store.formatTemp(this.temp, z) + " • " + this.duration + " sec" : "Not read yet";
        }
    }

    static final class Snapshot {
        ThermalFlow.Frame thermalFrame;
        int activeColor;
        boolean busy;
        boolean awaitingStart;
        boolean connected;boolean stealthRequested,stealthConfirmed;
        boolean curveActive;
        boolean curveStarted;String curveId="";
        float curveDuration;
        float curveElapsed;
        int lanternColor;
        long lanternUntil;
        long seen;
        String status = "Disconnected";
        String message = "";
        String device = "";
        String deviceAddress="";long modelCode=-1;String hardwareFamily="unknown";
        int state = -1;
        int battery = -1;
        int selected = -1;
        int charging = -1;
        String lighting = "Lighting data unavailable";
        String pending = "";
        String noticeToken = "";
        boolean stopUnconfirmed;
        int stealth = -1;
        String curveStatus = "";
        String curveName = "";
        String metrics = "Not read";
        String firmware = "";
        String thermalLighting = "Refresh hardware metrics while connected and idle to check the lighting format.";
        String serial = "";
        float curveTarget = Float.NaN;
        float deviceTarget = Float.NaN;
        float initialTemp = Float.NaN;
        float temp = Float.NaN;
        float elapsed = Float.NaN;
        float total = Float.NaN;
        int activeLightSlot = -1;
        String activeLighting = "Lighting data unavailable";
        Profile[] profiles = {new Profile(0), new Profile(1), new Profile(2), new Profile(3)};

        Snapshot() {
        }

        Profile current() {
            return (this.selected < 0 || this.selected >= 4) ? new Profile(0) : this.profiles[this.selected];
        }

        boolean fresh() {
            return this.seen > 0 && SessionGate.fresh(this.connected, SystemClock.elapsedRealtime() - this.seen);
        }

        boolean boostVisible() {
            return state == 8 && fresh() && !curveActive && !PeakService.END.equals(pending);
        }

        boolean canBoost() {
            return boostVisible() && !busy && pending.isEmpty() && selected >= 0 && selected < profiles.length;
        }

        boolean readable() {
            long jElapsedRealtime = SystemClock.elapsedRealtime() - this.seen;
            return this.seen > 0 && this.connected && jElapsedRealtime >= 0 && (fresh() || (IdlePolicy.quiet(this.state) && jElapsedRealtime <= 130000));
        }
    }

    private Store() {
    }

    static Snapshot cached(Context context) {
        Snapshot snapshot = new Snapshot();snapshot.stealthRequested=prefs(context).getBoolean("stealth_requested",false);
        snapshot.device="";snapshot.selected=prefs(context).getInt("last_profile",0);
        snapshot.message = prefs(context).getString("last_message", "");
        try {
            JSONArray jSONArray = new JSONArray(prefs(context).getString("profiles", "[]"));
            for (int i = 0; i < Math.min(4, jSONArray.length()); i++) {
                JSONObject jSONObject = jSONArray.getJSONObject(i);
                Profile profile = snapshot.profiles[i];
                profile.name = jSONObject.optString("name", profile.name);
                profile.color = jSONObject.optInt("color", 0);
                profile.lighting = jSONObject.optString("lighting", "Lighting data unavailable");
                profile.temp = (float) jSONObject.optDouble("temp", Double.NaN);
                profile.duration = jSONObject.optInt("duration", 0);
                profile.valid = jSONObject.optBoolean("valid", false) && Float.isFinite(profile.temp) && profile.duration > 0;
            }
        } catch (Exception e) {
        }
        if (prefs(context).getBoolean("curve_journal", false)) {
            snapshot.message = "Curve interrupted. Check the device; it was not resumed.";
            snapshot.curveStatus = "Interrupted";
        }
        return snapshot;
    }

    static boolean fahrenheit(Context context) {
        return prefs(context).getBoolean("fahrenheit", false);
    }

    static void favourites(Context context, List<Integer> list) {
        prefs(context).edit().putString("favourites", Favourites.encode(list)).apply();
    }

    static int[] favourites(Context context) {
        return Favourites.parse(prefs(context).getString("favourites", "0,1,2"));
    }

    static String measuredTemp(float celsius, boolean fahrenheit) {
        if(!Float.isFinite(celsius))return "—";
        return String.format(java.util.Locale.UK,"%.1f°%s",fahrenheit?celsius*1.8f+32:celsius,fahrenheit?"F":"C");
    }

    static String formatTemp(float f, boolean z) {
        if (!Float.isFinite(f)) {
            return "—";
        }
        StringBuilder sb = new StringBuilder();
        if (z) {
            f = (f * 1.8f) + 32.0f;
        }
        return sb.append(Math.round(f)).append(z ? "°F" : "°C").toString();
    }

    static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("peak_widget_private", 0);
    }

    static void saveProfiles(Context context, Snapshot snapshot) {
        try {
            JSONArray jSONArray = new JSONArray();
            for (Profile profile : snapshot.profiles) {
                JSONObject jSONObject = new JSONObject();
                jSONObject.put("slot", profile.slot);
                jSONObject.put("name", profile.name);
                jSONObject.put("valid", profile.valid);
                jSONObject.put("color", profile.color);
                jSONObject.put("lighting", profile.lighting);
                if (profile.valid) {
                    jSONObject.put("temp", profile.temp);
                    jSONObject.put("duration", profile.duration);
                }
                jSONArray.put(jSONObject);
            }
            prefs(context).edit().putString("profiles", jSONArray.toString()).apply();
        } catch (Exception e) {
        }
    }
}
