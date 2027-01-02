package hornsmod;

import java.util.Map;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class CosmeticScreen extends Screen {
    private static final Map<String, String> NAMES = Map.ofEntries(
            Map.entry("horns", "Рога"),
            Map.entry("crown", "Корона"),
            Map.entry("hat", "Чёрная шляпа"),
            Map.entry("feathers", "Венец с перьями"),
            Map.entry("pumpkin", "Тыква"),
            Map.entry("fire", "Огонь"),
            Map.entry("bluefire", "Бирюзовый огонь"),
            Map.entry("hood", "Белый капюшон"),
            Map.entry("wings", "Чёрные крылышки"),
            Map.entry("headless", "Без головы"),
            Map.entry("noleg", "Без ноги"));
    private final Screen parent;

    public CosmeticScreen(Screen parent) {
        super(Text.literal("Косметика"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int i = 0;
        for (String id : Config.ALL) {
            int x = width / 2 - 155 + (i % 2) * 160;
            int y = 40 + (i / 2) * 24;
            Text label = Text.literal(NAMES.get(id) + (Config.is(id) ? ": §aвкл" : ": §7выкл"));
            addDrawableChild(ButtonWidget.builder(label, b -> {
                Config.toggle(id);
                clearAndInit(); // обновить все подписи: головные уборы выключают друг друга
            }).dimensions(x, y, 150, 20).build());
            i++;
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Готово"), b -> close())
                .dimensions(width / 2 - 75, 170, 150, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 18, 0xFFFFFFFF);
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }
}
