package com.gwmod;

import java.util.*;
import java.util.regex.Pattern;

public final class Giveaway {
    private static final Pattern IGN = Pattern.compile("[A-Za-z0-9_.]{3,17}");
    public String prize = "";
    public boolean open;
    public int max = 0;          // 0 = no limit
    public long endAtMs, totalMs;
    /** key ("twitch:name", "youtube:name", "manual:ign") -> in-game name */
    public final LinkedHashMap<String, String> entries = new LinkedHashMap<>();
    /** key -> "Twitch: Name" label for the winner banner */
    public final Map<String, String> labels = new HashMap<>();

    public void start(String prize) { this.prize = prize; this.open = true; entries.clear(); labels.clear(); }
    public void close() { open = false; }

    /** Returns a reply to show locally, or null to ignore. */
    public String handle(String platform, String user, String msg) {
        if (!open || !msg.toLowerCase().startsWith("!join")) return null;
        String[] parts = msg.trim().split("\\s+");
        // "!join Username" uses the typed name; plain "!join" falls back to their chat name
        String ign = parts.length >= 2 ? parts[1] : user;
        if (!IGN.matcher(ign).matches()) return user + ": type !join YourMinecraftUsername";
        String key = platform + ":" + user.toLowerCase();
        for (var e : entries.entrySet())
            if (!e.getKey().equals(key) && e.getValue().equalsIgnoreCase(ign))
                return user + ": that IGN is already entered";
        if (max > 0 && entries.size() >= max && !entries.containsKey(key))
            return user + ": giveaway is full (" + max + ")";
        entries.put(key, ign);
        labels.put(key, Character.toUpperCase(platform.charAt(0)) + platform.substring(1) + ": " + user);
        return "+ " + ign + " (" + user + ") entered - " + entries.size() + (max > 0 ? "/" + max : "") + " total";
    }

    public List<String> igns() { return new ArrayList<>(entries.values()); }
}
