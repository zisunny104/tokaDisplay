package dev.toka.display;

import cn.nukkit.Player;
import cn.nukkit.scoreboard.Scoreboard;
import java.lang.reflect.Field;
import java.util.ArrayList;

/**
 * Keeps one board per player and changes it in place. The client identifies a line by the score id the core hands out
 * (1, 2, 3 ... for each new board), and an id it has bound to one text keeps that text: a second board whose ids start at 1 again
 * leaves the old texts on screen, so the sidebar looks frozen. Every board therefore continues after the highest id used so far.
 */
final class SidebarBoard {
    private static long highScoreId;
    private static Field scoreIdField;
    private static boolean noReflection;

    private SidebarBoard() {}

    private static synchronized Field field() {
        if (scoreIdField == null && !noReflection) {
            try { scoreIdField = Scoreboard.class.getDeclaredField("scoreId"); scoreIdField.setAccessible(true); }
            catch (ReflectiveOperationException | RuntimeException error) { noReflection = true; }
        }
        return scoreIdField;
    }
    private static synchronized void continueAfterHighest(Scoreboard board) {
        Field f = field(); if (f == null) return;
        try { f.setLong(board, highScoreId); } catch (ReflectiveOperationException | RuntimeException ignored) {}
    }
    private static synchronized void noteHighest(Scoreboard board) {
        Field f = field(); if (f == null) return;
        try { highScoreId = Math.max(highScoreId, f.getLong(board)); } catch (ReflectiveOperationException | RuntimeException ignored) {}
    }

    /** Shows next to the player; returns the board that is now shown. shown is what the given board holds. */
    static Scoreboard apply(Player player, Scoreboard board, Main.Sidebar shown, Main.Sidebar next) {
        if (board == null || shown == null || !shown.title().equals(next.title())) {
            Scoreboard fresh = new Scoreboard(next.title(), Scoreboard.SortOrder.ASCENDING, Scoreboard.DisplaySlot.SIDEBAR);
            continueAfterHighest(fresh);
            for (int i = 0; i < next.lines().size(); i++) fresh.setScore(next.lines().get(i), next.scores().get(i));
            noteHighest(fresh);
            fresh.showTo(player);
            if (board != null) board.hideFor(player);
            return fresh;
        }
        board.holdUpdates();
        for (String old : new ArrayList<>(board.getScores().keySet())) if (!next.lines().contains(old)) board.removeScore(old);
        for (int i = 0; i < next.lines().size(); i++) board.setScore(next.lines().get(i), next.scores().get(i));
        board.unholdUpdates();
        noteHighest(board);
        return board;
    }
}
