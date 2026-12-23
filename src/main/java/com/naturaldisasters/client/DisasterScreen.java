package com.naturaldisasters.client;

import com.naturaldisasters.core.DisasterType;
import com.naturaldisasters.net.Net;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class DisasterScreen extends Screen {
    private static String selected = "tornado";
    private static int power = 3;

    public DisasterScreen() {
        super(Component.translatable("naturaldisasters.menu.title"));
    }

    @Override
    protected void init() {
        int left = width / 2 - 154, top = Math.max(30, height / 2 - 85);
        int i = 0;
        for (String id : DisasterType.ALL.keySet()) {
            addRenderableWidget(Button.builder(label(id), b -> {
                selected = id;
                rebuildWidgets();
            }).bounds(left + (i % 3) * 104, top + (i / 3) * 22, 100, 20).build());
            i++;
        }
        int y = top + ((i + 2) / 3) * 22 + 8;
        addRenderableWidget(new AbstractSliderButton(left, y, 308, 20, Component.empty(), (power - 1) / 9.0) {
            {
                updateMessage();
            }

            @Override
            protected void updateMessage() {
                setMessage(Component.translatable("naturaldisasters.menu.power", power));
            }

            @Override
            protected void applyValue() {
                power = 1 + (int) Math.round(value * 9);
            }
        });
        y += 28;
        action("naturaldisasters.menu.spawn", 0, left, y);
        action("naturaldisasters.menu.stop", 1, left + 104, y);
        action("naturaldisasters.menu.stopall", 2, left + 208, y);
    }

    private static Component label(String id) {
        Component name = Component.translatable("naturaldisasters.type." + id);
        return id.equals(selected) ? Component.literal("> ").append(name).append(" <") : name;
    }

    private void action(String key, int action, int x, int y) {
        addRenderableWidget(Button.builder(Component.translatable(key), b -> {
            ClientPlayNetworking.send(new Net.Action(action, selected, power));
            onClose();
        }).bounds(x, y, 100, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, title, width / 2, Math.max(30, height / 2 - 85) - 16, 0xFFFFFF);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
