package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Program;
import com.battle.heroes.army.programs.computer.ComputerKnightProgram;
import com.battle.heroes.army.programs.user.UserArcherProgram;
import com.battle.heroes.util.GameSpeedUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;
import static programs.Units.at;
import static programs.Units.template;

@Timeout(3)
class SimulateBattleImplTest {
    private final List<Unit> turns = new ArrayList<>();
    private final List<Unit> targets = new ArrayList<>();
    private final SimulateBattleImpl battle = new SimulateBattleImpl((attacker, target) -> {
        turns.add(attacker);
        targets.add(target);
    });

    @Test
    void alternatesAfterRemovingNextOpponentAndFinishesRemainingTurns() throws InterruptedException {
        Unit strong = template("A", 1, 9, 1);
        Unit medium = template("B", 1, 5, 1);
        Unit weak = template("C", 1, 2, 1);
        Unit first = template("D", 1, 8, 1);
        Unit last = template("E", 1, 1, 1);
        action(strong, () -> kill(first));
        action(last, () -> null);
        action(medium, () -> null);
        action(weak, () -> kill(last));
        Army enemies = new Army(List.of(last, first));
        battle.simulate(new Army(List.of(weak, medium, strong)), enemies);
        assertEquals(List.of(strong, last, medium, weak), turns);
        assertSame(first, targets.getFirst());
        assertNull(targets.get(1));
        assertSame(last, targets.getLast());
        assertEquals(2, enemies.getUnits().size());
    }

    @Test
    void strongestComputerUnitCanEndFightBeforeOthersMove() throws InterruptedException {
        Unit player = template("A", 1, 2, 1);
        Unit enemy = template("B", 1, 3, 1);
        Unit reserve = template("C", 1, 1, 1);
        action(enemy, () -> kill(player));
        battle.simulate(new Army(List.of(player)), new Army(List.of(reserve, enemy)));
        assertEquals(List.of(enemy), turns);
    }

    @Test
    void nextRoundReordersSurvivorsAndTiesStartWithPlayer() throws InterruptedException {
        Unit player = template("A", 1, 5, 1);
        Unit ally = template("B", 1, 1, 1);
        Unit enemy = template("C", 2, 5, 1);
        action(player, () -> {
            enemy.setHealth(1);
            return enemy;
        });
        action(enemy, () -> {
            ally.setBaseAttack(6);
            return null;
        });
        action(ally, () -> turns.size() == 2 ? null : kill(enemy));
        battle.simulate(new Army(List.of(ally, player)), new Army(List.of(enemy)));
        assertEquals(List.of(player, enemy, ally, ally), turns);
    }

    @Test
    void stopsAfterRoundOfSkipsAndLogsBothKinds() throws InterruptedException {
        Unit player = at(24, 0);
        Unit enemy = at(0, 0);
        action(player, () -> null);
        action(enemy, () -> enemy);
        battle.simulate(new Army(List.of(player)), new Army(List.of(enemy)));
        assertEquals(List.of(player, enemy), turns);
        assertNull(targets.getFirst());
        assertSame(enemy, targets.getLast());
    }

    @Test
    void simultaneousDeathsEndBattleBeforeEnemyReserveMoves() throws InterruptedException {
        Unit player = template("A", 1, 5, 1);
        Unit enemy = template("B", 1, 3, 1);
        Unit reserve = template("C", 1, 2, 1);
        action(player, () -> {
            kill(player);
            return kill(enemy);
        });
        action(reserve, () -> fail("Бой уже завершён"));
        battle.simulate(new Army(List.of(player)), new Army(List.of(enemy, reserve)));
        assertEquals(List.of(player), turns);
        assertEquals(List.of(enemy), targets);
    }

    @Test
    void simultaneousDeathsLeaveBothReservesInTurnOrder() throws InterruptedException {
        Unit player = template("A", 1, 5, 1);
        Unit ally = template("B", 1, 1, 1);
        Unit enemy = template("C", 1, 4, 1);
        Unit reserve = template("D", 1, 2, 1);
        action(player, () -> {
            kill(player);
            return kill(enemy);
        });
        action(reserve, () -> kill(ally));
        battle.simulate(new Army(List.of(player, ally)), new Army(List.of(enemy, reserve)));
        assertEquals(List.of(player, reserve), turns);
    }

    @Test
    void stopsWhenTargetsAreReturnedWithoutDamage() throws InterruptedException {
        Unit player = at(24, 0);
        Unit enemy = at(0, 0);
        action(player, () -> {
            assertTrue(turns.isEmpty(), "Повтор раунда без урона");
            return enemy;
        });
        action(enemy, () -> player);
        battle.simulate(new Army(List.of(player)), new Army(List.of(enemy)));
        assertEquals(List.of(player, enemy), turns);
    }

    @Test
    @Timeout(10)
    void handlesFiveRoundsWithLargeArmies() throws InterruptedException {
        int size = 10_000;
        List<Unit> players = new ArrayList<>();
        List<Unit> enemies = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            Unit player = template("A", 5, 1 + i % 5, 1);
            Unit enemy = template("B", 5, 1 + i % 5, 1);
            action(player, () -> {
                enemy.setHealth(enemy.getHealth() - 1);
                return enemy.getHealth() == 0 ? kill(enemy) : enemy;
            });
            action(enemy, () -> null);
            players.add(player);
            enemies.add(enemy);
        }
        battle.simulate(new Army(players), new Army(enemies));
        assertTrue(enemies.stream().noneMatch(Unit::isAlive));
        assertEquals(10 * size - 1, turns.size());
    }

    @Test
    void armyWithoutSurvivorsCannotFight() throws InterruptedException {
        battle.simulate(new Army(List.of(kill(at(24, 0)))), new Army(List.of(at(0, 0))));
        battle.simulate(new Army(List.of(at(24, 0))), new Army());
        assertTrue(turns.isEmpty());
    }

    @Test
    void propagatesInterruptionFromProgram() {
        Unit player = at(24, 0);
        player.setProgram(new Program(player, null, null, null) {
            @Override
            public Unit attack() throws InterruptedException {
                throw new InterruptedException();
            }
        });
        assertThrows(InterruptedException.class,
                () -> battle.simulate(new Army(List.of(player)), new Army(List.of(at(0, 0)))));
        assertTrue(turns.isEmpty());
    }

    @Test
    void libraryProgramsCanFightAcrossTheBoard() throws InterruptedException {
        Unit archer = template("Archer", 10, 2, 20);
        archer.setxCoordinate(26);
        Unit knight = at(2, 20);
        Army player = new Army(List.of(archer));
        Army computer = new Army(List.of(knight));
        GameSpeedUtil speed = new GameSpeedUtil(0);
        archer.setProgram(new UserArcherProgram(archer, player, computer, speed));
        knight.setProgram(new ComputerKnightProgram(knight, computer, player, speed,
                new SuitableForAttackUnitsFinderImpl(), new UnitTargetPathFinderImpl()));
        battle.simulate(player, computer);
        assertEquals(List.of(knight, archer, knight), turns);
        assertFalse(archer.isAlive());
        assertEquals(28, knight.getHealth());
        assertEquals(2, knight.getxCoordinate());
        assertEquals(20, knight.getyCoordinate());
    }

    private static Unit kill(Unit unit) {
        unit.setAlive(false);
        return unit;
    }

    private static void action(Unit actor, Supplier<Unit> attack) {
        actor.setProgram(new Program(actor, null, null, null) {
            @Override
            public Unit attack() {
                return attack.get();
            }
        });
    }
}
