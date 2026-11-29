package dev.pvphud;

import dev.pvphud.net.AppleCountsPayload;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * A single jar runs on client and Fabric server.
 * The server shares counts only after administrator opt-in.
 */
public final class PvPHudMod implements ModInitializer {
    private int ticks;
    private ServerSettings settings;

    @Override public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(AppleCountsPayload.ID, AppleCountsPayload.CODEC);
        settings = ServerSettings.load();
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (!settings.shareAppleCounts || ++ticks % settings.intervalTicks != 0) return;
            List<ServerPlayerEntity> players = server.getPlayerManager().getPlayerList();
            double radiusSquared = (double) settings.maxRadiusBlocks * settings.maxRadiusBlocks;
            for (ServerPlayerEntity viewer : players) {
                if (!ServerPlayNetworking.canSend(viewer, AppleCountsPayload.ID)) continue;
                List<ServerPlayerEntity> nearby = new ArrayList<>();
                for (ServerPlayerEntity subject : players) {
                    if (viewer == subject || viewer.getEntityWorld() != subject.getEntityWorld()) continue;
                    if (viewer.squaredDistanceTo(subject) <= radiusSquared) nearby.add(subject);
                }
                nearby.sort(Comparator.comparingDouble(viewer::squaredDistanceTo));
                int limit = Math.min(settings.maxTargetsPerPlayer, nearby.size());
                for (int i = 0; i < limit; i++) {
                    ServerPlayerEntity subject = nearby.get(i);
                    int normal = 0;
                    int enchanted = 0;
                    // PlayerInventory is Iterable<ItemStack>; this includes main and offhand inventory.
                    for (ItemStack stack : subject.getInventory()) {
                        if (stack.isOf(Items.GOLDEN_APPLE)) normal += stack.getCount();
                        else if (stack.isOf(Items.ENCHANTED_GOLDEN_APPLE)) enchanted += stack.getCount();
                    }
                    ServerPlayNetworking.send(viewer,
                        new AppleCountsPayload(subject.getUuid(), normal, enchanted));
                }
            }
        });
    }
}
