package com.zeus.peakwidget;

import android.content.Context;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.function.Predicate;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

final class CurveStore {
    private CurveStore() {
    }

    static void delete(Context context, final String str) throws JSONException {
        HashSet hashSet = new HashSet(Store.prefs(context).getStringSet("deleted_curves", Collections.emptySet()));
        hashSet.add(str);
        Store.prefs(context).edit().putStringSet("deleted_curves", hashSet).apply();
        ArrayList<HeatCurve> arrayListLibrary = library(context);
        arrayListLibrary.removeIf(new Predicate() {
            @Override
            public final boolean test(Object obj) {
                return ((HeatCurve) obj).id.equals(str);
            }
        });
        JSONArray jSONArray = new JSONArray();
        Iterator<HeatCurve> it = arrayListLibrary.iterator();
        while (it.hasNext()) {
            jSONArray.put(json(it.next()).toString());
        }
        Store.prefs(context).edit().putString("heat_curves", jSONArray.toString()).apply();
    }

    static JSONObject json(HeatCurve heatCurve) throws JSONException {
        heatCurve.validate();
        JSONObject jSONObject = new JSONObject();
        jSONObject.put("schema", "puffco-plus-curve");
        jSONObject.put("version", 1);
        jSONObject.put("unit", "C");
        jSONObject.put("id", heatCurve.id);
        jSONObject.put("name", heatCurve.name);
        jSONObject.put("notes", heatCurve.notes);
        jSONObject.put("interpolation", heatCurve.mode);
        JSONArray jSONArray = new JSONArray();
        for (int i = 0; i < heatCurve.time.length; i++) {
            JSONArray jSONArray2 = new JSONArray();
            jSONArray2.put(heatCurve.time[i]);
            jSONArray2.put(heatCurve.temp[i]);
            jSONArray.put(jSONArray2);
        }
        jSONObject.put("points", jSONArray);
        return jSONObject;
    }

    static ArrayList<HeatCurve> library(final Context context) {
        ArrayList<HeatCurve> arrayListPresets = HeatCurve.presets();
        try {
            JSONArray jSONArray = new JSONArray(Store.prefs(context).getString("heat_curves", "[]"));
            for (int i = 0; i < Math.min(100, jSONArray.length()); i++) {
                try {
                    final HeatCurve heatCurve = parse(jSONArray.getString(i));
                    arrayListPresets.removeIf(new Predicate() {
                        @Override
                        public final boolean test(Object obj) {
                            return ((HeatCurve) obj).id.equals(heatCurve.id);
                        }
                    });
                    arrayListPresets.add(heatCurve);
                } catch (Exception e) {
                }
            }
        } catch (Exception e2) {
        }
        arrayListPresets.removeIf(new Predicate() {
            @Override
            public final boolean test(Object obj) {
                return Store.prefs(context).getStringSet("deleted_curves", Collections.emptySet()).contains(((HeatCurve) obj).id);
            }
        });
        return arrayListPresets;
    }

    static HeatCurve parse(String str) throws JSONException {
        if (str == null || str.length() > 8192) {
            throw new IllegalArgumentException("Curve file is too large");
        }
        JSONObject jSONObject = new JSONObject(str);
        if (!"puffco-plus-curve".equals(jSONObject.getString("schema")) || jSONObject.getInt("version") != 1 || !"C".equals(jSONObject.getString("unit"))) {
            throw new IllegalArgumentException("Unsupported curve format or version");
        }
        HeatCurve heatCurve = new HeatCurve();
        heatCurve.id = jSONObject.optString("id", heatCurve.id);
        heatCurve.name = jSONObject.getString("name");
        heatCurve.notes = jSONObject.optString("notes", "");
        heatCurve.mode = jSONObject.getString("interpolation");
        JSONArray jSONArray = jSONObject.getJSONArray("points");
        if (jSONArray.length() < 2 || jSONArray.length() > 10) {
            throw new IllegalArgumentException("Use 2–10 points");
        }
        heatCurve.time = new float[jSONArray.length()];
        heatCurve.temp = new float[jSONArray.length()];
        for (int i = 0; i < jSONArray.length(); i++) {
            JSONArray jSONArray2 = jSONArray.getJSONArray(i);
            if (jSONArray2.length() != 2) {
                throw new IllegalArgumentException("Invalid keyframe");
            }
            heatCurve.time[i] = (float) jSONArray2.getDouble(0);
            heatCurve.temp[i] = (float) jSONArray2.getDouble(1);
        }
        heatCurve.validate();
        return heatCurve;
    }

    static void save(Context context, final HeatCurve heatCurve) throws JSONException {
        heatCurve.validate();
        HashSet hashSet = new HashSet(Store.prefs(context).getStringSet("deleted_curves", Collections.emptySet()));
        hashSet.remove(heatCurve.id);
        Store.prefs(context).edit().putStringSet("deleted_curves", hashSet).apply();
        ArrayList<HeatCurve> arrayListLibrary = library(context);
        arrayListLibrary.removeIf(new Predicate() {
            @Override
            public final boolean test(Object obj) {
                return ((HeatCurve) obj).id.equals(heatCurve.id);
            }
        });
        arrayListLibrary.add(heatCurve);
        if (arrayListLibrary.size() > 100) {
            throw new IllegalArgumentException("Curve library is full");
        }
        JSONArray jSONArray = new JSONArray();
        Iterator<HeatCurve> it = arrayListLibrary.iterator();
        while (it.hasNext()) {
            jSONArray.put(json(it.next()).toString());
        }
        Store.prefs(context).edit().putString("heat_curves", jSONArray.toString()).apply();
    }
}
