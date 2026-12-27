package programs;

import com.battle.heroes.army.Unit;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;
import static programs.Units.at;

class SuitableForAttackUnitsFinderImplTest {
    private final SuitableForAttackUnitsFinderImpl finder = new SuitableForAttackUnitsFinderImpl();

    @Test
    void leftArmyExposesLargestXEvenWithGapsAndUnsortedColumns() {
        Unit front = at(2, 4);
        Unit back = at(0, 20);
        Unit dead = at(1, 20);
        dead.setAlive(false);
        var targets = finder.getSuitableUnits(List.of(
                List.of(front), List.of(back, at(0, 4)), List.of(dead)), true);

        assertEquals(List.of(front, back), targets);
        // Библиотека перемешивает результат перед выбором цели.
        Collections.swap(targets, 0, 1);
        assertSame(back, targets.getFirst());
    }

    @Test
    void rightArmyExposesSmallestXAtEachY() {
        Unit front = at(24, 0);
        Unit middle = at(25, 8);
        var columns = List.of(List.of(front), List.of(middle, at(25, 0)), List.of(at(26, 0), at(26, 8)));
        assertEquals(List.of(front, middle), finder.getSuitableUnits(columns, false));
    }

    @Test
    void matchesDirectVisibilityCheckOnBothSides() {
        Random random = new Random(42);
        for (boolean left : List.of(true, false)) {
            for (int sample = 0; sample < 500; sample++) {
                List<List<Unit>> columns = new ArrayList<>();
                List<Unit> living = new ArrayList<>();
                for (int x = left ? 0 : 24; x < (left ? 3 : 27); x++) {
                    List<Unit> column = new ArrayList<>();
                    for (int y = 0; y < 21; y++) {
                        if (random.nextBoolean()) {
                            Unit unit = at(x, y);
                            unit.setAlive(random.nextBoolean());
                            column.add(unit);
                            if (unit.isAlive()) {
                                living.add(unit);
                            }
                        }
                    }
                    columns.add(column);
                }
                Collections.shuffle(columns, random);
                List<Unit> expected = living.stream().filter(unit -> living.stream().noneMatch(other ->
                        other.getyCoordinate() == unit.getyCoordinate() && (left
                                ? other.getxCoordinate() > unit.getxCoordinate()
                                : other.getxCoordinate() < unit.getxCoordinate()))).toList();
                List<Unit> actual = finder.getSuitableUnits(columns, left);
                assertEquals(expected.size(), actual.size());
                assertEquals(new HashSet<>(expected), new HashSet<>(actual));
            }
        }
    }

    @Test
    void noLivingTargets() {
        Unit dead = at(2, 2);
        dead.setAlive(false);
        assertTrue(finder.getSuitableUnits(List.of(List.of(), List.of(dead), List.of()), true).isEmpty());
    }
}
