package gr.rf90.qualifier;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

final class Qualifying {
    record Chit(int mp, int check, String pit) {}

    enum Robot {
        SLOW("Slow", 0xffad84e5, new Chit[] {
            new Chit(2, 55, "16"), new Chit(2, 35, "12"), new Chit(3, 55, "12"),
            new Chit(3, 35, "10"), new Chit(3, 65, "14"), new Chit(4, 55, "12"),
            new Chit(4, 35, "10"), new Chit(5, 35, "8"), new Chit(5, 55, "10"),
            new Chit(6, 50, "8")
        }),
        FAST("Fast", 0xffffd95e, new Chit[] {
            new Chit(3, 45, "16"), new Chit(3, 25, "12"), new Chit(4, 60, "14"),
            new Chit(4, 40, "12"), new Chit(4, 20, "10"), new Chit(5, 60, "12"),
            new Chit(5, 40, "10"), new Chit(5, 20, "8"), new Chit(6, 80, "10"),
            new Chit(6, 60, "8")
        }),
        SUPER_FAST("Super Fast", 0xff24262b, new Chit[] {
            new Chit(3, 15, "16"), new Chit(4, 50, "14"), new Chit(4, 30, "12"),
            new Chit(4, 10, "10"), new Chit(5, 50, "12"), new Chit(5, 30, "10"),
            new Chit(5, 10, "8"), new Chit(6, 40, "10"), new Chit(6, 20, "8"),
            new Chit(7, 50, "8")
        }),
        ULTRA_FAST("Ultra Fast", 0xffb9c4d3, new Chit[] {
            new Chit(5, 65, "12 / 22"), new Chit(5, 25, "10 / 22"), new Chit(6, 10, "10 / 20"),
            new Chit(6, 35, "8 / 18"), new Chit(2, 20, "16 / 22"), new Chit(3, 25, "14 / 24"),
            new Chit(4, 25, "12 / 22"), new Chit(4, 15, "10 / 20"), new Chit(5, 15, "8 / 18"),
            new Chit(7, 40, "8 / 20")
        });

        final String label;
        final int color;
        // Each deck is transcribed in file order (01–10) from images/.
        private final Chit[] deck;

        Robot(String label, int color, Chit[] deck) {
            this.label = label;
            this.color = color;
            this.deck = deck;
        }

        int maxCount() {
            return deck.length;
        }
    }

    enum Player {
        BLUE("Blue", 0xff64a4ff), RED("Red", 0xffff676f),
        GREEN("Green", 0xff60cf93), ORANGE("Orange", 0xffff9e54),
        PINK("Pink", 0xffff8ed4), WHITE("White", 0xfff5f7fa);

        final String label;
        final int color;

        Player(String label, int color) {
            this.label = label;
            this.color = color;
        }
    }

    record PlayerResult(Player player, String name, int mp, int check) {}
    record Entry(int slot, String name, boolean robot, int color, int mp, int check, String pit) {}

    private Qualifying() {}

    static List<Entry> grid(int[] counts, List<PlayerResult> players, long seed) {
        List<Entry> entries = new ArrayList<>();
        for (PlayerResult result : players) {
            Player player = result.player();
            entries.add(new Entry(player.ordinal(), result.name(), false, player.color,
                    result.mp(), result.check(), ""));
        }

        Random random = new Random(seed);
        int nextSlot = Player.values().length;
        for (Robot robot : Robot.values()) {
            List<Chit> shuffled = new ArrayList<>(Arrays.asList(robot.deck));
            Collections.shuffle(shuffled, random);
            for (int i = 0; i < counts[robot.ordinal()]; i++) {
                Chit chit = shuffled.get(i);
                entries.add(new Entry(nextSlot + i, robot.label, true, robot.color,
                        chit.mp(), chit.check(), chit.pit()));
            }
            nextSlot += shuffled.size();
        }

        // Give every possible entrant a random priority once per qualifying.
        // Keeping the seed lets the user correct inputs without redrawing chits or ties.
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < nextSlot; i++) {
            slots.add(i);
        }
        Collections.shuffle(slots, random);
        int[] priority = new int[nextSlot];
        for (int i = 0; i < nextSlot; i++) {
            priority[slots.get(i)] = i;
        }
        entries.sort(Comparator.comparingInt(Entry::mp).reversed()
                .thenComparingInt(Entry::check)
                .thenComparingInt(entry -> priority[entry.slot()]));
        return entries;
    }
}
