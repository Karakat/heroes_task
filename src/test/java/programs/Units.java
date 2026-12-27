package programs;

import com.battle.heroes.army.Unit;

import java.util.HashMap;

final class Units {
    private Units() {}

    static Unit at(int x, int y) {
        return new Unit("Knight 1", "Knight", 30, 5, 50, "Close combat",
                new HashMap<>(), new HashMap<>(), x, y);
    }

    static Unit template(String type, int health, int attack, int cost) {
        String mode = type.equals("Archer") ? "Ranged combat" : "Close combat";
        return new Unit(type, type, health, attack, cost, mode, new HashMap<>(), new HashMap<>(), 0, 0);
    }
}
