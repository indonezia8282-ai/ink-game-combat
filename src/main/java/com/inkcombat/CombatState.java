package com.inkcombat;

public enum CombatState {
    IDLE,           // Боевая стойка наготове
    WINDUP_SLASH,   // Хлесткий замах и удар ножом (8 тиков)
    DODGE,          // Быстрый додж с уходом с линии удара (12 тиков)
    KNOCKDOWN,      // Падение на землю и лежание (50 тиков)
    GETUP,          // Подъем обратно в стойку (12 тиков)
    STUN_COOLDOWN   // Откат после промаха/оглушения
}