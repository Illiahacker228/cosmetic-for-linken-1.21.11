package hornsmod.mixin;

import hornsmod.Config;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityModel.class)
public class PlayerModelMixin {
    @Inject(method = "setAngles(Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;)V", at = @At("TAIL"))
    private void hornsmod$hideParts(PlayerEntityRenderState state, CallbackInfo ci) {
        BipedEntityModel<?> model = (BipedEntityModel<?>) (Object) this;
        var self = MinecraftClient.getInstance().player;
        boolean mine = self != null && state.id == self.getId(); // только свой персонаж
        model.head.visible = !(mine && Config.is("headless"));
        if (mine && Config.is("headless")) {
            // запасной способ: сжимаем голову в ноль, даже если другой мод вернёт видимость
            model.head.xScale = model.head.yScale = model.head.zScale = 0;
        }
        model.rightLeg.visible = !(mine && Config.is("noleg"));
    }
}
