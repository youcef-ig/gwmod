package com.gwmod;

import java.util.*;

/** 12 minigames. Each one plays out among the entrants and returns the lines to show + a winner. */
public final class Games {
    public record Outcome(List<String> lines, String winner) {}
    public interface Game { String name(); String desc(); Outcome play(List<String> players, Random r); }
    private interface Fn { Outcome run(List<String> p, Random r); }

    private static Game g(String n, String d, Fn f) {
        return new Game() {
            public String name() { return n; }
            public String desc() { return d; }
            public Outcome play(List<String> p, Random r) { return f.run(new ArrayList<>(p), r); }
        };
    }

    public static final List<Game> ALL = List.of(
        g("horse", "Horse race - first to the finish line", Games::horse),
        g("coinflip", "Coin flip knockout bracket", (p, r) -> bracket(p, r, "coinflip", (a, b, L) -> {
            boolean h = r.nextBoolean(); L.add(a + " vs " + b + ": " + (h ? "HEADS" : "TAILS")); return h ? a : b; })),
        g("dice", "Dice duel knockout bracket", (p, r) -> bracket(p, r, "dice", (a, b, L) -> {
            int x, y; do { x = d6(r) + d6(r); y = d6(r) + d6(r); } while (x == y);
            L.add(a + " rolls " + x + " vs " + b + " rolls " + y); return x > y ? a : b; })),
        g("rps", "Rock-paper-scissors knockout bracket", (p, r) -> bracket(p, r, "rps", (a, b, L) -> {
            String[] m = {"rock", "paper", "scissors"}; int x, y;
            do { x = r.nextInt(3); y = r.nextInt(3); } while (x == y);
            L.add(a + " " + m[x] + " vs " + b + " " + m[y]); return (x - y + 3) % 3 == 1 ? a : b; })),
        g("guess", "Closest to the secret number (1-1000) wins", Games::guess),
        g("slots", "Everyone pulls the slot machine, best spin wins", Games::slots),
        g("highcard", "Everyone draws a card, highest wins", Games::highCard),
        g("hotpotato", "Hot potato - holder when it explodes is out", Games::hotPotato),
        g("royale", "Battle royale - last one standing", Games::royale),
        g("wheel", "Spin the wheel of names", Games::wheel),
        g("highlow", "Higher or lower - wrong guess is out", Games::highLow),
        g("reaction", "Reaction test - fastest wins, false starts out", Games::reaction)
    );

    public static Game find(String name) {
        for (Game x : ALL) if (x.name().equalsIgnoreCase(name)) return x;
        return null;
    }

    public static Game random(Random r) { return ALL.get(r.nextInt(ALL.size())); }

    private static int d6(Random r) { return 1 + r.nextInt(6); }

    private interface Duel { String fight(String a, String b, List<String> lines); }

    private static Outcome bracket(List<String> p, Random r, String title, Duel duel) {
        List<String> L = new ArrayList<>();
        Collections.shuffle(p, r);
        int round = 1;
        while (p.size() > 1) {
            L.add("-- " + title + " round " + round++ + " (" + p.size() + " left) --");
            List<String> next = new ArrayList<>();
            for (int i = 0; i + 1 < p.size(); i += 2) next.add(duel.fight(p.get(i), p.get(i + 1), L));
            if (p.size() % 2 == 1) { next.add(p.get(p.size() - 1)); L.add(p.get(p.size() - 1) + " gets a bye"); }
            p = next;
        }
        return new Outcome(L, p.get(0));
    }

    private static Outcome horse(List<String> p, Random r) {
        List<String> L = new ArrayList<>(List.of("The horses are at the gate... and they're off!"));
        Map<String, Integer> pos = new LinkedHashMap<>();
        for (String s : p) pos.put(s, 0);
        int goal = 20, tick = 0;
        while (true) {
            for (String s : p) pos.merge(s, 1 + r.nextInt(3), Integer::sum);
            tick++;
            String lead = Collections.max(pos.entrySet(), Map.Entry.comparingByValue()).getKey();
            if (pos.get(lead) >= goal) {
                List<String> top = pos.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(3).map(Map.Entry::getKey).toList();
                L.add("FINISH! " + lead + " wins by a nose! Podium: " + String.join(", ", top));
                return new Outcome(L, lead);
            }
            if (tick % 2 == 0) L.add("Lap " + tick + ": " + lead + " leads at " + pos.get(lead) + "/" + goal);
        }
    }

    private static Outcome guess(List<String> p, Random r) {
        List<String> L = new ArrayList<>();
        int secret = 1 + r.nextInt(1000);
        L.add("Secret number locked in. Everyone guesses...");
        String best = null; int bd = Integer.MAX_VALUE;
        for (String s : p) {
            int gu = 1 + r.nextInt(1000), d = Math.abs(gu - secret);
            if (d < bd || (d == bd && r.nextBoolean())) { bd = d; best = s; }
        }
        L.add("The number was " + secret + ". " + best + " was closest (off by " + bd + ")!");
        return new Outcome(L, best);
    }

    private static Outcome slots(List<String> p, Random r) {
        String[] sym = {"CHERRY", "LEMON", "BELL", "STAR", "7"};
        List<String> L = new ArrayList<>(); String best = null; int bs = -1;
        for (String s : p) {
            int a = r.nextInt(5), b = r.nextInt(5), c = r.nextInt(5);
            int score = (a == b && b == c) ? 100 + a : (a == b || b == c || a == c) ? 10 + Math.max(a, Math.max(b, c)) : Math.max(a, Math.max(b, c));
            if (p.size() <= 12) L.add(s + " pulls [" + sym[a] + " | " + sym[b] + " | " + sym[c] + "]");
            if (score > bs || (score == bs && r.nextBoolean())) { bs = score; best = s; }
        }
        L.add(best + " hits the best spin!");
        return new Outcome(L, best);
    }

    private static Outcome highCard(List<String> p, Random r) {
        String[] face = {"2","3","4","5","6","7","8","9","10","J","Q","K","A"};
        List<String> L = new ArrayList<>(); String best = null; int bv = -1;
        for (String s : p) {
            int v = r.nextInt(13);
            if (p.size() <= 12) L.add(s + " draws " + face[v]);
            if (v > bv || (v == bv && r.nextBoolean())) { bv = v; best = s; }
        }
        L.add(best + " wins with the " + face[bv] + "!");
        return new Outcome(L, best);
    }

    private static Outcome hotPotato(List<String> p, Random r) {
        List<String> L = new ArrayList<>(List.of("Hot potato! Pass it around..."));
        Collections.shuffle(p, r);
        while (p.size() > 1) {
            String out = p.remove(r.nextInt(p.size()));
            L.add("BOOM! The potato explodes on " + out + " (" + p.size() + " left)");
        }
        return new Outcome(L, p.get(0));
    }

    private static Outcome royale(List<String> p, Random r) {
        List<String> L = new ArrayList<>(List.of("Battle royale begins! " + p.size() + " fighters drop in."));
        String[] verbs = {"snipes", "axes", "ambushes", "outplays", "clutches against"};
        while (p.size() > 1) {
            String a = p.get(r.nextInt(p.size())), b;
            do { b = p.get(r.nextInt(p.size())); } while (b.equals(a));
            p.remove(b);
            L.add(a + " " + verbs[r.nextInt(verbs.length)] + " " + b + " (" + p.size() + " left)");
        }
        return new Outcome(L, p.get(0));
    }

    private static Outcome wheel(List<String> p, Random r) {
        String w = p.get(r.nextInt(p.size()));
        return new Outcome(List.of("Spinning the wheel with " + p.size() + " names...", "...slowing down...", "The wheel lands on " + w + "!"), w);
    }

    private static Outcome highLow(List<String> p, Random r) {
        List<String> L = new ArrayList<>(List.of("Higher or lower! Wrong guess is out."));
        int card = 1 + r.nextInt(13), rounds = 0;
        while (p.size() > 1 && rounds++ < 60) {
            int next; do { next = 1 + r.nextInt(13); } while (next == card);
            boolean higher = next > card;
            List<String> survivors = new ArrayList<>();
            for (String s : p) if (r.nextBoolean() == higher) survivors.add(s);
            L.add(card + " -> " + next + " (" + (higher ? "higher" : "lower") + "): " + survivors.size() + " survive");
            if (!survivors.isEmpty()) p = survivors;
            card = next;
        }
        String w = p.get(r.nextInt(p.size()));
        L.add(w + " wins!");
        return new Outcome(L, w);
    }

    private static Outcome reaction(List<String> p, Random r) {
        List<String> L = new ArrayList<>(List.of("Get ready... wait for GREEN..."));
        String best = null; int bt = Integer.MAX_VALUE; int fouls = 0;
        for (String s : p) {
            if (r.nextInt(10) == 0) { fouls++; continue; }
            int t = 150 + r.nextInt(450);
            if (t < bt) { bt = t; best = s; }
        }
        if (best == null) best = p.get(r.nextInt(p.size()));
        if (fouls > 0) L.add(fouls + " false start(s) disqualified!");
        L.add("GREEN! " + best + " reacts in " + bt + "ms!");
        return new Outcome(L, best);
    }
}
