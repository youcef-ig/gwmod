package com.gwmod;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Links {
    /** "https://twitch.tv/youcef", "twitch.tv/youcef", "@youcef" or "youcef" -> "youcef" */
    static String twitch(String in) {
        String s = in.trim().replaceFirst("(?i)^https?://", "").replaceFirst("(?i)^(www\\.)?twitch\\.tv/", "");
        s = s.split("[/?#]")[0].replaceFirst("^@", "");
        return s;
    }

    /** YouTube watch / live / youtu.be link or a bare 11-char video id -> id, or null if it doesn't look right */
    static String youtubeId(String in) {
        String s = in.trim();
        Matcher m = Pattern.compile("[?&]v=([A-Za-z0-9_-]{11})").matcher(s);
        if (m.find()) return m.group(1);
        m = Pattern.compile("(?:youtu\\.be/|/live/|/embed/|/shorts/)([A-Za-z0-9_-]{11})").matcher(s);
        if (m.find()) return m.group(1);
        return s.matches("[A-Za-z0-9_-]{11}") ? s : null;
    }
}
