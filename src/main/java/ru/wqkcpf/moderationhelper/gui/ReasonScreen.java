package ru.wqkcpf.moderationhelper.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import ru.wqkcpf.moderationhelper.ModerationHelperClient;
import ru.wqkcpf.moderationhelper.config.ModConfig;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class ReasonScreen extends Screen {
    private final String nick;
    private final String punishment;
    private final String duration;
    private final Path tempScreenshot;
    private TextFieldWidget reasonField;

    public ReasonScreen(String nick, String punishment, String duration, Path tempScreenshot) {
        super(Text.literal("Reason"));
        this.nick = nick;
        this.punishment = punishment;
        this.duration = duration;
        this.tempScreenshot = tempScreenshot;
    }

    @Override
    protected void init() {
        int centerX = width / 2;
        int y = height / 2 - 100;

        reasonField = new TextFieldWidget(textRenderer, centerX - 160, y, 320, 22, Text.literal("reason"));
        reasonField.setMaxLength(120);
        reasonField.setText(suggestFirstReason());
        addDrawableChild(reasonField);
        setInitialFocus(reasonField);

        addDrawableChild(ButtonWidget.builder(Text.literal("Выдать наказание"), button -> punish())
                .dimensions(centerX - 160, y + 32, 320, 24).build());

        List<ModConfig.ReasonOption> reasons = applicableReasons();
        int quickX = centerX - 306;
        int quickY = y + 74;
        int i = 0;
        for (ModConfig.ReasonOption option : reasons) {
            if (i >= 18) break;
            int bx = quickX + (i % 3) * 204;
            int by = quickY + (i / 3) * 24;
            String label = option.code() + " " + shorten(option.description(), 28);
            addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> reasonField.setText(option.code()))
                    .dimensions(bx, by, 196, 20).build());
            i++;
        }
    }

    private String suggestFirstReason() {
        return applicableReasons().stream().findFirst().map(ModConfig.ReasonOption::code).orElse("");
    }

    private List<ModConfig.ReasonOption> applicableReasons() {
        List<ModConfig.ReasonOption> result = new ArrayList<>();
        for (ModConfig.ReasonOption option : ModerationHelperClient.CONFIG.quickReasons) {
            if (option.supports(punishment)) result.add(option);
        }
        return result;
    }

    private String shorten(String text, int max) {
        if (text == null) return "";
        return text.length() <= max ? text : text.substring(0, max - 1) + "…";
    }

    private void punish() {
        String reason = reasonField.getText().trim();
        if (reason.isBlank()) {
            ModerationHelperClient.clientMessage("Причина не может быть пустой.");
            return;
        }

        sendPunishmentCommand(reason);
        ModerationHelperClient.STATS.increment(punishment);
        ModerationHelperClient.RECENT_PLAYERS.add(nick);
        ModerationHelperClient.SCREENSHOTS.finalizeScreenshot(tempScreenshot, nick, punishment, duration, reason);

        // При IPBan запись OBS останавливается автоматически, кроме причины 3.8.
        if (punishment.equalsIgnoreCase("ipban") && !reason.trim().startsWith("3.8")) {
            ModerationHelperClient.OBS.stopRecording();
        }

        client.setScreen(null);
    }

    private void sendPunishmentCommand(String reason) {
        if (client == null || client.getNetworkHandler() == null) return;
        String command;
        if (punishment.equalsIgnoreCase("warn")) {
            command = "warn " + nick + " " + reason;
        } else {
            command = punishment.toLowerCase() + " " + nick + " " + duration + " " + reason;
        }
        client.getNetworkHandler().sendChatCommand(command.trim());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        renderBackground(context, mouseX, mouseY, deltaTicks);
        int panelW = 660;
        int panelH = 315;
        int x = (width - panelW) / 2;
        int y = (height - panelH) / 2;
        ScreenUtil.darkPanel(context, x, y, panelW, panelH);
        ScreenUtil.title(context, client, "Выбор причины", x + 20, y + 16);
        ScreenUtil.muted(context, client, "Кого хочешь наказать: §f" + nick, x + 20, y + 36);
        ScreenUtil.muted(context, client, "Категория: §f" + categoryTitle() + " §7| Время: §f" + (duration.isBlank() ? "без времени" : duration), x + 20, y + 52);
        ScreenUtil.muted(context, client, "Кнопки ниже вставляют код правила. Можно вручную написать свою причину.", x + 20, y + 72);
        super.render(context, mouseX, mouseY, deltaTicks);
    }

    private String categoryTitle() {
        return switch (punishment.toLowerCase()) {
            case "warn" -> "Предупреждение";
            case "mute" -> "Муты";
            case "ban" -> "Баны";
            case "ipban" -> "IP-баны";
            default -> punishment;
        };
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
