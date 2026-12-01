package dev.pvphud.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.util.hit.HitResult;
import java.util.Locale;

final class CombatTimers {
    private final ClientSettings cfg;
    private boolean wasDown;
    private int selected = -1, gx, gy;
    private boolean resize;
    private long lastCheck;
    private double pearlSeconds = -1;
    private boolean pearlPresent;
    private Object world;
    private static final int W=132,H=30;
    CombatTimers(ClientSettings cfg){this.cfg=cfg;}
    void finish(){selected=-1;wasDown=false;cfg.save();}
    void render(DrawContext ctx,MinecraftClient mc,boolean preview,int mx,int my,boolean down){
        if(!cfg.enabled || mc.player==null || mc.world==null || mc.options.hudHidden || (!preview && mc.currentScreen!=null))return;
        if(world!=mc.world){world=mc.world;lastCheck=0;pearlPresent=false;pearlSeconds=-1;}
        ItemStack active=mc.player.getActiveItem();
        boolean eating=mc.player.isUsingItem() && (active.isOf(Items.GOLDEN_APPLE)||active.isOf(Items.ENCHANTED_GOLDEN_APPLE));
        int left=eating?mc.player.getItemUseTimeLeft():0;
        if(!preview && cfg.showPearlTimer && System.nanoTime()-lastCheck>100_000_000L){
            lastCheck=System.nanoTime();pearlPresent=false;pearlSeconds=-1;
            for(EnderPearlEntity p:mc.world.getEntitiesByClass(EnderPearlEntity.class,mc.player.getBoundingBox().expand(128),e->e.getOwner()==mc.player)){
                pearlPresent=true;
                Vec3d pos=new Vec3d(p.getX(),p.getY(),p.getZ()),v=p.getVelocity();
                for(int i=1;i<=100;i++){
                    Vec3d next=pos.add(v);
                    if(mc.world.raycast(new RaycastContext(pos,next,RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,p)).getType()!=HitResult.Type.MISS){double sec=i/20.0;if(pearlSeconds<0||sec<pearlSeconds)pearlSeconds=sec;break;}
                    pos=next;v=v.multiply(.99).add(0,-.03,0);
                }
            }
        }
        int sw=mc.getWindow().getScaledWidth(),sh=mc.getWindow().getScaledHeight();
        for(int i=0;i<2;i++){
            if(i==0? !cfg.showAppleTimer||(!preview&&!eating):!cfg.showPearlTimer||(!preview&&!pearlPresent))continue;
            float scale=Math.max(.35f,Math.min(2f,i==0?cfg.appleScale:cfg.pearlScale));
            scale=Math.min(scale,Math.min((sw-8f)/W,(sh-8f)/H));
            int w=Math.round(W*scale),h=Math.round(H*scale);
            int x=Math.max(4,Math.min(sw-w-4,sw/2+(i==0?cfg.appleX:cfg.pearlX)));
            int y=Math.max(4,Math.min(sh-h-4,sh/2+(i==0?cfg.appleY:cfg.pearlY)));
            if(preview && down&&!wasDown && mx>=x&&mx<x+w&&my>=y&&my<y+h){selected=i;gx=mx-x;gy=my-y;resize=mx>=x+w-10&&my>=y+h-10;}
            if(preview&&down&&selected==i){
                if(resize){float ns=Math.max(.35f,Math.min(2f,(mx-x)/(float)W));if(i==0)cfg.appleScale=ns;else cfg.pearlScale=ns;}
                else{int nx=Math.max(4,Math.min(sw-w-4,mx-gx))-sw/2,ny=Math.max(4,Math.min(sh-h-4,my-gy))-sh/2;if(i==0){cfg.appleX=nx;cfg.appleY=ny;}else{cfg.pearlX=nx;cfg.pearlY=ny;}}
            }
            var m=ctx.getMatrices();m.pushMatrix();m.translate(x,y);m.scale(scale,scale);
            try{
                int color=i==0?0xFFFFCB55:0xFF55E2D4;
                ctx.fill(0,0,W,H,0xF0101820);ctx.fill(0,0,2,H,color);
                ctx.drawItem(i==0?new ItemStack(Items.GOLDEN_APPLE):new ItemStack(Items.ENDER_PEARL),5,5);
                String value=i==0?String.format(Locale.ROOT,"%.2f s",preview?1.2:left/20.0):preview?"~1.50 s":pearlSeconds<0?"?":String.format(Locale.ROOT,"~%.2f s",pearlSeconds);
                ctx.drawText(mc.textRenderer,(i==0?"Apple: ":"Pearl: ")+value,25,6,0xFFFFFFFF,true);
                ctx.fill(25,21,W-7,24,0xFF465565);
                if(i==0)ctx.fill(25,21,25+Math.round((W-32)*Math.min(1f,(preview?24:left)/32f)),24,color);
                if(preview)ctx.fill(W-7,H-7,W,H,color);
            }finally{m.popMatrix();}
        }
        if(preview){if(!down&&wasDown&&selected>=0)finish();wasDown=down;}
    }
}
