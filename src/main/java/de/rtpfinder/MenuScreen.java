package de.rtpfinder;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class MenuScreen extends Screen {
    private EditBox items;
    private EditBox timeout;
    private EditBox regex;

    public MenuScreen() {
        super(Component.literal("RTP Finder"));
    }

    @Override
    protected void init() {
        int x = width / 2 - 120;
        int y = height / 2 - 80;
        items = field(x, y + 10, Config.items);
        timeout = field(x, y + 50, Config.timeout);
        regex = field(x, y + 90, Config.nameRegex);
        addRenderableWidget(Button.builder(Component.literal(Finder.running() ? "Abbrechen" : "Starten"), b -> {
            apply();
            onClose();
            if (Finder.running()) Finder.stop("Abgebrochen.");
            else Finder.start();
        }).bounds(x, y + 125, 240, 20).build());
    }

    private EditBox field(int x, int y, String value) {
        EditBox box = new EditBox(font, x, y, 240, 20, Component.empty());
        box.setMaxLength(500);
        box.setValue(value);
        return addRenderableWidget(box);
    }

    private void apply() {
        Config.items = items.getValue();
        Config.timeout = timeout.getValue();
        Config.nameRegex = regex.getValue();
        Config.save();
    }

    @Override
    public void removed() {
        apply();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int x = width / 2 - 120;
        int y = height / 2 - 80;
        g.drawCenteredString(font, title, width / 2, y - 18, 0xFFFFFFFF);
        g.drawString(font, "Items (mit Komma trennen)", x, y, 0xFFFFFFFF);
        g.drawString(font, "Queue-Timeout in Sekunden", x, y + 40, 0xFFFFFFFF);
        g.drawString(font, "Chat-Regex für Gegnernamen (optional)", x, y + 80, 0xFFFFFFFF);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
