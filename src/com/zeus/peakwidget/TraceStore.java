package com.zeus.peakwidget;

import android.content.Context;
import com.zeus.peakwidget.SessionTrace;
import java.util.Iterator;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

final class TraceStore {
    private TraceStore() {
    }

    static String document(SessionTrace sessionTrace) throws JSONException {
        JSONObject jSONObject = new JSONObject();
        jSONObject.put("schema", "puffco-plus-trace");
        jSONObject.put("version", 1);
        jSONObject.put("unit", "C");
        JSONArray jSONArray = new JSONArray();
        Iterator<SessionTrace.Point> it = sessionTrace.copy().iterator();
        while (it.hasNext()) {
            SessionTrace.Point next = it.next();
            JSONArray jSONArray2 = new JSONArray();
            jSONArray2.put(next.t);
            jSONArray2.put(Float.isFinite(next.measured) ? Float.valueOf(next.measured) : JSONObject.NULL);
            jSONArray2.put(Float.isFinite(next.target) ? Float.valueOf(next.target) : JSONObject.NULL);
            jSONArray.put(jSONArray2);
        }
        jSONObject.put("points", jSONArray);
        jSONObject.put("integral", sessionTrace.integral());
        jSONObject.put("weightedSeconds", sessionTrace.seconds());
        jSONObject.put("peak", Float.isFinite(sessionTrace.peak()) ? Float.valueOf(sessionTrace.peak()) : JSONObject.NULL);
        return jSONObject.toString();
    }

    static void restore(Context context, SessionTrace sessionTrace) {
        if (sessionTrace.copy().isEmpty()) {
            try {
                String string = Store.prefs(context).getString("last_session_trace", "");
                if (string.length() > 262144) {
                    return;
                }
                JSONObject jSONObject = new JSONObject(string);
                if ("puffco-plus-trace".equals(jSONObject.getString("schema")) && jSONObject.getInt("version") == 1 && "C".equals(jSONObject.getString("unit"))) {
                    JSONArray jSONArray = jSONObject.getJSONArray("points");
                    if (jSONArray.length() > 1200) {
                        return;
                    }
                    SessionTrace sessionTrace2 = new SessionTrace();
                    float f = -1.0f;
                    int i = 0;
                    while (i < jSONArray.length()) {
                        JSONArray jSONArray2 = jSONArray.getJSONArray(i);
                        if (jSONArray2.length() != 3) {
                            return;
                        }
                        float f2 = (float) jSONArray2.getDouble(0);
                        float f3 = Float.NaN;
                        float f4 = jSONArray2.isNull(1) ? Float.NaN : (float) jSONArray2.getDouble(1);
                        if (!jSONArray2.isNull(2)) {
                            f3 = (float) jSONArray2.getDouble(2);
                        }
                        if (!Float.isFinite(f2) || f2 <= f || f2 > 7200.0f) {
                            return;
                        }
                        if (!Float.isFinite(f4) || (f4 >= 0.0f && f4 <= 450.0f)) {
                            if (!Float.isFinite(f3) || (f3 >= 0.0f && f3 <= 450.0f)) {
                                sessionTrace2.add(f2, f4, f3);
                                i++;
                                f = f2;
                                continue;
                            }
                            return;
                        }
                        return;
                    }
                    Iterator<SessionTrace.Point> it = sessionTrace2.copy().iterator();
                    while (it.hasNext()) {
                        SessionTrace.Point next = it.next();
                        sessionTrace.add(next.t, next.measured, next.target);
                    }
                    if (jSONObject.isNull("peak")) {
                        return;
                    }
                    sessionTrace.summary(jSONObject.optDouble("integral", 0.0d), jSONObject.optDouble("weightedSeconds", 0.0d), (float) jSONObject.getDouble("peak"));
                }
            } catch (Exception e) {
            }
        }
    }

    static void save(Context context, SessionTrace sessionTrace) {
        try {
            Store.prefs(context).edit().putString("last_session_trace", document(sessionTrace)).apply();
        } catch (Exception e) {
        }
    }
}
