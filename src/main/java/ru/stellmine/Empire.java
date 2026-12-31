package ru.stellmine;
import java.util.*;
public class Empire {
 public static final String[] RACES={"Гуманоид","Машина","Млекопитающий","Рептилоид","Пернатый","Членистоногий","Моллюскоид","Грибовидный","Растеноид","Литоид","Некроид","Аквоид","Токсоид","Киборг","Синтетик","Биогенез","Псионик","Термофил"};
 public static final int[] PORTRAITS={27,25,35,23,22,24,23,18,18,16,15,20,15,13,9,12,13,12};
 public static final String[] ETHICS={"Милитаризм","Ксенофобия","Эгалитаризм","Материализм","Пацифизм","Ксенофилия","Авторитаризм","Спиритуализм"};
 public static final String[] GOV={"Демократия","Олигархия","Диктатура","Империализм","Коллективный разум","Машинный разум","Корпорации"};
 public static final String[] TYPES={"Представительная демократия","Плутократия","Конституционная диктатура","Абсолютная монархия","Коллективное сознание","Сеть искусственного интеллекта","Корпоратократия"};
 public static final String[] EFFECTS={"Выборы: 10 лет; одобрение фракций +10%; лидеры +1","Выборы: 20 лет; навык советника +2","Выборы после смерти; опыт правителя +25%; лидеры -1","Наследование; ресурсы столицы +10%; лидеры -1","Бессмертие; рост населения +25%; размер государства -25%","Бессмертие; развитие колоний +25%; сборка +1; станции +10%","Выборы: 20 лет; торговля +10%; размер от колоний +50%; послы +1"};
 public String name="",species=""; public int race=-1, portrait=-1, government=-1; public int[] ethics=new int[8]; public boolean gestalt=false,nomad=false;
 public int points(){return gestalt?3:Arrays.stream(ethics).sum();}
 public boolean allowed(int g){if(g<0||g>=7)return false;if(gestalt)return race>=0&&(race==1?g==5:g==4);return g!=4&&g!=5&&!(g==0&&ethics[6]>0)&&!((g==2||g==3)&&ethics[2]>0)&&!(g==1&&ethics[2]==2)&&!(g==6&&(ethics[2]==2||ethics[6]==2));}
 public boolean setEthic(int i,int level){if(gestalt||i<0||i>=8||level<0||level>2)return false; if(ethics[i]==level)level=0;if(level>0&&ethics[(i+4)%8]>0)return false;if(points()-ethics[i]+level>3)return false;ethics[i]=level;if(!allowed(government))government=-1;return true;}
 public void toggleGestalt(){gestalt=!gestalt;Arrays.fill(ethics,0);if(!allowed(government))government=-1;}
 public boolean valid(){if(name==null||name.isBlank()||name.length()>64||species==null||species.isBlank()||species.length()>64||race<0||race>=RACES.length||portrait<0||portrait>=PORTRAITS[race]||ethics==null||ethics.length!=8)return false;for(int i=0;i<8;i++){if(ethics[i]<0||ethics[i]>2||(ethics[i]>0&&ethics[(i+4)%8]>0)||(gestalt&&ethics[i]!=0))return false;}return points()==3&&allowed(government);}
}
