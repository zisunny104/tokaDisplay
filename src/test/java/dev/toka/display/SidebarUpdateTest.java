package dev.toka.display;

import cn.nukkit.Player;
import cn.nukkit.network.protocol.DataPacket;
import cn.nukkit.network.protocol.RemoveObjectivePacket;
import cn.nukkit.network.protocol.SetScorePacket;
import cn.nukkit.scoreboard.Scoreboard;
import java.lang.reflect.Field;
import java.util.*;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Regression for 0.5.28 (frozen sidebar): a new board for every changed line text made the core number the lines 1..n again,
 * and the client keeps the text it first bound to an id. The packets a client would get are recorded and checked.
 */
public class SidebarUpdateTest {
    /** A player that only records packets; the constructor is never run. */
    static class Recorder extends Player {
        Recorder() { super(null, null, null); }
        List<DataPacket> sent;
        @Override public boolean dataPacket(DataPacket packet) { sent.add(packet); return true; }
        @Override public boolean isOnline() { return true; }
        @Override public boolean isClosed() { return false; }
        @Override public int hashCode() { return System.identityHashCode(this); }
        @Override public boolean equals(Object o) { return this == o; }
    }
    static Recorder player() throws Exception {
        Field f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe"); f.setAccessible(true);
        Recorder r = (Recorder) ((sun.misc.Unsafe) f.get(null)).allocateInstance(Recorder.class);
        r.sent = new ArrayList<>();
        return r;
    }
    private static Main.Sidebar bar(String direction, int tps) {
        return new Main.Sidebar("t", List.of("[方位]" + direction, "[座標]1", "[TPS]" + tps), List.of(3, 2, 1));
    }
    /** id of a line -> every text the client was told for it */
    private static Map<Long, Set<String>> texts(List<DataPacket> packets) {
        Map<Long, Set<String>> map = new HashMap<>();
        for (DataPacket p : packets) if (p instanceof SetScorePacket s) for (var i : s.infos) if (i.getName() != null) map.computeIfAbsent(i.getScoreboardId(), k -> new TreeSet<>()).add(i.getName());
        return map;
    }

    /** What 0.5.28 did: a new board whenever a text changed. The same id is told two texts. */
    @Test public void newBoardPerChangeReusesIdsForOtherTexts() throws Exception {
        var p = player();
        Main.Sidebar a = bar("北方", 20), b = bar("南方", 20);
        Scoreboard first = new Scoreboard("t", Scoreboard.SortOrder.ASCENDING, Scoreboard.DisplaySlot.SIDEBAR);
        for (int i = 0; i < 3; i++) first.setScore(a.lines().get(i), a.scores().get(i));
        first.showTo(p);
        Scoreboard second = new Scoreboard("t", Scoreboard.SortOrder.ASCENDING, Scoreboard.DisplaySlot.SIDEBAR);
        for (int i = 0; i < 3; i++) second.setScore(b.lines().get(i), b.scores().get(i));
        second.showTo(p); first.hideFor(p);
        assertTrue("an id carries two texts", texts(p.sent).values().stream().anyMatch(s -> s.size() > 1));
    }

    @Test public void changingLinesNeverGivesOneIdTwoTexts() throws Exception {
        var p = player();
        Scoreboard board = null; Main.Sidebar shown = null;
        String[] dirs = {"北方", "東方", "南方", "西方"};
        for (int n = 0; n < 12; n++) {
            Main.Sidebar next = bar(dirs[n % 4], 20 - n % 3);
            board = SidebarBoard.apply(p, board, shown, next); shown = next;
        }
        for (var e : texts(p.sent).entrySet()) assertEquals("id " + e.getKey(), 1, e.getValue().size());
    }

    @Test public void freshBoardAfterResyncContinuesTheIds() throws Exception {
        var p = player();
        Main.Sidebar one = bar("北方", 20);
        Scoreboard board = SidebarBoard.apply(p, null, null, one);
        board.hideFor(p);
        Main.Sidebar two = bar("南方", 19);
        SidebarBoard.apply(p, null, null, two);
        for (var e : texts(p.sent).entrySet()) assertEquals("id " + e.getKey(), 1, e.getValue().size());
    }

    @Test public void oneChangedLineKeepsTheBoardAndSendsNoNewObjective() throws Exception {
        var p = player();
        Main.Sidebar a = bar("北方", 20), b = bar("北方", 19);
        Scoreboard board = SidebarBoard.apply(p, null, null, a);
        int before = p.sent.size();
        Scoreboard same = SidebarBoard.apply(p, board, a, b);
        assertSame(board, same);
        assertTrue(p.sent.stream().skip(before).noneMatch(x -> x instanceof RemoveObjectivePacket));
    }
}
