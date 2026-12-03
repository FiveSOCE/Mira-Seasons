package com.valkyria.seasons;
import java.io.*;
import java.nio.file.*;
import org.bukkit.configuration.file.YamlConfiguration;
public final class AtomicYaml {
 private AtomicYaml(){}
 public static void save(YamlConfiguration data,File file)throws IOException{
  Path p=file.toPath().toAbsolutePath();Files.createDirectories(p.getParent());
  Path t=Files.createTempFile(p.getParent(),p.getFileName().toString(),".tmp");
  try{
   try(FileOutputStream out=new FileOutputStream(t.toFile())){
    out.write(data.saveToString().getBytes(java.nio.charset.StandardCharsets.UTF_8));out.getFD().sync();
   }
   Files.move(t,p,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
  }finally{Files.deleteIfExists(t);}
 }
}
