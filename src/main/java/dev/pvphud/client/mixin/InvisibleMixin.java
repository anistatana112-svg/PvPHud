package dev.pvphud.client.mixin;
import dev.pvphud.client.VanillaLayout;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(Entity.class)
public class InvisibleMixin {
 @Inject(method="isInvisibleTo",at=@At("HEAD"),cancellable=true,require=0)
 private void pvphud$visible(PlayerEntity viewer,CallbackInfoReturnable<Boolean> cir){
 if(VanillaLayout.active()&&VanillaLayout.settings.revealInvisible&&((Object)this instanceof PlayerEntity))cir.setReturnValue(false);
 }
}
