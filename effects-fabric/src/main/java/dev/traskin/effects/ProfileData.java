package dev.traskin.effects;
import java.util.*;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
final class ProfileData {
 static final Gson JSON=new GsonBuilder().setPrettyPrinting().create();
 static final int MAX_PROFILES=128,MAX_BINDINGS=2048;
 static final int[] DEFAULT={0,0x4dccff,0xffb64c,204,217,-1,0,0};
 static int[] clean(int[] a){if(a==null||a.length!=8)return DEFAULT.clone();a=a.clone();a[0]=clamp(a[0],0,65);a[1]&=0xffffff;a[2]&=0xffffff;a[3]=clamp(a[3],0,255);a[4]=clamp(a[4],0,255);a[5]=clamp(a[5],-1,2);a[6]=a[6]==0?0:clamp(a[6],500,5000);a[7]=a[7]==0?0:1;return a;}
 static int clamp(int a,int l,int h){return Math.max(l,Math.min(h,a));}
 static Settings settings(int[] raw){int[] a=clean(raw);Settings s=new Settings();s.style=a[0];s.primary=a[1];s.secondary=a[2];s.glow=a[3];s.intensity=a[4];s.direction=a[5];s.duration=a[6];s.lightning=a[7]!=0;return s;}
 static boolean name(String s){return s!=null&&s.matches("[A-Za-z0-9_-]{1,64}");}
 static boolean player(String s){return s!=null&&s.matches("[A-Za-z0-9_]{1,16}");}
 static String key(String s){return s.toLowerCase(Locale.ROOT);}
 static Binding findBinding(Profile pr,String uuid,String username){if(pr==null)return null;for(var b:pr.bindings.values())if(uuid.equals(b.uuid))return b;var b=pr.bindings.get(key(username));return b!=null&&(b.uuid==null||b.uuid.isEmpty())?b:null;}
 static final class Binding {String player="",uuid="",skin="";int[] effect;}
 static final class Profile {int[] effect=DEFAULT.clone();Map<String,Binding> bindings=new TreeMap<>();}
 static final class Store {boolean personalAllowed=true;Map<String,Profile> profiles=new TreeMap<>();Map<String,int[]> personal=new TreeMap<>();}
 static final class View {boolean admin,personalAllowed;long revision;String message="";int[] personal=DEFAULT.clone();Map<String,Profile> profiles=new TreeMap<>();List<String> skins=new ArrayList<>(),players=new ArrayList<>();}
 static final class Request {String action="",profile="",other="",player="",skin="";int[] effect;long revision;boolean enabled;}
}
