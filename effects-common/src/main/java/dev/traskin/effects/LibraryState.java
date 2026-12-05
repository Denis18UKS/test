package dev.traskin.effects;
import java.nio.file.*;
/** Independent browser state: Cancel in the effect editor does not discard browsing history. */
final class LibraryState {
 static final Path FILE=Path.of("config","traskin-effects-library.json");
 static String query=""; static int page=0;
 private static boolean loaded;
 private static final class Data {String query="";int page;}
 static void load(){if(loaded)return;loaded=true;try{if(Files.isRegularFile(FILE)&&Files.size(FILE)<16384){Data d=Settings.GSON.fromJson(Files.readString(FILE),Data.class);if(d!=null){query=d.query==null?"":d.query.substring(0,Math.min(96,d.query.length()));page=Math.max(0,Math.min(Settings.STYLES.length-1,d.page));}}}catch(Exception e){System.err.println("[TRASkin Effects] library state: "+e);}}
 static void save(String q,int p){query=q;page=Math.max(0,p);try{Files.createDirectories(FILE.getParent());Data d=new Data();d.query=query;d.page=page;Path tmp=FILE.resolveSibling(FILE.getFileName()+".tmp");Files.writeString(tmp,Settings.GSON.toJson(d));try{Files.move(tmp,FILE,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}catch(AtomicMoveNotSupportedException e){Files.move(tmp,FILE,StandardCopyOption.REPLACE_EXISTING);}}catch(Exception e){System.err.println("[TRASkin Effects] library state: "+e);}}
}
