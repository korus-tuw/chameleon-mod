package upgradecheck;

import net.fabricmc.api.ClientModInitializer;

public final class UpgradeCheckClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        UpgradeCheck.init();
    }
}
