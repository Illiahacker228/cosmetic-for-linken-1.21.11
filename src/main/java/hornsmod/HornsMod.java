package hornsmod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.text.Text;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.render.entity.PlayerEntityRenderer;

public class HornsMod implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Config.load();
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> {
            var root = ClientCommandManager.literal("cosm");
            for (String name : Config.ALL) {
                root.then(ClientCommandManager.literal(name).executes(c -> {
                    boolean on = Config.toggle(name);
                    c.getSource().sendFeedback(Text.literal(name + (on ? ": вкл" : ": выкл")));
                    return 1;
                }));
            }
            dispatcher.register(root);
        });

        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, ctx) -> {
            if (renderer instanceof PlayerEntityRenderer<?> player) helper.register(new CosmeticFeature(player));
        });
    }
}
