package dev.pvphud.client;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import java.util.ArrayList;

final class PersonalHud {
    private final ClientSettings cfg;
    private boolean wasDown, drag, resize;
    private int gx,gy;
    private static final int W=132;
    private static final EquipmentSlot[] ARMOR={EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET};
    private static final Item[] SUPPLIES={Items.GOLDEN_APPLE,Items.ENCHANTED_GOLDEN_APPLE,Items.TOTEM_OF_UNDYING,Items.ENDER_PEARL,Items.END_CRYSTAL};
    PersonalHud(ClientSettings cfg){this.cfg=cfg;}
    void finish(){wasDown=drag=resize=false;cfg.save();}
    void render(DrawContext ctx,MinecraftClient mc,boolean preview,int mx,int my,boolean down){
        if(!cfg.enabled||!cfg.showPersonalHud||mc.player==null||mc.world==null||mc.options.hudHidden||(!preview&&mc.currentScreen!=null))return;
        var player=mc.player;
        var inv=player.getInventory();
        var cooldowns=player.getItemCooldownManager();
        var cooling=new ArrayList<ItemStack>();
        var groups=new java.util.HashSet<Object>();
        int[] counts=new int[SUPPLIES.length];
        for(int i=0;i<inv.size();i++){
            ItemStack stack=inv.getStack(i);
            if(stack.isEmpty())continue;
            for(int j=0;j<SUPPLIES.length;j++)if(stack.isOf(SUPPLIES[j]))counts[j]+=stack.getCount();
            if(cooldowns.isCoolingDown(stack)&&groups.add(cooldowns.getGroup(stack)))cooling.add(stack);
        }
        int rows=preview?1:Math.min(5,cooling.size());
        int h=65+rows*18;
        int sw=mc.getWindow().getScaledWidth(),sh=mc.getWindow().getScaledHeight();
        float s=Math.min(Math.max(.35f,Math.min(2f,cfg.personalScale)),Math.min((sw-8f)/W,(sh-8f)/h));
        int w=Math.round(W*s),ph=Math.round(h*s);
        int x=Math.max(4,Math.min(sw-w-4,sw/2+cfg.personalX)),y=Math.max(4,Math.min(sh-ph-4,sh/2+cfg.personalY));
        if(preview&&down&&!wasDown&&mx>=x&&mx<x+w&&my>=y&&my<y+ph){resize=mx>=x+w-10&&my>=y+ph-10;drag=!resize;gx=mx-x;gy=my-y;}
        if(preview&&down&&resize)cfg.personalScale=Math.max(.35f,Math.min(2f,(mx-x)/(float)W));
        if(preview&&down&&drag){cfg.personalX=Math.max(4,Math.min(sw-w-4,mx-gx))-sw/2;cfg.personalY=Math.max(4,Math.min(sh-ph-4,my-gy))-sh/2;}
        if(preview&&!down&&wasDown&&(drag||resize))finish();
        if(preview)wasDown=down;
        int min=101;
        var m=ctx.getMatrices();m.pushMatrix();m.translate(x,y);m.scale(s,s);
        try{
            ctx.fill(0,0,W,h,0xD0101820);
            for(int i=0;i<4;i++){
                ItemStack stack=player.getEquippedStack(ARMOR[i]);
                int px=3+i*23;
                ctx.drawItem(stack,px,3);
                if(!stack.isEmpty()&&stack.isDamageable()&&stack.getMaxDamage()>0){
                    int pct=Math.max(0,Math.round(100f*(1f-(float)stack.getDamage()/stack.getMaxDamage())));
                    min=Math.min(min,pct);
                    ctx.drawText(mc.textRenderer,pct+"%",px,21,pct<=10?0xFFFF5555:0xFFFFFFFF,false);
                }
            }
            ctx.drawItem(player.getMainHandStack(),98,3);ctx.drawItem(player.getOffHandStack(),115,3);
            for(int i=0;i<SUPPLIES.length;i++){
                int px=3+i*26;
                ctx.drawItem(new ItemStack(SUPPLIES[i]),px,33);
                ctx.drawText(mc.textRenderer,Integer.toString(counts[i]),px,51,0xFFFFFFFF,false);
            }
            for(int i=0;i<rows;i++){
                ItemStack stack=preview?new ItemStack(Items.ENDER_PEARL):cooling.get(i);
                float progress=preview?.65f:cooldowns.getCooldownProgress(stack,0f);
                int py=65+i*18;
                ctx.drawItem(stack,3,py);
                ctx.drawText(mc.textRenderer,mc.textRenderer.trimToWidth(stack.getName().getString(),78),22,py,0xFFFFFFFF,false);
                ctx.drawText(mc.textRenderer,Math.round(progress*100)+"%",104,py,0xFFFFFFFF,false);
                ctx.fill(22,py+11,128,py+14,0xFF435160);
                ctx.fill(22,py+11,22+Math.round(106*progress),py+14,0xFF54E2D4);
            }
            if(preview)ctx.fill(W-7,h-7,W,h,0xFF54E2D4);
        }finally{m.popMatrix();}
        if(min<=10||preview){
            String warning="Прочность брони "+(preview?10:min)+"%!";
            ctx.drawText(mc.textRenderer,warning,(sw-mc.textRenderer.getWidth(warning))/2,Math.max(4,sh/2-45),0xFFFF5555,false);
        }
    }
}
