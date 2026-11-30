package dev.upgrader;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

public class UpgraderMod implements ModInitializer {
    public static final String MOD_ID = "itemupgrader";

    private static final List<Spin> SPINS = new ArrayList<>();

    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("upgrader").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    UpgraderMenu.open(player);
                    return 1;
                })));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Iterator<Spin> it = SPINS.iterator();
            while (it.hasNext()) {
                if (it.next().tick()) it.remove();
            }
        });

        // если игрок вышел посреди прокрутки, результат выдаём сразу
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            ServerPlayer leaving = handler.getPlayer();
            Iterator<Spin> it = SPINS.iterator();
            while (it.hasNext()) {
                Spin s = it.next();
                if (s.player == leaving) {
                    s.finish();
                    it.remove();
                }
            }
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            for (Spin s : new ArrayList<>(SPINS)) s.finish();
            SPINS.clear();
        });
    }

    static void addSpin(Spin spin) {
        SPINS.add(spin);
    }
}
