package dev.pvphud.client;

import dev.pvphud.net.AppleCountsPayload;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.EntityHitResult;

/** Visual-only: no attack, aim, movement or C2S packets. */
public final class PvPHudClient implements ClientModInitializer {
    private static final Identifier MARKER = Identifier.of("pvphud", "textures/gui/target_marker.png");
    private static final EquipmentSlot[] ARMOR = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static final long DATA_TTL_NS = 3_500_000_000L;
    private static final int PANEL_WIDTH = 180;
    private static final ItemStack GOLDEN = new ItemStack(Items.GOLDEN_APPLE);
    private static final ItemStack ENCHANTED = new ItemStack(Items.ENCHANTED_GOLDEN_APPLE);

    private record Counts(int golden, int enchanted, long receivedAt) {}
    private final Map<UUID, Counts> received = new HashMap<>();
    private ClientSettings cfg;
    private PlayerEntity target;
    private Object lastWorld;
    private long previousFrame;
    private float alpha;
    private boolean resizing, dragging, mouseWasDown;
    private CombatTimers timers;
    private PersonalHud personal;
    private int panelX, panelY, panelW, panelH, grabX, grabY;
    private static final ItemStack[] PREVIEW = {new ItemStack(Items.NETHERITE_HELMET), new ItemStack(Items.NETHERITE_CHESTPLATE), new ItemStack(Items.NETHERITE_LEGGINGS), new ItemStack(Items.NETHERITE_BOOTS)};

    @Override public void onInitializeClient() {
        cfg = ClientSettings.load();
        VanillaLayout.settings = cfg;
        registerControls();
        net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback.EVENT.register((dispatcher, registry) -> {
            var root = net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("addmod");
            for(String action:new String[]{"on","off"}) root.then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal(action).executes(c->{cfg.revealInvisible=action.equals("on");cfg.save();c.getSource().sendFeedback(net.minecraft.text.Text.literal("AddMod: "+action));return 1;}));
            dispatcher.register(root);
        });
        timers = new CombatTimers(cfg);
        personal = new PersonalHud(cfg);
        net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback.EVENT.register((dispatcher, registry) -> dispatcher.register(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("pvphud").then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("scale").then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument("value", com.mojang.brigadier.arguments.FloatArgumentType.floatArg(0.35f, 2f)).executes(c -> { cfg.scale = com.mojang.brigadier.arguments.FloatArgumentType.getFloat(c, "value"); cfg.save(); c.getSource().sendFeedback(net.minecraft.text.Text.literal("PvPHud scale: " + cfg.scale)); return 1; })))));
        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof net.minecraft.client.gui.screen.ChatScreen)) return;
            net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.afterRender(screen).register((scr, ctx, mx, my, tick) -> {
                if (!cfg.enabled) return;
                int x = Math.max(4, width / 2 - 75), y = Math.max(4, height - 58);
                boolean down = org.lwjgl.glfw.GLFW.glfwGetMouseButton(client.getWindow().getHandle(), 0) == org.lwjgl.glfw.GLFW.GLFW_PRESS;
                if (VanillaLayout.edit(ctx, client, mx, my, down)) return;
                if (down && !mouseWasDown) {
                    resizing = mx >= x && mx <= x + 150 && my >= y && my <= y + 12;
                    dragging = !resizing && mx >= panelX && mx < panelX + panelW && my >= panelY && my < panelY + panelH;
                    grabX = mx - panelX; grabY = my - panelY;
                }
                if (down && resizing) {
                    resizing = true;
                    cfg.scale = bound(.35f + (mx - x) / 150f * 1.65f, .35f, 2f);
                }
                if (down && dragging) {
                    int px = Math.max(4, Math.min(width - panelW - 4, mx - grabX));
                    int py = Math.max(4, Math.min(height - panelH - 4, my - grabY));
                    cfg.offsetX = px - width / 2;
                    cfg.offsetY = py - height / 2;
                }
                if (!down && (resizing || dragging)) { resizing = false; dragging = false; cfg.save(); }
                mouseWasDown = down;
                render(ctx, true);
                timers.render(ctx, client, true, mx, my, down);
                personal.render(ctx, client, true, mx, my, down);
                ctx.fill(x-3,y-14,x+153,y+15,0xED101820);
                ctx.drawText(client.textRenderer, "PvPHud: " + Math.round(cfg.scale*100) + "%", x,y-11,0xFFFFFFFF,true);
                ctx.fill(x,y+4,x+150,y+8,0xFF526477);
                int knob = x + Math.round((cfg.scale-.35f)/1.65f*150);
                ctx.fill(knob-3,y,knob+3,y+12,0xFF54E2D4);
            });
            net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.remove(screen).register(scr -> { resizing = false; dragging = false; mouseWasDown = false; VanillaLayout.finish(); timers.finish(); personal.finish(); cfg.save(); });
        });
        ClientPlayNetworking.registerGlobalReceiver(AppleCountsPayload.ID, (payload, context) ->
            context.client().execute(() -> {
                if (context.client().world != null) {
                    received.put(payload.playerId(), new Counts(
                        Math.max(0, payload.golden()), Math.max(0, payload.enchanted()),
                        System.nanoTime()));
                }
            })
        );
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            received.clear();
            target = null;
            lastWorld = null;
            alpha = 0;
        });
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
            Identifier.of("pvphud", "target_hud"), (context, tick) -> { render(context, false); timers.render(context, MinecraftClient.getInstance(), false, 0, 0, false); personal.render(context, MinecraftClient.getInstance(), false, 0, 0, false); BowPreview.render(context, MinecraftClient.getInstance(), cfg); });
    }

    private void registerControls() {
        net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback.EVENT.register((dispatcher, registry) -> {
            var root = net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("pvphud");
            for (String action : new String[]{"on","off","toggle","reset"}) {
                root.then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal(action).executes(c -> {
                    if (action.equals("reset")) cfg.resetLayout();
                    else cfg.enabled = action.equals("on") || (action.equals("toggle") && !cfg.enabled);
                    cfg.save();
                    c.getSource().sendFeedback(net.minecraft.text.Text.literal("PvPHud: " + (action.equals("reset") ? "layout reset" : cfg.enabled ? "ON" : "OFF")));
                    return 1;
                }));
            }
            dispatcher.register(root);
            dispatcher.register(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("pvpjud").redirect(dispatcher.getRoot().getChild("pvphud")));
        });
    }

    private static float bound(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }
    private static int rgba(int rgb, float alpha) {
        return (Math.round(bound(alpha, 0, 1) * 255) << 24) | (rgb & 0xFFFFFF);
    }
    private void label(DrawContext ctx, MinecraftClient mc, String text, int x, int y, int rgb) {
        ctx.drawText(mc.textRenderer, text, x, y, rgba(rgb, alpha), true);
    }

    private void render(DrawContext ctx, boolean preview) {
        MinecraftClient mc = MinecraftClient.getInstance();
        long now = System.nanoTime();
        float elapsed = previousFrame == 0 ? 0 : bound((now - previousFrame) / 1e9f, 0, .1f);
        previousFrame = now;
        if (!cfg.enabled || mc.world == null || mc.player == null || (!preview && mc.currentScreen != null) || mc.options.hudHidden) {
            target = null;
            alpha = 0;
            return;
        }
        if (lastWorld != mc.world) {
            lastWorld = mc.world;
            received.clear();
            target = null;
            alpha = 0;
        }
        PlayerEntity hovered = mc.crosshairTarget instanceof EntityHitResult hit
            && hit.getEntity() instanceof PlayerEntity player
            && player != mc.player && player.isAlive() && !player.isInvisibleTo(mc.player)
            ? player : null;
        if (hovered != null && target != hovered) {
            target = hovered;
            alpha = 0;
        }
        if (!preview && (target == null || target.isRemoved() || !target.isAlive() || target.isInvisibleTo(mc.player))) {
            target = null;
            alpha = 0;
            return;
        }
        alpha = preview ? 1f : bound(alpha + elapsed * (hovered == null ? -5.5f : 8.0f), 0, 1);
        if (alpha <= .02f) {
            if (hovered == null) target = null;
            return;
        }
        Counts data = preview ? null : received.get(target.getUuid());
        boolean trusted = data != null && now - data.receivedAt() < DATA_TTL_NS;
        boolean apples = cfg.showApples && (trusted || cfg.showUnknownApples);
        int height = 28 + (cfg.showArmor ? 44 : 0) + (cfg.showHands ? 38 : 0) + (apples ? 30 : 0);
        int sw = mc.getWindow().getScaledWidth();
        int sh = mc.getWindow().getScaledHeight();
        int centerX = sw / 2;
        int centerY = sh / 2;
        float scale = Math.min(cfg.scale, Math.min((sw - 8f) / PANEL_WIDTH, (sh - 8f) / height));
        if (scale < .3f) return;
        int pw = (int) Math.ceil(PANEL_WIDTH * scale);
        int ph = (int) Math.ceil(height * scale);
        int x = Math.max(4, Math.min(sw - pw - 4, centerX + cfg.offsetX));
        int y = Math.max(4, Math.min(sh - ph - 4, centerY + cfg.offsetY));
        if (preview) { panelX = x; panelY = y; panelW = pw; panelH = ph; }
        var mat = ctx.getMatrices();
        mat.pushMatrix();
        mat.translate(x, y);
        mat.scale(scale, scale);
        try {
            float opacity = alpha * cfg.opacity;
            ctx.fillGradient(0, 0, PANEL_WIDTH, height,
                rgba(0x0C1420, opacity), rgba(0x182535, opacity));
            ctx.fill(0, 1, 2, height - 1, rgba(0x54E2D4, alpha));
            ctx.fill(3, 0, PANEL_WIDTH - 3, 1, rgba(0x54E2D4, alpha * .5f));
            ctx.drawTexture(RenderPipelines.GUI_TEXTURED, MARKER,
                7, 5, 0, 0, 16, 16, 16, 16, rgba(0xFFFFFF, alpha));
            label(ctx, mc, mc.textRenderer.trimToWidth((preview ? "PvPHud Preview" : target.getName().getString()), PANEL_WIDTH - 48),
                27, 8, 0xF5F8FB);
            ctx.fill(8, 24, PANEL_WIDTH - 8, 25, rgba(0x405269, alpha));
            int row = 28;
            if (cfg.showArmor) {
                for (int i = 0; i < 4; i++) armorSlot(ctx, mc, preview ? PREVIEW[i] : target.getEquippedStack(ARMOR[i]), 8 + i * 43, row);
                row += 44;
            }
            if (cfg.showHands) {
                handSlot(ctx, mc, preview ? GOLDEN : target.getMainHandStack(), "Основная", 8, row);
                handSlot(ctx, mc, preview ? ENCHANTED : target.getOffHandStack(), "Вторая", 94, row);
                row += 38;
            }
            if (apples) {
                ctx.fill(8, row, PANEL_WIDTH - 8, row + 1, rgba(0x405269, alpha));
                if (alpha > .4f) {
                    ctx.drawItem(GOLDEN, 8, row + 6);
                    ctx.drawItem(ENCHANTED, 93, row + 6);
                }
                String n = trusted ? Integer.toString(data.golden()) : "?";
                String e = trusted ? Integer.toString(data.enchanted()) : "?";
                label(ctx, mc, n, 28, row + 10, trusted ? 0xF1C554 : 0x9CA8B8);
                label(ctx, mc, e, 114, row + 10, trusted ? 0xC99AF7 : 0x9CA8B8);
            }
        } finally {
            mat.popMatrix();
        }
    }

    private void armorSlot(DrawContext ctx, MinecraftClient mc, ItemStack stack, int x, int y) {
        ctx.fill(x, y, x + 36, y + 38, rgba(0x34465B, alpha));
        if (!stack.isEmpty()) ctx.drawItem(stack, x + 10, y + 3);
        else label(ctx, mc, "?", x + 15, y + 8, 0xFFFFFF);
        if (cfg.showDurability && !stack.isEmpty() && stack.isDamageable() && stack.getMaxDamage() > 0) {
            float percentage = bound(1f - (float) stack.getDamage() / stack.getMaxDamage(), 0, 1);
            int tint = percentage >= .6f ? 0x5DD9A4 : percentage >= .25f ? 0xF1BF57 : 0xF27A7A;
            label(ctx, mc, Math.round(percentage * 100) + "%", x + 6, y + 22, tint);
            ctx.fill(x + 4, y + 34, x + 32, y + 36, rgba(0x4D5C6B, alpha));
            ctx.fill(x + 4, y + 34, x + 4 + Math.round(28 * percentage), y + 36, rgba(tint, alpha));
        }
    }

    private void handSlot(DrawContext ctx, MinecraftClient mc, ItemStack stack, String name, int x, int y) {
        ctx.fill(x, y, x + 78, y + 32, rgba(0x26374A, alpha * .75f));
        if (!stack.isEmpty()) ctx.drawItem(stack, x + 3, y + 7);
        label(ctx, mc, name, x + 23, y + 3, 0xA7BECF);
        String itemName = stack.isEmpty() ? "—" : mc.textRenderer.trimToWidth(stack.getName().getString(), 52);
        label(ctx, mc, itemName, x + 23, y + 16, 0xF4F7FA);
    }
}
