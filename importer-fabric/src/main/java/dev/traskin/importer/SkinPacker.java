package dev.traskin.importer;
import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;
import javax.imageio.*;
import javax.imageio.stream.ImageInputStream;
import com.google.gson.JsonParser;
final class SkinPacker{
 static final String PREFIX="assets/traskin/traskins/";
 record Result(int count){}
 static Result pack(Path original,Path folder,Path output)throws IOException{
  if(!Files.isRegularFile(original)||!Files.isDirectory(folder))throw new IOException("Не найден JAR или папка traskins");
  if(Files.exists(output)&&Files.isSameFile(original,output)||original.toAbsolutePath().normalize().equals(output.toAbsolutePath().normalize()))throw new IOException("Нельзя перезаписать загруженный мод");
  var skins=new TreeMap<String,byte[]>();
  try(var files=Files.list(folder)){
   for(Path p:files.sorted().toList()){
    if(!Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS))continue;
    String n=p.getFileName().toString();if(!n.toLowerCase(Locale.ROOT).endsWith(".png"))continue;
    if(!n.matches("[A-Za-z0-9_-]{1,64}\\.png")||Files.size(p)>65536)throw new IOException("Недопустимый скин: "+n);
    byte[] b;try(var in=Files.newInputStream(p)){b=in.readNBytes(65537);}
    if(!valid(b))throw new IOException("Нужен PNG 64x64 до 64 КиБ: "+n);
    skins.put(n.substring(0,n.length()-4),b);
    if(skins.size()>2048)throw new IOException("Лимит 2048 скинов");
   }
  }
  if(skins.isEmpty())throw new IOException("Нет PNG для импорта");
  Files.createDirectories(output.toAbsolutePath().getParent());Path tmp=Files.createTempFile(output.toAbsolutePath().getParent(),"traskin-",".tmp");
  try{
   try(ZipFile in=new ZipFile(original.toFile())){
    var metadata=in.getEntry("fabric.mod.json");if(metadata==null)throw new IOException("Не Fabric-мод");
    try(var r=new InputStreamReader(in.getInputStream(metadata),StandardCharsets.UTF_8)){
     var meta=JsonParser.parseReader(r).getAsJsonObject();if(!"traskin".equals(meta.get("id").getAsString())||!"1.0.9".equals(meta.get("version").getAsString()))throw new IOException("Требуется TRASkin 1.0.9");
    }
    try(var out=new ZipOutputStream(Files.newOutputStream(tmp))){
     var entries=in.entries();var names=new HashSet<String>();
     while(entries.hasMoreElements()){
      ZipEntry e=entries.nextElement();String n=e.getName(),upper=n.toUpperCase(Locale.ROOT);
      if(upper.startsWith("META-INF/")&&(upper.endsWith(".SF")||upper.endsWith(".RSA")||upper.endsWith(".DSA")||upper.endsWith(".EC")))throw new IOException("Подписанный JAR не поддерживается");
      if(n.startsWith(PREFIX))continue;if(!names.add(n))throw new IOException("Повтор записи JAR");
      out.putNextEntry(new ZipEntry(n));if(!e.isDirectory())try(var stream=in.getInputStream(e)){stream.transferTo(out);}out.closeEntry();
     }
     for(var e:skins.entrySet())write(out,PREFIX+e.getKey()+".png",e.getValue());
     write(out,PREFIX+"index.txt",String.join("\n",skins.keySet()).getBytes(StandardCharsets.UTF_8));
    }
   }
   try(ZipFile verify=new ZipFile(tmp.toFile())){for(var e:skins.entrySet()){try(var in=verify.getInputStream(verify.getEntry(PREFIX+e.getKey()+".png"))){if(!Arrays.equals(in.readAllBytes(),e.getValue()))throw new IOException("Проверка PNG не пройдена");}}}
   try{Files.move(tmp,output,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(tmp,output,StandardCopyOption.REPLACE_EXISTING);}
   return new Result(skins.size());
  }finally{Files.deleteIfExists(tmp);}
 }
 static void write(ZipOutputStream out,String n,byte[] b)throws IOException{out.putNextEntry(new ZipEntry(n));out.write(b);out.closeEntry();}
 static boolean valid(byte[] b)throws IOException{
  if(b.length>65536)return false;
  try(ImageInputStream in=ImageIO.createImageInputStream(new ByteArrayInputStream(b))){if(in==null)return false;var it=ImageIO.getImageReaders(in);if(!it.hasNext())return false;var r=it.next();try{r.setInput(in);return r.getFormatName().equalsIgnoreCase("png")&&r.getWidth(0)==64&&r.getHeight(0)==64&&r.read(0)!=null;}finally{r.dispose();}}
 }
}
