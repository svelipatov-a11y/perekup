package perekup.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import perekup.Net;
import perekup.Perekup;

public class PhoneScreen extends Screen {
    private CompoundTag state;
    private String tab = "shop";
    private int selected = -1;
    private String title0 = "", price0 = "";
    private EditBox name, price;

    PhoneScreen(CompoundTag state) { super(Component.literal("Телефон")); this.state = state; }
    void update(CompoundTag s) { state = s; rebuildWidgets(); }

    private void act(String action, int i) {
        ClientPlayNetworking.send(new Net.Act(action, i, "", 0));
    }
    private void button(String text, int x, int y, int w, Runnable r) {
        addRenderableWidget(Button.builder(Component.literal(text), b -> r.run()).bounds(x, y, w, 20).build());
    }
    private CompoundTag tagOf(int slot) {
        return minecraft.player.getInventory().items.get(slot)
            .getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    @Override protected void init() {
        int x = width / 2 - 150, y = 40;
        String[][] tabs = {{"shop", "Авитка"}, {"stuff", "Вещи"}, {"chat", "Чат"}};
        for (int i = 0; i < 3; i++) {
            String id = tabs[i][0];
            button(tabs[i][1], x + i * 75, y, 72, () -> { tab = id; selected = -1; rebuildWidgets(); });
        }
        button("Пентхаус", x + 228, y, 72, () -> act("penthouse", 0));
        y += 30;
        if (tab.equals("shop")) {
            ListTag deals = state.getList("deals", Tag.TAG_COMPOUND);
            for (int i = 0; i < deals.size(); i++) {
                CompoundTag d = deals.getCompound(i);
                int n = i;
                button(Perekup.NAMES[d.getInt("good")] + " | " + d.getInt("price") + " ₽ | " + d.getString("who"),
                    x, y + i * 22, 300, () -> act("buy", n));
            }
        } else if (tab.equals("stuff")) {
            int row = 0;
            for (int slot = 0; slot < 36 && row < 5; slot++) {
                CompoundTag t = tagOf(slot);
                if (!t.contains("good")) continue;
                int n = slot;
                String mark = t.getBoolean("checked") ? (t.getBoolean("fake") ? " [паль]" : " [ориг]") : "";
                button((selected == n ? "> " : "") + Perekup.NAMES[t.getInt("good")] + mark, x, y + row * 22, 180,
                    () -> { selected = n; rebuildWidgets(); });
                button("Проверить", x + 184, y + row * 22, 62, () -> act("check", n));
                button("Фото", x + 250, y + row * 22, 50, () -> act("photo", n));
                row++;
            }
            if (selected >= 0 && tagOf(selected).contains("good")) {
                name = new EditBox(font, x, y + 120, 180, 20, Component.literal("Название"));
                name.setMaxLength(40);
                name.setValue(title0);
                name.setHint(Component.literal("Название"));
                name.setResponder(v -> title0 = v);
                price = new EditBox(font, x + 184, y + 120, 60, 20, Component.literal("Цена"));
                price.setMaxLength(7);
                price.setValue(price0);
                price.setHint(Component.literal("Цена"));
                price.setResponder(v -> price0 = v);
                addRenderableWidget(name);
                addRenderableWidget(price);
                button("Выставить", x + 248, y + 120, 52, () -> {
                    int value;
                    try { value = Integer.parseInt(price0.trim()); } catch (NumberFormatException e) { value = 0; }
                    ClientPlayNetworking.send(new Net.Act("post", selected, title0, value));
                });
            }
        } else if (state.contains("offer")) {
            button("Продать", x, y + 60, 72, () -> act("sell", 0));
            button("Банк", x + 76, y + 60, 72, () -> act("bank", 0));
            button("Торг +10%", x + 152, y + 60, 72, () -> act("haggle", 0));
            button("Отказать", x + 228, y + 60, 72, () -> act("no", 0));
        }
    }

    @Override public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int x = width / 2 - 150;
        g.drawString(font, "Баланс: " + state.getInt("money") + " ₽   Объявлений: "
            + state.getList("lots", Tag.TAG_COMPOUND).size(), x, 25, 0xFFFFFF);
        g.drawString(font, state.getString("note"), x, 215, 0xFFFF55);
        if (tab.equals("chat")) {
            if (!state.contains("offer")) g.drawString(font, "Пока никто не пишет", x, 80, 0xAAAAAA);
            else {
                CompoundTag o = state.getCompound("offer");
                g.drawString(font, o.getString("who") + " по лоту «" + o.getString("title") + "»", x, 80, 0xFFFFFF);
                g.drawString(font, "Заберу за " + o.getInt("price") + " ₽" + (o.getBoolean("scam") ? ", скрин перевода скинул!" : ""), x, 95, 0xFFFFFF);
            }
        }
    }
    @Override public boolean isPauseScreen() { return false; }
}
