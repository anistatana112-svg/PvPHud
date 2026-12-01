package dev.pvphud.client;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
public final class VanillaLayout {
 public static ClientSettings settings;
 private static int selected=-1,gx,gy,startX; private static float startScale; private static boolean wasDown,resize;
 public static boolean active(){return settings!=null&&settings.enabled;}
 public static void finish(){selected=-1;wasDown=false;if(settings!=null)settings.save();}
 public static boolean edit(DrawContext ctx,MinecraftClient mc,int mx,int my,boolean down){
 if(!active())return false;
 int sw=mc.getWindow().getScaledWidth(),sh=mc.getWindow().getScaledHeight();
 for(int i=0;i<2;i++){
 int ax=i==0?4:sw-110,ay=i==0?sh-100:sh/2-85;
 int x=Math.max(0,Math.min(sw-106,ax+(i==0?settings.chatX:settings.scoreboardX))),y=Math.max(0,Math.min(sh-36,ay+(i==0?settings.chatY:settings.scoreboardY)));
 float scale=i==0?settings.chatScale:settings.scoreboardScale;
 if(down&&!wasDown&&selected<0&&mx>=x&&mx<x+106&&my>=y&&my<y+16){selected=i;resize=mx>=x+90;gx=mx-x;gy=my-y;startX=mx;startScale=scale;}
 if(down&&selected==i){if(resize){float s=Math.max(.35f,Math.min(2f,startScale+(mx-startX)/100f));if(i==0)settings.chatScale=s;else settings.scoreboardScale=s;}else{int dx=Math.max(0,Math.min(sw-106,mx-gx))-ax,dy=Math.max(0,Math.min(sh-36,my-gy))-ay;if(i==0){settings.chatX=dx;settings.chatY=dy;}else{settings.scoreboardX=dx;settings.scoreboardY=dy;}}}
 ctx.fill(x,y,x+106,y+16,0xED101820);ctx.drawText(mc.textRenderer,(i==0?"Chat ":"Scoreboard ")+Math.round(scale*100)+"%",x+3,y+4,0xFFFFFFFF,false);ctx.fill(x+96,y+7,x+104,y+14,0xFF54E2D4);
 }
 boolean captured=selected>=0;if(!down&&wasDown&&captured)finish();wasDown=down;return captured;
 }
 public static void push(DrawContext ctx,boolean chat){var m=ctx.getMatrices();m.pushMatrix();var mc=MinecraftClient.getInstance();float ax=chat?0:mc.getWindow().getScaledWidth(),ay=chat?mc.getWindow().getScaledHeight()-40:mc.getWindow().getScaledHeight()/2f;float s=chat?settings.chatScale:settings.scoreboardScale;m.translate(ax+(chat?settings.chatX:settings.scoreboardX),ay+(chat?settings.chatY:settings.scoreboardY));m.scale(s,s);m.translate(-ax,-ay);}
}
