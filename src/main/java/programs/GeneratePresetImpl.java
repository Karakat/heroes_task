package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.GeneratePreset;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static programs.Battlefield.DEPLOYMENT_WIDTH;
import static programs.Battlefield.HEIGHT;

public class GeneratePresetImpl implements GeneratePreset {
    private static final int TYPE_LIMIT = 11;
    private static final int CAPACITY = DEPLOYMENT_WIDTH * HEIGHT;

    @Override
    public Army generate(List<Unit> unitList, int maxPoints) {
        Map<Unit, List<Unit>> groups = new TreeMap<>(GeneratePresetImpl::compareEfficiency);
        int minCost = Integer.MAX_VALUE;
        for (Unit unit : unitList) {
            if (unit.getCost() > 0 && unit.getCost() <= maxPoints) {
                groups.computeIfAbsent(unit, key -> new ArrayList<>()).add(unit);
                minCost = Math.min(minCost, unit.getCost());
            }
        }

        List<Unit> candidates = new ArrayList<>();
        groups.values().forEach(candidates::addAll);
        Plan plan = select(candidates, maxPoints, minCost, null);
        // Одна замена может освободить очки для нескольких дешёвых бойцов.
        if (plan.points < maxPoints && plan.replaceable != null) {
            Plan alternative = select(candidates, maxPoints, minCost, plan.replaceable);
            if (alternative.attack > plan.attack
                    || (alternative.attack == plan.attack && alternative.health > plan.health)) {
                plan = alternative;
            }
        }

        Army army = new Army();
        for (Batch batch : plan.batches) {
            for (int number = 1; number <= batch.count; number++) {
                army.getUnits().add(recruit(batch.template, number, army.getUnits().size()));
            }
        }
        army.setPoints(plan.points);
        return army;
    }

    private static Plan select(List<Unit> candidates, int budget, int minCost, Unit reduceByOne) {
        List<Batch> batches = new ArrayList<>();
        Set<String> usedTypes = new HashSet<>();
        int freeCells = CAPACITY;
        int remaining = budget;
        long attack = 0;
        long health = 0;
        Unit replaceable = null;
        for (Unit unit : candidates) {
            if (freeCells == 0 || remaining < minCost) {
                break;
            }
            if (unit.getCost() > remaining || !usedTypes.add(unit.getUnitType())) {
                continue;
            }
            int count = Math.min(Math.min(TYPE_LIMIT, freeCells), remaining / unit.getCost());
            if (unit == reduceByOne) {
                count--;
            }
            if (count == 0) {
                continue;
            }
            if (unit.getCost() > minCost) {
                replaceable = unit;
            }
            batches.add(new Batch(unit, count));
            remaining -= count * unit.getCost();
            freeCells -= count;
            attack += (long) count * unit.getBaseAttack();
            health += (long) count * unit.getHealth();
        }
        return new Plan(batches, budget - remaining, attack, health, replaceable);
    }

    private record Batch(Unit template, int count) {}
    private record Plan(List<Batch> batches, int points, long attack, long health, Unit replaceable) {}

    private static int compareEfficiency(Unit a, Unit b) {
        // Сравниваем дроби без округления и без переполнения int.
        long attackA = (long) a.getBaseAttack() * b.getCost();
        long attackB = (long) b.getBaseAttack() * a.getCost();
        if (attackA != attackB) {
            return Long.compare(attackB, attackA);
        }
        return Long.compare((long) b.getHealth() * a.getCost(), (long) a.getHealth() * b.getCost());
    }

    private static Unit recruit(Unit template, int number, int position) {
        // Оставляем проходы для ближнего боя. Сначала заполняем чётные горизонтали
        // от фронта к тылу, затем нечётные от тыла к фронту.
        int evenRows = (HEIGHT + 1) / 2;
        int oddStart = evenRows * DEPLOYMENT_WIDTH;
        int x, y;
        if (position < oddStart) {
            x = DEPLOYMENT_WIDTH - 1 - position / evenRows;
            y = 2 * (position % evenRows);
        } else {
            x = (position - oddStart) / (HEIGHT / 2);
            y = 2 * ((position - oddStart) % (HEIGHT / 2)) + 1;
        }
        String type = template.getUnitType();
        return new Unit(type + " " + number, type, template.getHealth(), template.getBaseAttack(),
                template.getCost(), template.getAttackType(), copy(template.getAttackBonuses()),
                copy(template.getDefenceBonuses()), x, y);
    }

    private static Map<String, Double> copy(Map<String, Double> bonuses) {
        return bonuses == null ? new HashMap<>() : new HashMap<>(bonuses);
    }
}
