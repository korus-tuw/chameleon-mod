package smoketest;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public final class SmoketestClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ChameleonSmokeTest.init();
    }
}
