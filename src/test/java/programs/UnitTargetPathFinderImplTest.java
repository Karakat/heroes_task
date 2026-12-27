package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;
import static programs.Units.at;

class UnitTargetPathFinderImplTest {
    private final UnitTargetPathFinderImpl finder = new UnitTargetPathFinderImpl();

    @Test
    void exampleIncludesEndpointsAndDiagonalStep() {
        Unit start = at(1, 2);
        Unit goal = at(0, 0);
        var path = finder.getTargetPath(start, goal, List.of(start, goal));
        assertEquals(3, path.size());
        assertCell(path.getFirst(), 1, 2);
        assertCell(path.get(1), 0, 1);
        assertCell(path.getLast(), 0, 0);
    }

    @Test
    void shortestDetourAroundLiveWallChangesAfterDeath() {
        Unit start = at(0, 0);
        Unit goal = at(2, 0);
        Unit blocker = at(1, 1);
        List<Unit> wall = List.of(at(1, 0), blocker);
        var path = finder.getTargetPath(start, goal, wall);
        assertEquals(5, path.size());
        assertCell(path.get(1), 0, 1);
        assertCell(path.get(2), 1, 2);
        assertCell(path.get(3), 2, 1);
        blocker.setAlive(false);
        var shorter = finder.getTargetPath(start, goal, wall);
        assertEquals(3, shorter.size());
        assertCell(shorter.get(1), 1, 1);
    }

    @Test
    void surroundedCornerIsUnreachable() {
        assertTrue(finder.getTargetPath(at(0, 0), at(26, 20),
                List.of(at(25, 20), at(26, 19), at(25, 19))).isEmpty());
    }

    @Test
    void allOpenBoardDistancesFromCornerEqualChebyshevDistance() {
        Unit start = at(26, 20);
        for (int x = 0; x < 27; x++) {
            for (int y = 0; y < 21; y++) {
                var path = finder.getTargetPath(start, at(x, y), List.of());
                assertEquals(1 + Math.max(26 - x, 20 - y), path.size());
                assertCell(path.getFirst(), 26, 20);
                assertCell(path.getLast(), x, y);
                for (int i = 1; i < path.size(); i++) {
                    Edge a = path.get(i - 1);
                    Edge b = path.get(i);
                    assertEquals(1, Math.max(Math.abs(a.getX() - b.getX()), Math.abs(a.getY() - b.getY())));
                }
            }
        }
    }

    @Test
    void matchesDijkstraOnRandomMaps() {
        Random random = new Random(27);
        for (int sample = 0; sample < 1000; sample++) {
            Unit start = at(random.nextInt(27), random.nextInt(21));
            Unit goal = at(random.nextInt(27), random.nextInt(21));
            List<Unit> units = new ArrayList<>(List.of(start, goal));
            boolean[][] blocked = new boolean[27][21];
            double density = random.nextDouble();
            for (int x = 0; x < 27; x++) {
                for (int y = 0; y < 21; y++) {
                    if (random.nextDouble() < density && !occupies(start, x, y) && !occupies(goal, x, y)) {
                        Unit unit = at(x, y);
                        unit.setAlive(random.nextInt(10) != 0);
                        units.add(unit);
                        blocked[x][y] = unit.isAlive();
                    }
                }
            }
            List<Edge> path = finder.getTargetPath(start, goal, units);
            int distance = dijkstra(start, goal, blocked);
            assertEquals(distance + 1, path.size(), "Карта " + sample);
            if (path.isEmpty()) {
                continue;
            }
            assertCell(path.getFirst(), start.getxCoordinate(), start.getyCoordinate());
            assertCell(path.getLast(), goal.getxCoordinate(), goal.getyCoordinate());
            for (int i = 1; i < path.size(); i++) {
                Edge prev = path.get(i - 1);
                Edge next = path.get(i);
                assertFalse(blocked[next.getX()][next.getY()]);
                assertEquals(1, Math.max(Math.abs(next.getX() - prev.getX()), Math.abs(next.getY() - prev.getY())));
            }
        }
    }

    private static int dijkstra(Unit start, Unit goal, boolean[][] blocked) {
        record Step(int x, int y, int distance) {}
        PriorityQueue<Step> queue = new PriorityQueue<>(Comparator.comparingInt(Step::distance));
        boolean[][] visited = new boolean[27][21];
        queue.add(new Step(start.getxCoordinate(), start.getyCoordinate(), 0));
        while (!queue.isEmpty()) {
            Step step = queue.remove();
            if (visited[step.x()][step.y()]) {
                continue;
            }
            if (occupies(goal, step.x(), step.y())) {
                return step.distance();
            }
            visited[step.x()][step.y()] = true;
            for (int x = Math.max(0, step.x() - 1); x <= Math.min(26, step.x() + 1); x++) {
                for (int y = Math.max(0, step.y() - 1); y <= Math.min(20, step.y() + 1); y++) {
                    if (!blocked[x][y] && !visited[x][y]) {
                        queue.add(new Step(x, y, step.distance() + 1));
                    }
                }
            }
        }
        return -1;
    }

    private static boolean occupies(Unit unit, int x, int y) {
        return unit.getxCoordinate() == x && unit.getyCoordinate() == y;
    }

    private static void assertCell(Edge edge, int x, int y) {
        assertEquals(x, edge.getX());
        assertEquals(y, edge.getY());
    }
}
