package ru.wqkcpf.moderationhelper.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import ru.wqkcpf.moderationhelper.ModerationHelperClient;
import ru.wqkcpf.moderationhelper.config.ModConfig;

import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Pattern;

public class DurationScreen extends Screen {
    private static final Pattern DURATION = Pattern.compile("^(perm|forever|\\d+[dh])$", Pattern.CASE_INSENSITIVE);

    private final String nick;
    private final String punishment;
    private final Path tempScreenshot;
    private TextFieldWidget durationField;

    public DurationScreen(String nick, String punishment, Path tempScreenshot) {
        super(Text.literal("Duration"));
        this.nick = nick;
        this.punishment = punishment;
        this.tempScreenshot = tempScreenshot;
    }

    @Override
    protected void init() {
        int centerX = width / 2;
        int y = height / 2 - 60;

        durationField = new TextFieldWidget(textRenderer, centerX - 90, y, 180, 22, Text.literal("duration"));
        durationField.setMaxLength(20);
        durationField.setText(suggestFirstDuration());
        addDrawableChild(durationField);
        setInitialFocus(durationField);

        addDrawableChild(ButtonWidget.builder(Text.literal("Далее: выбрать причину"), button -> next())
                .dimensions(centerX - 110, y + 34, 220, 22).build());

        int quickX = centerX - 185;
        int quickY = y + 78;
        int i = 0;
        for (String duration : collectSuggestedDurations()) {
            if (i >= 16) break;
            int bx = quickX + (i % 4) * 94;
            int by = quickY + (i / 4) * 24;
            addDrawableChild(ButtonWidget.builder(Text.literal(duration), b -> durationField.setText(duration))
                    .dimensions(bx, by, 84, 20).build());
            i++;
        }
    }

    private Set<String> collectSuggestedDurations() {
        Set<String> set = new LinkedHashSet<>();
        for (ModConfig.ReasonOption option : ModerationHelperClient.CONFIG.quickReasons) {
            if (!option.supports(punishment) || option.durationSuggestions() == null) continue;
            for (String duration : option.durationSuggestions()) {
                if (duration != null && !duration.isBlank()) {
                    set.add(duration.trim());
                }
            }
        }
        if (set.isEmpty()) {
            set.add("1h");
            set.add("12h");
            set.add("1d");
            set.add("7d");
            set.add("30d");
            set.add("perm");
        }
        return set;
    }

    private String suggestFirstDuration() {
        return collectSuggestedDurations().stream().findFirst().orElse("1h");
    }

    private void next() {
        String duration = durationField.getText().trim().toLowerCase();
        if (!DURATION.matcher(duration).matches()) {
            ModerationHelperClient.clientMessage("Неверное время. Пример: 12h, 7d, 30d или perm.");
            return;
        }
        client.setScreen(new ReasonScreen(nick, punishment, duration, tempScreenshot));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        renderBackground(context, mouseX, mouseY, deltaTicks);
        int panelW = 460;
        int panelH = 230;
        int x = (width - panelW) / 2;
        int y = (height - panelH) / 2;
        ScreenUtil.darkPanel(context, x, y, panelW, panelH);
        ScreenUtil.title(context, client, "Выбор времени", x + 20, y + 18);
        ScreenUtil.muted(context, client, "Кого хочешь наказать: §f" + nick + " §7| Категория: §f" + categoryTitle(), x + 20, y + 38);
        ScreenUtil.muted(context, client, "Формат: 7d — дни, 12h — часы, perm — навсегда", x + 20, y + 58);
        ScreenUtil.muted(context, client, "Быстрые варианты для выбранной категории:", x + 20, y + 118);
        super.render(context, mouseX, mouseY, deltaTicks);
    }

    private String categoryTitle() {
        return switch (punishment.toLowerCase()) {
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
