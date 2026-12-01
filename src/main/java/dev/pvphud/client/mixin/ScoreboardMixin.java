package dev.pvphud.client.mixin;
import dev.pvphud.client.VanillaLayout;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.scoreboard.ScoreboardObjective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(InGameHud.class)
public class ScoreboardMixin {
 @Inject(method="renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/scoreboard/ScoreboardObjective;)V",at=@At("HEAD"),require=0)
 private void pvphud$start(DrawContext ctx,ScoreboardObjective objective,CallbackInfo ci){if(VanillaLayout.active())VanillaLayout.push(ctx,false);}
 @Inject(method="renderScoreboardSidebar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/scoreboard/ScoreboardObjective;)V",at=@At("RETURN"),require=0)
 private void pvphud$end(DrawContext ctx,ScoreboardObjective objective,CallbackInfo ci){if(VanillaLayout.active())ctx.getMatrices().popMatrix();}
}
