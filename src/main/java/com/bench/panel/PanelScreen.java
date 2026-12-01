package com.bench.panel;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class PanelScreen extends Screen {
    public PanelScreen() {
        super(Component.literal("Панель"));
    }

    private static Component label(String name, boolean on) {
        return Component.literal(name + ": " + (on ? "ВКЛ" : "ВЫКЛ"));
    }

    private void addToggle(int x, int y, String name, BooleanSupplier get, Consumer<Boolean> set) {
        addRenderableWidget(Button.builder(label(name, get.getAsBoolean()), b -> {
            set.accept(!get.getAsBoolean());
            b.setMessage(label(name, get.getAsBoolean()));
        }).bounds(x, y, 160, 20).build());
    }

    @Override
    protected void init() {
        int x = this.width / 2 - 80;
        int y = 30;
        int step = 24;
        addToggle(x, y, "Полёт", () -> Modules.fly, v -> Modules.fly = v); y += step;
        addToggle(x, y, "Скорость", () -> Modules.speed, v -> Modules.speed = v); y += step;
        addToggle(x, y, "Без урона от падения", () -> Modules.noFall, v -> Modules.noFall = v); y += step;
        addToggle(x, y, "Яркий мир", () -> Modules.fullbright, v -> Modules.fullbright = v); y += step;
        addToggle(x, y, "ESP игроков", () -> Modules.esp, v -> Modules.esp = v); y += step;
        addToggle(x, y, "Авто-тотем", () -> Modules.autoTotem, v -> Modules.autoTotem = v); y += step;
        addToggle(x, y, "Авто-еда", () -> Modules.autoEat, v -> Modules.autoEat = v); y += step;
        addToggle(x, y, "Нюкер (копать всё)", () -> Modules.nuker, v -> Modules.nuker = v); y += step;
        addRenderableWidget(Button.builder(Component.literal("Сбросить всё"), b -> {
            Modules.reset();
            this.minecraft.setScreenAndShow(new PanelScreen());
        }).bounds(x, y + 10, 160, 20).build());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
