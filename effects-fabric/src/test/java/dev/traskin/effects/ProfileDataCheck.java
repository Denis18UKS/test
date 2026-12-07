package dev.traskin.effects;
import java.util.Arrays;
public final class ProfileDataCheck {
 private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
 public static void main(String[] args){
  var pr=new ProfileData.Profile();var a=new ProfileData.Binding();a.player="PlayerOne";a.uuid="uuid1";a.skin="PlayerOne_NewYear";pr.bindings.put("playerone",a);
  var b=new ProfileData.Binding();b.player="PlayerTwo";b.skin="PlayerTwo_NewYear";pr.bindings.put("playertwo",b);
  check(ProfileData.findBinding(pr,"uuid1","Renamed")==a,"UUID survives rename");
  check(ProfileData.findBinding(pr,"other","PlayerOne")==null,"Do not apply UUID binding to another player");
  check(ProfileData.findBinding(pr,"uuid2","PLAYERTWO")==b,"Offline name fallback");
  check(ProfileData.findBinding(pr,"uuid3","Unbound")==null,"Unbound player skipped");
  check(ProfileData.findBinding(null,"uuid3","Unbound")==null,"Missing profile");
  int[] bad={90,-1,0x12345678,999,-20,3,20000,2};
  check(Arrays.equals(ProfileData.clean(bad),new int[]{65,0xffffff,0x345678,255,0,2,5000,1}),"Validated profile range");
  var store=new ProfileData.Store();store.profiles.put("NewYear",pr);a.effect=ProfileData.clean(bad);
  var copy=ProfileData.JSON.fromJson(ProfileData.JSON.toJson(store),ProfileData.Store.class);
  check(copy.profiles.get("NewYear").bindings.get("playerone").skin.equals(a.skin),"JSON skin roundtrip");
  check(Arrays.equals(copy.profiles.get("NewYear").bindings.get("playerone").effect,a.effect),"JSON effect roundtrip");
  check(ProfileData.name("NewYear")&&!ProfileData.name("../escape")&&ProfileData.player("Zunserz"),"Name validation");
  check(Settings.STYLES.length==66,"Effect catalog");
  System.out.println("ProfileDataCheck: UUID/name selection, independent bindings, bounds, JSON roundtrip, 66 styles OK");
 }
}
