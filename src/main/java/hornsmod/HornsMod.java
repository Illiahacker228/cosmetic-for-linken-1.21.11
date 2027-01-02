package hornsmod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.text.Text;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;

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

        // огненный шлейф за головой (только свой игрок)
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            var p = mc.player;
            if (p == null || mc.world == null || mc.isPaused() || p.isInvisible() || p.isSubmergedInWater()) return;
            if (mc.options.getPerspective().isFirstPerson()) return;
            boolean teal = Config.is("bluefire");
            if (!teal && !Config.is("fire")) return;
            double y = p.getEyeY() + 0.55;
            var r = p.getRandom();
            for (int i = 0; i < 4; i++) {
                double x = p.getX() + (r.nextDouble() - .5) * .15;
                double z = p.getZ() + (r.nextDouble() - .5) * .15;
                int color = teal ? (i < 2 ? 0x8CFFF0 : 0x00D8C8) : (i < 2 ? 0xFFCC1A : 0xFF4D00);
                mc.world.addParticleClient(new DustParticleEffect(color, 1.4f - i * .2f), x, y + i * .07, z, 0, 0, 0);
            }
            if (!teal) mc.world.addParticleClient(ParticleTypes.SMALL_FLAME, p.getX(), y, p.getZ(), 0, .03, 0);
        });
    }
}
