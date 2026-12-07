package dev.traskin.importer;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.nio.charset.StandardCharsets;
public final class ImporterCheck {
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args)throws Exception{
  Path dir=Files.createTempDirectory("importer-test"),jar=dir.resolve("core.jar"),skins=Files.createDirectory(dir.resolve("traskins")),output=dir.resolve("output.jar");
  try(var out=new ZipOutputStream(Files.newOutputStream(jar))){SkinPacker.write(out,"fabric.mod.json","{\"id\":\"traskin\",\"version\":\"1.0.9\"}".getBytes(StandardCharsets.UTF_8));SkinPacker.write(out,"other.txt",new byte[]{1,2,3});}
  byte[] original=Files.readAllBytes(jar);ImageIO.write(new BufferedImage(64,64,BufferedImage.TYPE_INT_ARGB),"png",skins.resolve("NewYear.png").toFile());
  check(SkinPacker.pack(jar,skins,output).count()==1);check(Arrays.equals(original,Files.readAllBytes(jar)));
  try(var z=new ZipFile(output.toFile())){check(z.getEntry(SkinPacker.PREFIX+"NewYear.png")!=null);check(z.getEntry("other.txt")!=null);}
  Files.delete(skins.resolve("NewYear.png"));ImageIO.write(new BufferedImage(64,64,BufferedImage.TYPE_INT_ARGB),"png",skins.resolve("Winter.png").toFile());
  Path next=dir.resolve("next.jar");SkinPacker.pack(output,skins,next);try(var z=new ZipFile(next.toFile())){check(z.getEntry(SkinPacker.PREFIX+"NewYear.png")==null);check(z.getEntry(SkinPacker.PREFIX+"Winter.png")!=null);}
  ImageIO.write(new BufferedImage(32,32,BufferedImage.TYPE_INT_ARGB),"png",skins.resolve("Invalid.png").toFile());boolean rejected=false;try{SkinPacker.pack(jar,skins,next);}catch(java.io.IOException e){rejected=true;}check(rejected);
  System.out.println("ImporterCheck: embed, preserve original, replace embedded library, reject invalid PNG OK");
 }
}
