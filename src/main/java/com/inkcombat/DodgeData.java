package com.inkcombat;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class DodgeData {
    public int iframesTicks = 0;
    public int cooldownTicks = 0;
    public int dashCooldownTicks = 0;
    public int dodgeCombo = 0;
    public int comboResetTicks = 0;

    public int qteTicks = 0;
    public int qteMaxTicks = 0;
    public UUID qteOpponent = null;
    public int stunTicks = 0;

    // Отложенный пинок для синхронизации с анимацией
    public int pendingKickTicks = 0;
    public UUID pendingKickTarget = null;
    public float pendingKickPower = 0f;

    private static final Map<UUID, DodgeData> DATA_MAP = new HashMap<>();

    public static DodgeData get(UUID uuid) {
        return DATA_MAP.computeIfAbsent(uuid, k -> new DodgeData());
    }

    public static void remove(UUID uuid) {
        DATA_MAP.remove(uuid);
    }
}
