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
 private boolean wasDown, resize;
 private int selected=-1,gx,gy;
 private static final EquipmentSlot[] ARMOR={EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET};
 private static final Item[] SUPPLIES={Items.GOLDEN_APPLE,Items.ENCHANTED_GOLDEN_APPLE,Items.TOTEM_OF_UNDYING,Items.ENDER_PEARL,Items.END_CRYSTAL};
 PersonalHud(ClientSettings cfg){this.cfg=cfg;}
 void finish(){wasDown=false;selected=-1;cfg.save();}
 void render(DrawContext ctx,MinecraftClient mc,boolean preview,int mx,int my,boolean down){
 if(!cfg.enabled||!cfg.showPersonalHud||mc.player==null||mc.world==null||mc.options.hudHidden||(!preview&&mc.currentScreen!=null))return;
 var p=mc.player;var inv=p.getInventory();var cd=p.getItemCooldownManager();
 var cooling=new ArrayList<ItemStack>();var groups=new java.util.HashSet<Object>();int[] counts=new int[5];
 for(int i=0;i<inv.size();i++){ItemStack st=inv.getStack(i);if(st.isEmpty())continue;for(int j=0;j<5;j++)if(st.isOf(SUPPLIES[j]))counts[j]+=st.getCount();if(cd.isCoolingDown(st)&&groups.add(cd.getGroup(st)))cooling.add(st);}
 int min=101;
 int sw=mc.getWindow().getScaledWidth(),sh=mc.getWindow().getScaledHeight();
 for(int k=0;k<2;k++){
 int rows=preview?2:Math.min(5,cooling.size());if(k==1&&rows==0)continue;
 int w=k==0?48:112,h=k==0?226:rows*24+12;
 float s=Math.min(Math.max(.35f,Math.min(2f,k==0?cfg.personalScale:cfg.cooldownScale)),Math.min((sw-8f)/w,(sh-8f)/h));
 int pw=Math.round(w*s),ph=Math.round(h*s);
 int x=Math.max(4,Math.min(sw-pw-4,sw/2+(k==0?cfg.personalX:cfg.cooldownX))),y=Math.max(4,Math.min(sh-ph-4,sh/2+(k==0?cfg.personalY:cfg.cooldownY)));
 if(preview&&down&&!wasDown&&selected<0&&mx>=x&&mx<x+pw&&my>=y&&my<y+ph){selected=k;resize=mx>=x+pw-10&&my>=y+ph-10;gx=mx-x;gy=my-y;}
 if(preview&&down&&selected==k){if(resize){float ns=Math.max(.35f,Math.min(2f,(mx-x)/(float)w));if(k==0)cfg.personalScale=ns;else cfg.cooldownScale=ns;}else{int nx=Math.max(4,Math.min(sw-pw-4,mx-gx))-sw/2,ny=Math.max(4,Math.min(sh-ph-4,my-gy))-sh/2;if(k==0){cfg.personalX=nx;cfg.personalY=ny;}else{cfg.cooldownX=nx;cfg.cooldownY=ny;}}}
 var m=ctx.getMatrices();m.pushMatrix();m.translate(x,y);m.scale(s,s);
 try{ctx.fill(0,0,w,h,0xD0101820);
 if(k==0){
 for(int i=0;i<4;i++){ItemStack st=p.getEquippedStack(ARMOR[i]);int yy=3+i*20;ctx.drawItem(st,3,yy);if(!st.isEmpty()&&st.isDamageable()&&st.getMaxDamage()>0){int pct=Math.max(0,Math.round(100f*(1f-(float)st.getDamage()/st.getMaxDamage())));min=Math.min(min,pct);ctx.drawText(mc.textRenderer,pct+"%",21,yy+4,pct<=10?0xFFFF5555:0xFFFFFFFF,false);}}
 ctx.fill(3,83,w-3,84,0xFF435160);ctx.drawItem(p.getMainHandStack(),3,87);ctx.drawText(mc.textRenderer,"Main",21,91,0xFFFFFFFF,false);ctx.drawItem(p.getOffHandStack(),3,107);ctx.drawText(mc.textRenderer,"Off",21,111,0xFFFFFFFF,false);
 ctx.fill(3,126,w-3,127,0xFF435160);
 for(int i=0;i<5;i++){int yy=129+i*18;ctx.drawItem(new ItemStack(SUPPLIES[i]),3,yy);ctx.drawText(mc.textRenderer,Integer.toString(counts[i]),21,yy+4,0xFFFFFFFF,false);}
 }else{ctx.drawText(mc.textRenderer,"Cooldowns",4,2,0xFFFFFFFF,false);for(int i=0;i<rows;i++){ItemStack st=preview?new ItemStack(i==0?Items.ENDER_PEARL:Items.SHIELD):cooling.get(i);float f=preview?.65f:cd.getCooldownProgress(st,0f);int yy=12+i*24;ctx.drawItem(st,3,yy);ctx.drawText(mc.textRenderer,mc.textRenderer.trimToWidth(st.getName().getString(),86),22,yy,0xFFFFFFFF,false);ctx.drawText(mc.textRenderer,Math.round(f*100)+"%",22,yy+10,0xFFFFFFFF,false);ctx.fill(50,yy+12,108,yy+15,0xFF435160);ctx.fill(50,yy+12,50+Math.round(58*f),yy+15,0xFF54E2D4);}}
 if(preview)ctx.fill(w-7,h-7,w,h,0xFF54E2D4);
 }finally{m.popMatrix();}
 }
 if(preview){if(!down&&wasDown&&selected>=0)finish();wasDown=down;}
 if(min<=10||preview){String warning="Прочность брони "+(preview?10:min)+"%!";ctx.drawText(mc.textRenderer,warning,(sw-mc.textRenderer.getWidth(warning))/2,Math.max(4,sh/2-45),0xFFFF5555,false);}
 }
}
