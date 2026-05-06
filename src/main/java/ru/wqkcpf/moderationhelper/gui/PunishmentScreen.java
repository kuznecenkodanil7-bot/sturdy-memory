package ru.wqkcpf.moderationhelper.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import ru.wqkcpf.moderationhelper.ModerationHelperClient;

import java.nio.file.Path;

public class PunishmentScreen extends Screen {
    private final String nick;
    private final Path tempScreenshot;

    public PunishmentScreen(String nick, Path tempScreenshot) {
        super(Text.literal("Moderation Helper GUI"));
        this.nick = nick;
        this.tempScreenshot = tempScreenshot;
    }

    @Override
    protected void init() {
        int panelW = 560;
        int panelH = 330;
        int x = (width - panelW) / 2;
        int y = (height - panelH) / 2;

        int buttonW = 150;
        int buttonH = 23;

        // Основные категории наказаний. Причины внутри каждой категории фильтруются отдельно.
        addDrawableChild(ButtonWidget.builder(Text.literal("Warn / Предупреждение"), button -> openReasonWithoutDuration("warn"))
                .dimensions(x + 25, y + 105, buttonW, buttonH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Mute / Муты"), button -> client.setScreen(new DurationScreen(nick, "mute", tempScreenshot)))
                .dimensions(x + 25, y + 151, buttonW, buttonH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Ban / Баны"), button -> client.setScreen(new DurationScreen(nick, "ban", tempScreenshot)))
                .dimensions(x + 200, y + 151, buttonW, buttonH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("IPBan / IP-баны"), button -> client.setScreen(new DurationScreen(nick, "ipban", tempScreenshot)))
                .dimensions(x + 375, y + 151, buttonW, buttonH).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Вызвать на проверку: /check " + nick), button -> callCheck())
                .dimensions(x + 25, y + 196, 500, 24).build());

        int recentX = x + 25;
        int recentY = y + 260;
        int row = 0;
        for (String recent : ModerationHelperClient.RECENT_PLAYERS.getPlayers()) {
            if (row >= 10) break;
            int bx = recentX + (row % 5) * 104;
            int by = recentY + (row / 5) * 23;
            addDrawableChild(ButtonWidget.builder(Text.literal(recent), button -> {
                MinecraftClient.getInstance().keyboard.setClipboard(recent);
                client.setScreen(new PunishmentScreen(recent, null));
            }).dimensions(bx, by, 96, 20).build());
            row++;
        }
    }

    private void openReasonWithoutDuration(String punishment) {
        client.setScreen(new ReasonScreen(nick, punishment, "", tempScreenshot));
    }

    private void callCheck() {
        ModerationHelperClient.RECENT_PLAYERS.add(nick);
        sendCommand(ModerationHelperClient.CONFIG.checkCommandTemplate.replace("{nick}", nick));
        sendCommand(ModerationHelperClient.CONFIG.checkTellTemplate.replace("{nick}", nick));
        ModerationHelperClient.OBS.startRecording();
        ModerationHelperClient.clientMessage("Игрок " + nick + " вызван на проверку. OBS-запись запущена, если интеграция доступна.");
    }

    private void sendCommand(String command) {
        if (client == null || client.getNetworkHandler() == null || command == null || command.isBlank()) return;
        String normalized = command.startsWith("/") ? command.substring(1) : command;
        client.getNetworkHandler().sendChatCommand(normalized);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        renderBackground(context, mouseX, mouseY, deltaTicks);
        int panelW = 560;
        int panelH = 330;
        int x = (width - panelW) / 2;
        int y = (height - panelH) / 2;
        ScreenUtil.darkPanel(context, x, y, panelW, panelH);

        ScreenUtil.title(context, client, "Moderation Helper GUI", x + 20, y + 15);
        ScreenUtil.title(context, client, "Кого хочешь наказать: §f" + nick, x + 20, y + 36);
        ScreenUtil.muted(context, client, "Скрин: " + (tempScreenshot == null ? "не создан" : "temp/" + tempScreenshot.getFileName()), x + 20, y + 55);

        ScreenUtil.muted(context, client, "Предупреждение", x + 25, y + 88);
        ScreenUtil.muted(context, client, "Категории наказаний", x + 25, y + 134);
        ScreenUtil.muted(context, client, "Проверка читов", x + 25, y + 180);

        int statsX = x + 390;
        ScreenUtil.title(context, client, "Сессия", statsX, y + 18);
        ScreenUtil.statLine(context, client, "warn", ModerationHelperClient.STATS.get("warn"), statsX, y + 42);
        ScreenUtil.statLine(context, client, "mute", ModerationHelperClient.STATS.get("mute"), statsX, y + 58);
        ScreenUtil.statLine(context, client, "ban", ModerationHelperClient.STATS.get("ban"), statsX, y + 74);
        ScreenUtil.statLine(context, client, "ipban", ModerationHelperClient.STATS.get("ipban"), statsX, y + 90);

        ScreenUtil.title(context, client, "Недавние игроки", x + 25, y + 232);
        ScreenUtil.muted(context, client, "Клик по нику копирует его и открывает меню без скрина.", x + 25, y + 247);
        super.render(context, mouseX, mouseY, deltaTicks);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
