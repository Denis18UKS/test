package dev.traskin.effects;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.*;
final class Settings {
 static final String[] STYLES={"Электричество","Магия","Нанотехнологии","Симбиот","Глитч","Огонь","Тень","Квантовый","Продвинутый глитч","Криогенная","Космическая","Руническая","Распад","Жидкий металл","Цифровое сканирование","Временная","Сингулярность","Кристаллическая","Водная","Перерождение феникса","Гексагональная","Заражение","Чистый свет","Призматическая","Природная","Матрица","Антиматерия","Радиационная","Голографическая","Межпространственный разлом","Песчаная буря","Плазменная","Зеркальная","Резонансная","Магматическая","Воздушная","Затмение","Двоичный код","Аналоговый глитч","Призрачная","Магнитная","Критическая ошибка"};
 static final String[] EN={"Electric","Magical","Nanotech","Symbiote","Glitch","Fire","Shadow","Quantum","Advanced Glitch","Cryogenic","Cosmic","Runic","Disintegration","Liquid Metal","Digital Scan","Temporal","Singularity","Crystal","Hydro","Phoenix","Hexagonal","Corruption","Pure Light","Prism","Nature","Matrix","Antimatter","Radiation","Hologram","Dimension Rift","Sandstorm","Plasma","Mirror","Resonance","Magma","Wind","Eclipse","Binary","VHS Glitch","Spectral","Magnetic","Fatal Error"};
 static final String[] RU={"Электричество","Магия","Нанотехнологии","Симбиот","Глитч","Огонь","Тень","Квантовый","Продвинутый глитч","Криогенная ледяная","Космическая","Руническая","Распад","Жидкий металл","Цифровое сканирование","Временная","Сингулярность","Кристалл","Водная","Феникс","Гексагональная","Заражение","Чистый свет","Призма","Природа","Матрица","Антиматерия","Радиация","Голограмма","Межпространственный разлом","Песчаная буря","Плазма","Зеркало","Резонанс","Магма","Ветер","Затмение","Двоичный код","Аналоговый глитч","Призрак","Магнетизм","Критическая ошибка"};
 static final String[] DIRECTIONS={"С сервера","Снизу вверх","Сверху вниз","От центра"};
 static final int[][] PALETTES={{0x4dccff,0xffb64c},{0xff4b9d,0xfff0ff},{0x42dbff,0xbcc9d9},{0x3c214f,0xa477e9},{0x35fbe2,0xff3388},{0xff6423,0xffe26b},{0x35205d,0xb575ff},{0x55dfff,0xc098ff},{0x11ffff,0xff247c},{0x9be9ff,0xeaffff},{0x5543c8,0xff75e3},{0xff952b,0xffe6a1},{0x45b5fa,0xd7e9ff},{0xb0bec9,0xffffff},{0x31ffbd,0x93f5ff},{0x7d8cff,0xeecaff},{0x421a7c,0xec92ff},{0xb66cff,0x8ffaff},{0x17a9f1,0xa6f7ff},{0xff7121,0xffe57b},{0x26d4ef,0xa8ffff},{0x8c102e,0xff3d54},{0xffffff,0xffdf8f},{0xff4edb,0x54f8ff},{0x3ecb67,0xd6e86a},{0xbd43,0xc0ff85},{0x562bdb,0xffd0fd},{0x4af03c,0xeaff54},{0x16b8ff,0xd7ffff},{0x9d40ff,0xffa646},{0xd19442,0xffe6a5},{0x8c44ff,0x82f4ff},{0x93d8ef,0xffffff},{0x34a7ff,0xfab9ff},{0xb92317,0xffd350},{0xc1f7ff,0xe6fff6},{0x301c45,0xffcc75},{0x79df0,0xaef9ff},{0xe6e1,0xef368d},{0x7b9bff,0xd6e8ff},{0x287eff,0xff4b53},{0xf7193b,0xffdfdf}};
 static final Path FILE=Path.of("config","traskin-effects.json");
 static final Gson GSON=new GsonBuilder().setPrettyPrinting().create();
 static Settings active=new Settings();
 int style=0,primary=0x4dccff,secondary=0xffb64c,glow=204,intensity=217,direction=-1,duration=0;
 boolean lightning=false;
 Settings copy(){return GSON.fromJson(GSON.toJson(this),Settings.class);}
 void normalize(){style=clamp(style,0,STYLES.length-1);primary&=0xffffff;secondary&=0xffffff;glow=clamp(glow,0,255);intensity=clamp(intensity,0,255);direction=clamp(direction,-1,2);duration=duration==0?0:clamp(duration,500,5000);}
 int[] snapshot(){return new int[]{style,primary,secondary,glow,intensity,direction,duration,lightning?1:0};}
 static int clamp(int a,int lo,int hi){return Math.max(lo,Math.min(hi,a));}
 void preset(int s){style=s;primary=PALETTES[s][0];secondary=PALETTES[s][1];lightning=false;}
 static void load(){try{if(Files.isRegularFile(FILE)){Settings a=GSON.fromJson(Files.readString(FILE),Settings.class);if(a!=null){a.normalize();active=a;}}}catch(Exception e){System.err.println("[TRASkin Effects] "+e);}}
 static void save(Settings a)throws java.io.IOException{a.normalize();Files.createDirectories(FILE.getParent());Path tmp=FILE.resolveSibling(FILE.getFileName()+".tmp");Files.writeString(tmp,GSON.toJson(a));try{Files.move(tmp,FILE,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}catch(AtomicMoveNotSupportedException e){Files.move(tmp,FILE,StandardCopyOption.REPLACE_EXISTING);}active=a.copy();}
}
