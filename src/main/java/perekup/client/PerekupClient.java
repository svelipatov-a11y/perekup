package perekup.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import perekup.Net;

public class PerekupClient implements ClientModInitializer {
    @Override public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(Net.State.TYPE, (s, ctx) -> {
            if (ctx.client().screen instanceof PhoneScreen screen) screen.update(s.tag());
            else if (s.tag().getBoolean("open")) ctx.client().setScreen(new PhoneScreen(s.tag()));
        });
    }
}
