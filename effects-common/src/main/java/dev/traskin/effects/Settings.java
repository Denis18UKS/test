package dev.traskin.effects;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.*;
final class Settings {
 static final String[] STYLES={"Электричество","Магия","Нанотехнологии","Симбиот","Глитч","Огонь","Тень","Квантовый"};
 static final String[] DIRECTIONS={"С сервера","Снизу вверх","Сверху вниз","От центра"};
 static final int[][] PALETTES={{0x4dccff,0xffb64c},{0xff4b9d,0xfff0ff},{0x42dbff,0xbcc9d9},{0x3c214f,0xa477e9},{0x35fbe2,0xff3388},{0xff6423,0xffe26b},{0x35205d,0xb575ff},{0x55dfff,0xc098ff}};
 static final Path FILE=Path.of("config","traskin-effects.json");
 static final Gson GSON=new GsonBuilder().setPrettyPrinting().create();
 static Settings active=new Settings();
 int style=0,primary=0x4dccff,secondary=0xffb64c,glow=204,intensity=217,direction=-1,duration=0;
 boolean lightning=false;
 Settings copy(){return GSON.fromJson(GSON.toJson(this),Settings.class);}
 void normalize(){style=clamp(style,0,7);primary&=0xffffff;secondary&=0xffffff;glow=clamp(glow,0,255);intensity=clamp(intensity,0,255);direction=clamp(direction,-1,2);duration=duration==0?0:clamp(duration,500,5000);}
 int[] snapshot(){return new int[]{style,primary,secondary,glow,intensity,direction,duration,lightning?1:0};}
 static int clamp(int a,int lo,int hi){return Math.max(lo,Math.min(hi,a));}
 void preset(int s){style=s;primary=PALETTES[s][0];secondary=PALETTES[s][1];lightning=false;}
 static void load(){try{if(Files.isRegularFile(FILE)){Settings a=GSON.fromJson(Files.readString(FILE),Settings.class);if(a!=null){a.normalize();active=a;}}}catch(Exception e){System.err.println("[TRASkin Effects] "+e);}}
 static void save(Settings a)throws java.io.IOException{a.normalize();Files.createDirectories(FILE.getParent());Path tmp=FILE.resolveSibling(FILE.getFileName()+".tmp");Files.writeString(tmp,GSON.toJson(a));try{Files.move(tmp,FILE,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}catch(AtomicMoveNotSupportedException e){Files.move(tmp,FILE,StandardCopyOption.REPLACE_EXISTING);}active=a.copy();}
}
