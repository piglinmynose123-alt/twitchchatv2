package dev.twitchghosts;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TwitchGhostsClient implements ClientModInitializer {
    public static final Logger LOG = LoggerFactory.getLogger("twitchghosts");

    @Override
    public void onInitializeClient() {
        Config.load();

        ClientTickEvents.END_CLIENT_TICK.register(GhostManager::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> GhostManager.clear());
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> GhostCommands.register(dispatcher));

        Config c = Config.get();
        if (c.autoConnect && c.channel != null && !c.channel.isBlank()) {
            TwitchChat.connect(c.channel);
        }
    }
}
