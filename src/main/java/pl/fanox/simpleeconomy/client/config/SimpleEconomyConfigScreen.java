package pl.fanox.simpleeconomy.client.config;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import org.jetbrains.annotations.NotNull;
import pl.fanox.simpleeconomy.SimpleEconomy;
import pl.fanox.simpleeconomy.quests.QuestConfigFileLoader;

import java.awt.Desktop;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Wrapper screen shown from the Mods list config button.
 * NeoForge's {@link ConfigurationScreen} is final, so we can't extend it to inject custom buttons.
 */
public class SimpleEconomyConfigScreen extends Screen {
    private static final String KEY_TITLE = "simpleeconomy.configuration.title";
    private static final String KEY_OPEN_QUESTS_FOLDER = "gui.simpleeconomy.config.open_quests_folder";
    private static final String KEY_OPEN_CONFIG_SCREEN = "gui.simpleeconomy.config.open_config_screen";

    private final Screen parent;
    private final ModContainer container;

    public SimpleEconomyConfigScreen(@NotNull ModContainer container, @NotNull Screen parent) {
        super(Component.translatable(KEY_TITLE));
        this.parent = parent;
        this.container = container;
    }

    @Override
    protected void init() {
        int buttonW = 220;
        int buttonH = 20;
        int x = (this.width - buttonW) / 2;
        int y = this.height / 2 - 22;

        addRenderableWidget(Button.builder(Component.translatable(KEY_OPEN_CONFIG_SCREEN), b ->
                this.minecraft.setScreen(new ConfigurationScreen(container, this))
        ).bounds(x, y, buttonW, buttonH).build());

        addRenderableWidget(Button.builder(Component.translatable(KEY_OPEN_QUESTS_FOLDER), b -> openQuestsFolder())
                .bounds(x, y + 26, buttonW, buttonH)
                .build());

        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> this.onClose())
                .bounds(x, y + 52, buttonW, buttonH)
                .build());
    }

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(this.font, this.title, this.width / 2, 20, 0xFFFFFF);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(parent);
        }
    }

    private void openQuestsFolder() {
        Path questsDir = QuestConfigFileLoader.questsDir();
        try {
            Files.createDirectories(questsDir);

            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(questsDir.toFile());
            } else {
                SimpleEconomy.LOGGER.warn("Desktop integration not supported; quest folder is at {}", questsDir);
            }
        } catch (IOException ex) {
            SimpleEconomy.LOGGER.warn("Failed to open quest folder {}", questsDir, ex);
        } catch (Exception ex) {
            SimpleEconomy.LOGGER.warn("Unexpected error opening quest folder {}", questsDir, ex);
        }
    }
}
