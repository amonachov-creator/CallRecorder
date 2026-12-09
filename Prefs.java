package lt.aleksej.callrecorder;

import android.content.Context;
import android.content.SharedPreferences;
import android.telephony.PhoneNumberUtils;
import java.util.HashSet;
import java.util.Set;

final class Prefs {
    private static SharedPreferences p(Context c) { return c.getSharedPreferences("settings", Context.MODE_PRIVATE); }
    static boolean enabled(Context c) { return p(c).getBoolean("enabled", false); }
    static String mode(Context c) { return p(c).getString("mode", "all"); }
    static int sim(Context c) { return p(c).getInt("sim", 0); } // 0=all, 1/2=slot
    static String notice(Context c) { return p(c).getString("notice", "voice"); }
    static boolean speaker(Context c) { return p(c).getBoolean("speaker", true); }
    static Set<String> numbers(Context c) { return new HashSet<>(p(c).getStringSet("numbers", new HashSet<>())); }
    static void put(Context c, String key, Object value) {
        SharedPreferences.Editor e=p(c).edit();
        if(value instanceof Boolean) e.putBoolean(key,(Boolean)value);
        else if(value instanceof Integer) e.putInt(key,(Integer)value);
        else e.putString(key,String.valueOf(value)); e.apply();
    }
    static void setNumbers(Context c, Set<String> v){ p(c).edit().putStringSet("numbers",v).apply(); }
    static boolean allowed(Context c, String number) {
        if ("all".equals(mode(c))) return true;
        if (number == null || number.isBlank()) return false;
        for(String n:numbers(c)) if(PhoneNumberUtils.compare(number,n)) return true;
        return false;
    }
}
