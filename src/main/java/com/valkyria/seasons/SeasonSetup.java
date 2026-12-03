package com.valkyria.seasons;

import org.bukkit.plugin.java.JavaPlugin;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Properties;

public final class SeasonSetup {
 private SeasonSetup(){}
 private static final String VERSION="1";
 private static final String SETUP="""
 # VALKYRIA SEASONS - REQUIRED SETUP ACKNOWLEDGEMENT
 # This is a plugin safety acknowledgement, not the Minecraft EULA.
 # Before accepting:
 # 1. Fully stop the server. Create and verify a complete recovery backup of
 #    the server, including worlds, plugin data and external databases.
 # 2. Keep a separate pristine copy of the seasonal map outside the live world.
 #    Include all intended dimensions, permanent structures and spawn.
 # 3. Identify permanent worlds and protect current player records, UUIDs,
 #    ranks, LuckPerms, ResetVault, purchases, cosmetics, punishments,
 #    staff data, configs, lifetime statistics and season history.
 # 4. Configure the Core economy reset scope and Warps classifications.
 #    Test all owning-plugin reset handlers on a disposable staging server.
 # 5. Manual restoration requires a stopped server and file manager access.
 #    Automatic restoration requires ValkyriaWorlds and its offline helper.
 #    Never overwrite live player records with those from an old map.
 # 6. Read the generated RESET-GUIDE.txt at season end. Reset is destructive
 #    to seasonal data. Acknowledgement is not proof of a verified backup.
 # After completing the requirements, set accepted=true and restart.
 setup-version=1
 accepted=false
 """;
 public static boolean accepted(JavaPlugin plugin){
  Path file=plugin.getDataFolder().toPath().resolve("season-setup.properties");
  try{
   Files.createDirectories(file.getParent());
   if(!Files.exists(file,LinkOption.NOFOLLOW_LINKS))Files.writeString(file,SETUP,StandardCharsets.UTF_8,StandardOpenOption.CREATE_NEW);
   if(!Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS))throw new IOException("Not a regular setup file");
   Properties p=new Properties();
   try(Reader in=Files.newBufferedReader(file,StandardCharsets.UTF_8)){p.load(in);}
   if(VERSION.equals(p.getProperty("setup-version"))&&"true".equals(p.getProperty("accepted")))return true;
  }catch(Exception e){plugin.getLogger().severe("Cannot read setup acknowledgement: "+e.getMessage());}
  plugin.getLogger().severe("VALKYRIA SEASONS: SETUP REQUIRED - SERVER STOPPING");
  for(String line:SETUP.lines().toList())plugin.getLogger().severe(line);
  plugin.getLogger().severe("Read "+file+" and set accepted=true only after completing setup. Restart manually.");
  return false;
 }
 public static void resetGuide(JavaPlugin plugin,String season,String mode)throws IOException{
  String common="""
  VALKYRIA SEASONS - SEASON RESET GUIDE
  Ended season: %s
  World restoration mode: %s

  Maintenance is active. Do not disable it or reopen the server early.
  1. Ensure a verified recovery backup and a separate pristine master map exist.
     Stop the server for consistent backups; restart in maintenance.
     Include plugin databases, external databases and current permanent records.
  2. Record winners before season end. Disconnect all players including staff.
  3. Console: season reset preview
     Review the fixed allowlist and resolve missing handlers and configuration.
     Core economy scope and player-created warp classifications must be set.
  4. Console: season reset confirm
     This destructively resets the allowed seasonal plugin/player data.
     Offline inventory and XP clearing may be deferred until players next join.
     Never restore old plugin data over the completed seasonal reset.
  """.formatted(season,mode);
  String manual="""
  5. Wait for WAITING_FOR_WORLDS in season status. Stop the server completely
     using the hosting panel and disable any automatic restart during file work.
  6. Restore ONLY the intended seasonal map from the pristine copy.
     Paper 26.1+: under the configured level-name, replace intended vanilla
     dimension map data from dimensions/minecraft/overworld, the_nether,
     and the_end. Preserve current players/, level.dat, world identifiers,
     paper-world.yml and permanent/custom dimensions. Do not copy old player
     records, session.lock or configs. Keep retired map data for recovery.
     Older Paper: restore the explicit standalone seasonal world map data;
     preserve playerdata, stats, advancements, uid.dat and paper-world.yml.
     Verify version, world identity, seed, dimension layout and spawn match.
     If uncertain which files are safe to replace, stop and obtain assistance.
  7. Restart in maintenance. Check startup logs. Console:
     season reset worlds confirm %s
     This records your attestation, not independent verification of map files.
     A restart after the pending manual reset is mandatory.
  8. Inspect the restored map using Core maintenance bypass access.
     Check spawn, all dimensions, permanent data and reset results.
     Only then run season start <new-id> <duration> [display name].
  """.formatted(season);
  String automatic="""
  5. ValkyriaWorlds requests shutdown. With the server fully stopped, use its
     guarded offline helper: java -jar plugins/ValkyriaWorlds_1.21.11-26.3.jar . season-restore
  6. Restart with the guarded launcher, run season reset preview and confirm
     again to verify the receipt. Inspect restored maps and permanent data.
  7. Run season start <new-id> <duration> [display name] only after verification.
  """;
  String guide=common+("manual".equals(mode)?manual:automatic)+"""
  
  PROTECTED: LuckPerms, ranks, entitlements, ResetVault, cosmetics, tags,
  punishments, reports, staff permissions, configs, lifetime stats and history.
  If anything fails, keep maintenance active and review the reset journal.
  Never delete reset-state.yml or bypass the pending reset to reopen the server.
  """;
  Path file=plugin.getDataFolder().toPath().resolve("RESET-GUIDE.txt");
  Files.createDirectories(file.getParent());
  Path tmp=Files.createTempFile(file.getParent(),"reset-guide-",".tmp");
  try{Files.writeString(tmp,guide,StandardCharsets.UTF_8);Files.move(tmp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}finally{Files.deleteIfExists(tmp);}
  plugin.getLogger().warning("Season reset guide: "+file);
  for(String line:guide.lines().toList())plugin.getLogger().info(line);
 }
}
