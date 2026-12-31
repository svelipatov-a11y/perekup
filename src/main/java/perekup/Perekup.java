package perekup;

import java.util.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;

public class Perekup implements ModInitializer {
    public static final String[] IDS = {"sneakers", "hoodie", "headphones", "watch", "console", "smartphone", "laptop"};
    public static final String[] NAMES = {"Кроссы Naik", "Худи Abibas", "Наушники Soni", "Часы Casya",
        "Приставка Soni PS", "Айфон Aple", "Ноутбук Samsunk"};
    public static final int[] PRICES = {4000, 3000, 12000, 9000, 30000, 70000, 110000};
    static final String[] PEOPLE = {"Артур", "Диман", "Кристина", "Вован", "Олег Петрович", "Алина"};
    public static final int PENTHOUSE = 1_500_000;
    static final Item[] GOODS = new Item[7];
    static final Random RND = new Random();
    static int ticks;

    static Item reg(String name, Item item) {
        return Registry.register(BuiltInRegistries.ITEM, ResourceLocation.fromNamespaceAndPath("perekup", name), item);
    }
    static class Phone extends Item {
        Phone() { super(new Item.Properties().stacksTo(1)); }
        @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            if (player instanceof ServerPlayer p) send(p, true, "");
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
        }
    }

    @Override public void onInitialize() {
        Item phone = reg("phone", new Phone());
        for (int i = 0; i < IDS.length; i++) GOODS[i] = reg(IDS[i], new Item(new Item.Properties().stacksTo(1)));
        PayloadTypeRegistry.playS2C().register(Net.State.TYPE, Net.State.CODEC);
        PayloadTypeRegistry.playC2S().register(Net.Act.TYPE, Net.Act.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Net.Act.TYPE, (a, ctx) -> handle(ctx.player(), a));
        CommandRegistrationCallback.EVENT.register((d, access, env) -> {
            d.register(Commands.literal("phone").executes(c -> {
                c.getSource().getPlayerOrException().getInventory().add(new ItemStack(phone));
                return 1;
            }));
            d.register(Commands.literal("city").requires(s -> s.hasPermission(2)).executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                City.build(p.serverLevel(), p.blockPosition(), Data.get(p));
                return 1;
            }));
        });
        ServerTickEvents.END_SERVER_TICK.register(Perekup::tick);
    }

    static void send(ServerPlayer p, boolean open, String note) {
        CompoundTag me = Data.get(p).player(p);
        ListTag deals = me.getList("deals", Tag.TAG_COMPOUND);
        int money = me.getInt("money");
        int max = money < 15000 ? 2 : money < 60000 ? 5 : IDS.length;
        while (deals.size() < 5) {
            CompoundTag d = new CompoundTag();
            int g = RND.nextInt(max);
            boolean fake = RND.nextInt(100) < 18;
            double k = fake ? 0.35 + RND.nextDouble() * 0.25 : 0.6 + RND.nextDouble() * 0.35;
            d.putInt("good", g);
            d.putBoolean("fake", fake);
            d.putInt("price", (int) (PRICES[g] * k / 100) * 100);
            d.putString("who", PEOPLE[RND.nextInt(PEOPLE.length)]);
            deals.add(d);
        }
        me.put("deals", deals);
        CompoundTag out = me.copy();
        out.putBoolean("open", open);
        out.putString("note", note);
        ServerPlayNetworking.send(p, new Net.State(out));
    }

    static void describe(ItemStack s, CompoundTag t) {
        s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        int g = t.getInt("good");
        s.set(DataComponents.CUSTOM_NAME, Component.literal(NAMES[g]));
        s.set(DataComponents.LORE, new ItemLore(List.of(
            Component.literal(t.getBoolean("checked") ? (t.getBoolean("fake") ? "ПАЛЬ!" : "Оригинал") : "Не проверен"),
            Component.literal(t.getBoolean("photo") ? "Сфоткан" : "Нет фото"))));
    }

    static void handle(ServerPlayer p, Net.Act a) {
        Data data = Data.get(p);
        CompoundTag me = data.player(p);
        int money = me.getInt("money");
        int i = a.index();
        String note = "";
        switch (a.action()) {
            case "buy" -> {
                ListTag deals = me.getList("deals", Tag.TAG_COMPOUND);
                if (i < 0 || i >= deals.size()) break;
                CompoundTag d = deals.getCompound(i);
                if (money < d.getInt("price")) { note = "Не хватает денег"; break; }
                if (p.getInventory().getFreeSlot() < 0) { note = "Инвентарь полон"; break; }
                CompoundTag t = new CompoundTag();
                t.putInt("good", d.getInt("good"));
                t.putBoolean("fake", d.getBoolean("fake"));
                ItemStack s = new ItemStack(GOODS[d.getInt("good")]);
                describe(s, t);
                p.getInventory().add(s);
                me.putInt("money", money - d.getInt("price"));
                deals.remove(i);
                note = "Куплено. Проверь вещь в разделе «Вещи»";
            }
            case "check", "photo", "post" -> {
                if (i < 0 || i >= p.getInventory().items.size()) break;
                ItemStack s = p.getInventory().items.get(i);
                CompoundTag t = s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
                if (!t.contains("good")) break;
                if (a.action().equals("check")) { t.putBoolean("checked", true); describe(s, t); }
                else if (a.action().equals("photo")) { t.putBoolean("photo", true); describe(s, t); note = "Щёлк! Фото готово"; }
                else {
                    String title = a.text().trim();
                    if (!t.getBoolean("photo")) { note = "Сначала сфоткай"; break; }
                    if (title.isEmpty() || title.length() > 40 || a.price() <= 0 || a.price() > 1_000_000) { note = "Впиши название и цену до 1 000 000"; break; }
                    ListTag lots = me.getList("lots", Tag.TAG_COMPOUND);
                    if (lots.size() >= 10) { note = "Максимум 10 объявлений"; break; }
                    t.putString("title", title);
                    t.putInt("price", a.price());
                    lots.add(t);
                    me.put("lots", lots);
                    s.shrink(1);
                    note = "Опубликовано. Жди сообщений";
                }
            }
            case "bank" -> {
                if (!me.contains("offer")) break;
                CompoundTag o = me.getCompound("offer");
                note = o.getBoolean("scam") ? "Денег нет, скрин фейковый!" : "Покупатель нормальный";
            }
            case "haggle" -> {
                if (!me.contains("offer")) break;
                CompoundTag o = me.getCompound("offer");
                if (!o.getBoolean("haggled") && RND.nextBoolean()) {
                    o.putInt("price", o.getInt("price") * 11 / 10);
                    o.putBoolean("haggled", true);
                    note = "Ладно, договорились";
                } else { me.remove("offer"); note = "Покупатель обиделся и пропал"; }
            }
            case "no" -> me.remove("offer");
            case "sell" -> {
                if (!me.contains("offer")) break;
                if (data.root.contains("meet")) {
                    BlockPos spot = BlockPos.of(data.root.getLong("meet"));
                    if (p.level().dimension() != Level.OVERWORLD || !p.blockPosition().closerThan(spot, 8)) {
                        note = "Иди на рынок к золотому блоку: " + spot.getX() + " " + spot.getZ();
                        break;
                    }
                }
                CompoundTag o = me.getCompound("offer");
                ListTag lots = me.getList("lots", Tag.TAG_COMPOUND);
                int n = o.getInt("lot");
                if (n < 0 || n >= lots.size()) { me.remove("offer"); break; }
                lots.remove(n);
                if (o.getBoolean("scam")) note = "Тебя кинули: товар ушёл, денег нет";
                else { me.putInt("money", money + o.getInt("price")); note = "Продано: +" + o.getInt("price") + " ₽"; }
                me.remove("offer");
            }
            case "penthouse" -> {
                if (money < PENTHOUSE) { note = "Копи дальше: нужно " + PENTHOUSE + " ₽"; break; }
                if (!data.root.contains("home") || p.level().dimension() != Level.OVERWORLD) { note = "Нужен город (/city) в обычном мире"; break; }
                me.putInt("money", money - PENTHOUSE);
                BlockPos h = BlockPos.of(data.root.getLong("home"));
                p.teleportTo(p.serverLevel(), h.getX() + 0.5, h.getY(), h.getZ() + 0.5, 0, 0);
                p.server.getPlayerList().broadcastSystemMessage(Component.literal(p.getScoreboardName() + " купил пентхаус!"), false);
            }
        }
        data.setDirty();
        send(p, false, note);
    }

    static void tick(MinecraftServer server) {
        if (++ticks % 600 != 0) return; // раз в 30 секунд
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            CompoundTag me = Data.get(p).player(p);
            ListTag lots = me.getList("lots", Tag.TAG_COMPOUND);
            if (lots.isEmpty() || me.contains("offer")) continue;
            int n = RND.nextInt(lots.size());
            CompoundTag lot = lots.getCompound(n);
            int price = lot.getInt("price");
            if (price > PRICES[lot.getInt("good")] * 14 / 10) continue; // слишком дорого
            CompoundTag o = new CompoundTag();
            String who = PEOPLE[RND.nextInt(PEOPLE.length)];
            int bid = price * (60 + RND.nextInt(41)) / 100;
            if (lot.getBoolean("fake")) bid /= 2;
            o.putInt("lot", n);
            o.putString("who", who);
            o.putString("title", lot.getString("title"));
            o.putInt("price", bid);
            o.putBoolean("scam", RND.nextInt(100) < 15);
            me.put("offer", o);
            p.sendSystemMessage(Component.literal("[Авитка] " + who + " написал по «" + lot.getString("title") + "»"));
        }
    }
}
