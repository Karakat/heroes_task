package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.SimulateBattle;

import java.util.Comparator;
import java.util.LinkedHashSet;

public class SimulateBattleImpl implements SimulateBattle {
    // GameScreen устанавливает это поле через рефлексию.
    private PrintBattleLog printBattleLog;

    public SimulateBattleImpl() {
        this((unit, target) -> {});
    }

    SimulateBattleImpl(PrintBattleLog printBattleLog) {
        this.printBattleLog = printBattleLog;
    }

    @Override
    public void simulate(Army playerArmy, Army computerArmy) throws InterruptedException {
        long previousHealth = Long.MAX_VALUE;
        while (true) {
            // Без лечения раунд с уроном всегда уменьшает суммарное здоровье.
            long health = totalHealth(playerArmy) + totalHealth(computerArmy);
            if (health >= previousHealth) {
                return;
            }
            previousHealth = health;
            Side player = new Side(playerArmy);
            Side computer = new Side(computerArmy);
            if (player.alive == 0 || computer.alive == 0) {
                return;
            }

            boolean playerTurn = player.turns.getFirst().getBaseAttack() >= computer.turns.getFirst().getBaseAttack();
            while (!player.turns.isEmpty() || !computer.turns.isEmpty()) {
                boolean playerAttacks = computer.turns.isEmpty() || (playerTurn && !player.turns.isEmpty());
                Side active = playerAttacks ? player : computer;
                Side enemy = playerAttacks ? computer : player;
                Unit attacker = active.turns.removeFirst();
                Unit target = attacker.getProgram().attack();
                printBattleLog.printBattleLog(attacker, target);

                if (!attacker.isAlive()) {
                    active.alive--;
                }
                if (target != null && target != attacker && !target.isAlive()) {
                    enemy.turns.remove(target);
                    enemy.alive--;
                }
                if (active.alive == 0 || enemy.alive == 0) {
                    return;
                }
                playerTurn = !playerAttacks;
            }
        }
    }

    private static long totalHealth(Army army) {
        return army.getUnits().stream().filter(Unit::isAlive).mapToLong(Unit::getHealth).sum();
    }

    private static final class Side {
        final LinkedHashSet<Unit> turns = new LinkedHashSet<>();
        int alive;

        Side(Army army) {
            army.getUnits().stream()
                    .filter(Unit::isAlive)
                    .sorted(Comparator.comparingInt(Unit::getBaseAttack).reversed())
                    .forEachOrdered(turns::add);
            alive = turns.size();
        }
    }
}
