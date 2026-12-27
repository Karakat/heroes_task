package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.UnitTargetPathFinder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static programs.Battlefield.HEIGHT;
import static programs.Battlefield.WIDTH;

public class UnitTargetPathFinderImpl implements UnitTargetPathFinder {
    private static final int UNVISITED = -1;
    private static final int BLOCKED = -2;
    private static final int[][] DIRECTIONS = {
            {0, -1}, {0, 1}, {-1, 0}, {1, 0},
            {-1, -1}, {-1, 1}, {1, -1}, {1, 1}
    };

    @Override
    public List<Edge> getTargetPath(Unit attackUnit, Unit targetUnit, List<Unit> existingUnitList) {
        int start = cell(attackUnit);
        int goal = cell(targetUnit);
        if (start < 0 || goal < 0) {
            return List.of();
        }

        // Обратный BFS сразу записывает следующий шаг в сторону цели.
        int[] next = new int[WIDTH * HEIGHT];
        Arrays.fill(next, UNVISITED);
        for (Unit unit : existingUnitList) {
            int position = cell(unit);
            if (unit.isAlive() && position >= 0 && position != start && position != goal) {
                next[position] = BLOCKED;
            }
        }
        int[] queue = new int[WIDTH * HEIGHT];
        int head = 0;
        int tail = 0;
        queue[tail++] = goal;
        next[goal] = goal;
        while (head < tail && next[start] == UNVISITED) {
            int current = queue[head++];
            int x = current % WIDTH;
            int y = current / WIDTH;
            for (int[] direction : DIRECTIONS) {
                int neighbor = cell(x + direction[0], y + direction[1]);
                if (neighbor >= 0 && next[neighbor] == UNVISITED) {
                    next[neighbor] = current;
                    queue[tail++] = neighbor;
                }
            }
        }

        if (next[start] == UNVISITED) {
            return List.of();
        }
        List<Edge> path = new ArrayList<>();
        for (int current = start; current != goal; current = next[current]) {
            path.add(new Edge(current % WIDTH, current / WIDTH));
        }
        path.add(new Edge(goal % WIDTH, goal / WIDTH));
        return path;
    }

    private static int cell(Unit unit) {
        return cell(unit.getxCoordinate(), unit.getyCoordinate());
    }

    private static int cell(int x, int y) {
        return x >= 0 && x < WIDTH && y >= 0 && y < HEIGHT ? y * WIDTH + x : -1;
    }
}
