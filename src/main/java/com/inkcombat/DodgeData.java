package com.inkcombat;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class DodgeData {
    public int iframesTicks = 0;      // Окно неуязвимости (в тиках, 20 тиков = 1 сек)
    public int cooldownTicks = 0;     // Кулдаун кнопки уклонения
    public int dodgeCombo = 0;        // Счетчик успешных уворотов (0..3)
    public int comboResetTicks = 0;   // Таймер сброса комбо, если долго не уворачивался

    private static final Map<UUID, DodgeData> DATA_MAP = new HashMap<>();

    public static DodgeData get(UUID uuid) {
        return DATA_MAP.computeIfAbsent(uuid, k -> new DodgeData());
    }

    public static void remove(UUID uuid) {
        DATA_MAP.remove(uuid);
    }
}

