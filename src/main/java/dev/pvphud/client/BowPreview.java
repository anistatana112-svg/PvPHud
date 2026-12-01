package dev.pvphud.client;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.util.hit.HitResult;
final class BowPreview {
 static void render(DrawContext ctx,MinecraftClient mc,ClientSettings cfg){
 if(!cfg.enabled||mc.player==null||mc.world==null||mc.currentScreen!=null||mc.options.hudHidden)return;
 var p=mc.player;ItemStack st=p.getMainHandStack();
 if(!st.isOf(Items.BOW)&&!st.isOf(Items.CROSSBOW))st=p.getOffHandStack();
 boolean bow=st.isOf(Items.BOW);boolean cross=st.isOf(Items.CROSSBOW);
 if(!bow&&!cross)return;
 var charge=st.get(DataComponentTypes.CHARGED_PROJECTILES);
 String ammo=cross?(charge==null||charge.getProjectiles().isEmpty()?"Not loaded":charge.getProjectiles().getFirst().getName().getString()):"Arrow";
 int x=mc.getWindow().getScaledWidth()/2+12,y=mc.getWindow().getScaledHeight()/2+12;
 ctx.drawText(mc.textRenderer,ammo,x,y,0xFF54E2D4,true);
 if(bow&&!p.isUsingItem()||cross&&(charge==null||charge.getProjectiles().isEmpty()))return;
 if(cross&&charge.getProjectiles().getFirst().isOf(Items.FIREWORK_ROCKET))return;
 float f=Math.min(1f,p.getItemUseTime()/20f);double speed=bow?3*(f*f+2*f)/3:3.15;
 Vec3d start=p.getEyePos(),pos=start,v=p.getRotationVec(1f).multiply(speed);
 for(int i=0;i<100;i++){Vec3d next=pos.add(v);var hit=mc.world.raycast(new RaycastContext(pos,next,RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,p));if(hit.getType()!=HitResult.Type.MISS){ctx.drawText(mc.textRenderer,String.format(java.util.Locale.ROOT,"Impact ~%.1f m",start.distanceTo(hit.getPos())),x,y+11,0xFFFFFFFF,true);break;}pos=next;v=v.multiply(.99).add(0,-.05,0);}
 }
}
