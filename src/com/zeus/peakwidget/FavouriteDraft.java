package com.zeus.peakwidget;

import java.util.ArrayList;
import java.util.Collection;

final class FavouriteDraft {
    final ArrayList<String> keys = new ArrayList<>();
    String tab = "Profiles";
    String adding = "";
    int replacement = -1;

    FavouriteDraft(Collection<String> collection) {
        for (String str : collection) {
            if (valid(str) && !this.keys.contains(str) && this.keys.size() < 3) {
                this.keys.add(str);
            }
        }
    }

    static boolean valid(String str) {
        return str != null && (str.matches("profile:[0-3]") || (str.startsWith("curve:") && str.length() > 6 && str.length() < 100));
    }

    boolean toggle(String str) {
        if (!valid(str)) {
            return false;
        }
        if (this.keys.remove(str)) {
            return true;
        }
        if (this.keys.size() < 3) {
            this.keys.add(str);
            return true;
        }
        this.adding = str;
        this.replacement = -1;
        return false;
    }

    void replace() {
        if (this.replacement < 0 || this.replacement >= this.keys.size() || !valid(this.adding)) {
            throw new IllegalStateException("Choose a slot");
        }
        this.keys.set(this.replacement, this.adding);
        this.adding = "";
        this.replacement = -1;
    }
}
