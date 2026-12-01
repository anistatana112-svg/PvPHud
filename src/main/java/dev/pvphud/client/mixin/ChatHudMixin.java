package dev.pvphud.client.mixin;
import dev.pvphud.client.VanillaLayout;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.ChatHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(ChatHud.class)
public class ChatHudMixin {
 @Inject(method="render",at=@At("HEAD"),require=0)
 private void pvphud$start(DrawContext ctx,int tick,int mouseX,int mouseY,boolean focused,CallbackInfo ci){if(VanillaLayout.active())VanillaLayout.push(ctx,true);}
 @Inject(method="render",at=@At("RETURN"),require=0)
 private void pvphud$end(DrawContext ctx,int tick,int mouseX,int mouseY,boolean focused,CallbackInfo ci){if(VanillaLayout.active())ctx.getMatrices().popMatrix();}
}
