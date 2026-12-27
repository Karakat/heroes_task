package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;
import static programs.Units.template;

class GeneratePresetImplTest {
    private final GeneratePresetImpl generator = new GeneratePresetImpl();
    private final List<Unit> gameTemplates = List.of(
            template("Knight", 30, 5, 50), template("Swordsman", 20, 4, 40),
            template("Pikeman", 15, 3, 30), template("Archer", 10, 2, 20));

    @Test
    void spendsGameBudgetAndKeepsAllUnitsOnDistinctTiles() {
        Army army = generator.generate(gameTemplates, 1500);
        List<Unit> units = army.getUnits();
        assertEquals(1500, army.getPoints());
        assertEquals(army.getPoints(), units.stream().mapToInt(Unit::getCost).sum());
        assertEquals(Map.of("Knight", 11L, "Swordsman", 11L, "Pikeman", 11L, "Archer", 9L),
                units.stream().collect(Collectors.groupingBy(Unit::getUnitType, Collectors.counting())));
        assertEquals(units.size(), units.stream().map(Unit::getName).distinct().count());
        assertTrue(units.stream().allMatch(Unit::isAlive));
        assertPlacement(units);
    }

    @Test
    void replacesOneKnightWhenSixtyPointsCanBuyMoreAttack() {
        Army army = generator.generate(gameTemplates, 60);
        assertEquals(60, army.getPoints());
        assertEquals(6, army.getUnits().stream().mapToInt(Unit::getBaseAttack).sum());
    }

    @Test
    void matchesExhaustiveSearchForGameTemplates() {
        int[] bestHealth = new int[2001];
        for (int knights = 0; knights <= 11; knights++) {
            for (int swordsmen = 0; swordsmen <= 11; swordsmen++) {
                for (int pikemen = 0; pikemen <= 11; pikemen++) {
                    for (int archers = 0; archers <= 11; archers++) {
                        int cost = 50 * knights + 40 * swordsmen + 30 * pikemen + 20 * archers;
                        int health = 30 * knights + 20 * swordsmen + 15 * pikemen + 10 * archers;
                        bestHealth[cost] = Math.max(bestHealth[cost], health);
                    }
                }
            }
        }
        // У игровых шаблонов атака равна цене, делённой на 10.
        int bestCost = 0;
        for (int budget = 0; budget < bestHealth.length; budget++) {
            if (bestHealth[budget] > 0) {
                bestCost = budget;
            }
            Army army = generator.generate(gameTemplates, budget);
            List<Unit> units = army.getUnits();
            String message = "Бюджет " + budget;
            assertEquals(bestCost, army.getPoints(), message);
            assertEquals(bestCost, units.stream().mapToInt(Unit::getCost).sum(), message);
            assertEquals(bestCost / 10, units.stream().mapToInt(Unit::getBaseAttack).sum(), message);
            assertEquals(bestHealth[bestCost], units.stream().mapToInt(Unit::getHealth).sum(), message);
            assertTrue(units.stream().collect(Collectors.groupingBy(Unit::getUnitType, Collectors.counting()))
                    .values().stream().allMatch(count -> count <= 11), message);
            assertPlacement(units);
        }
    }

    @Test
    void prefersAttackThenHealthPerPointAndUsesTheRemainder() {
        Unit cheap = template("Archer", 100, 1, 3);
        Unit fragile = template("Pikeman", 5, 4, 6);
        Unit strong = template("Knight", 10, 6, 9);
        Army army = generator.generate(List.of(cheap, fragile, strong), 21);
        assertEquals(List.of("Knight 1", "Knight 2", "Archer 1"),
                army.getUnits().stream().map(Unit::getName).toList());
        assertEquals(21, army.getPoints());
    }

    @Test
    void createsIndependentCopiesWithoutChangingTemplate() {
        Unit template = template("Archer", 10, 2, 20);
        template.getAttackBonuses().put("Knight", 1.5);
        List<Unit> units = generator.generate(List.of(template), 45).getUnits();
        assertEquals(2, units.size());
        Unit first = units.getFirst();
        assertNotSame(template, first);
        assertEquals("Ranged combat", first.getAttackType());
        assertEquals(2, first.getBaseAttack());
        assertEquals(10, first.getHealth());
        assertEquals(template.getAttackBonuses(), first.getAttackBonuses());
        first.getAttackBonuses().clear();
        assertEquals(1.5, units.getLast().getAttackBonuses().get("Knight"));
        assertEquals("Archer", template.getName());
        assertEquals(1, template.getAttackBonuses().size());
    }

    @Test
    void handlesEmptyOrUnaffordableInputAndRepeatedTypes() {
        Unit knight = template("Knight", 30, 5, 50);
        assertTrue(generator.generate(List.of(), 1500).getUnits().isEmpty());
        assertTrue(generator.generate(List.of(knight), 49).getUnits().isEmpty());
        assertEquals(11, generator.generate(List.of(knight, knight), 1500).getUnits().size());
    }

    @Test
    void deploymentZoneCannotOverflow() {
        List<Unit> templates = IntStream.range(0, 7).mapToObj(i -> template("Type" + i, 1, 1, 1)).toList();
        Army army = generator.generate(templates, 100);
        assertEquals(63, army.getPoints());
        assertPlacement(army.getUnits());
    }

    private static void assertPlacement(List<Unit> units) {
        assertTrue(units.stream().allMatch(u -> u.getxCoordinate() >= 0 && u.getxCoordinate() <= 2
                && u.getyCoordinate() >= 0 && u.getyCoordinate() <= 20));
        assertEquals(units.size(), units.stream()
                .map(u -> List.of(u.getxCoordinate(), u.getyCoordinate())).distinct().count());
    }
}
