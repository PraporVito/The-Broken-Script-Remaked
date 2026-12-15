package com.praporvito.thebrokenscriptremaked.item;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Known page textures from assets/thebrokenscriptremaked/textures/books/.
 * Any other texture in that folder can still be referenced by its file name.
 */
public final class LorePages {
    public static final String BASIC = "basic_page";
    public static final String DT = "dt_page";
    public static final String H = "h_page";
    public static final String HITAH = "hitah_page";
    public static final String HM = "hm_page";
    public static final String HMAC = "hmac_page";
    public static final String IFWIA = "ifwia_page";
    public static final String INTEGRITY_HIA = "integrity_hia_page";
    public static final String ITTE = "itte_page";
    public static final String MM = "mm_page";
    public static final String MOON = "moon_page";
    public static final String MS = "ms_page";
    public static final String R = "r_page";
    public static final String TM = "tm_page";

    public static final List<String> ALL = List.of(
            BASIC,
            DT,
            H,
            HITAH,
            HM,
            HMAC,
            IFWIA,
            INTEGRITY_HIA,
            ITTE,
            MM,
            MOON,
            MS,
            R,
            TM
    );

    private static final Pattern PAGE_NAME = Pattern.compile("[a-z0-9_]+");

    private LorePages() {
    }

    public static String normalize(String raw) {
        if (raw == null) return "";
        String name = raw.trim().toLowerCase(Locale.ROOT);
        if (name.endsWith(".png")) {
            name = name.substring(0, name.length() - 4);
        }
        return name;
    }

    public static boolean isValidName(String name) {
        return PAGE_NAME.matcher(name).matches();
    }
}
