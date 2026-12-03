package com.valkyria.seasons;

import com.valkyria.seasons.api.SeasonResetHandler;
import com.valkyria.seasons.api.SeasonResetHandler.Target;
import org.bukkit.*;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import org.bukkit.plugin.*;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.*;
import java.util.*;

public final class ResetCoordinator implements Listener {
 private enum Phase { INITIAL, ACTIVE, MAINTENANCE, RESETTING, WAITING_FOR_WORLDS, FAILED, PREPARED }
 private final JavaPlugin plugin;
 private final File stateFile;
 private Phase phase;
 private String season;
 private final EnumSet<Target> completed=EnumSet.noneOf(Target.class);
 private String failure="";
 private boolean previewed;
 private final com.mira.core.api.MaintenanceService coreMaintenance;
 private boolean ownsMaintenance;
 private String maintenanceReason(){return "Season "+season+" ended. Preparing the next season.";}
 // Owning modules expose a narrow public method; no arbitrary commands or paths.
 private record Bridge(Plugin owner,Target target) implements SeasonResetHandler {
  public void validate(String id)throws Exception{owner.getClass().getMethod("validateSeasonReset",String.class,String.class).invoke(owner,target.name(),id);}
  public void reset(String id)throws Exception{owner.getClass().getMethod("resetSeasonData",String.class,String.class).invoke(owner,target.name(),id);}
 }
 public ResetCoordinator(JavaPlugin plugin, com.mira.core.api.MaintenanceService coreMaintenance){
  this.coreMaintenance=Objects.requireNonNull(coreMaintenance);
  this.plugin=plugin;stateFile=new File(plugin.getDataFolder(),"reset-state.yml");
  YamlConfiguration y=new YamlConfiguration();
  try{
   if(stateFile.exists())y.load(stateFile);
   phase=Phase.valueOf(y.getString("phase","INITIAL"));
   season=y.getString("season","");
   for(String t:y.getStringList("completed"))completed.add(Target.valueOf(t));
   failure=y.getString("failure","");
   ownsMaintenance=y.getBoolean("owns-core-maintenance",false);
   if(phase==Phase.RESETTING){phase=Phase.FAILED;failure="Interrupted reset; review handlers before retry.";}
  }catch(Exception e){phase=Phase.FAILED;season="";failure="Unreadable reset journal; administrator repair required.";}
  plugin.getServer().getPluginManager().registerEvents(this,plugin);
  if(maintenance())ensureCoreMaintenance();
  else releaseCoreMaintenance();
  Bukkit.getScheduler().runTaskTimer(plugin,()->{if(maintenance())ensureCoreMaintenance();},20L,20L);
 }
 private void persist(){
  YamlConfiguration y=new YamlConfiguration();y.set("phase",phase.name());y.set("season",season);
  y.set("completed",completed.stream().map(Enum::name).toList());y.set("failure",failure);y.set("owns-core-maintenance",ownsMaintenance);
  try{AtomicYaml.save(y,stateFile);}catch(IOException e){phase=Phase.FAILED;throw new IllegalStateException("Cannot persist reset journal",e);}
 }
 public boolean maintenance(){return phase==Phase.MAINTENANCE||phase==Phase.RESETTING||phase==Phase.WAITING_FOR_WORLDS||phase==Phase.FAILED||phase==Phase.PREPARED;}
 public boolean canStart(){return phase==Phase.INITIAL||phase==Phase.PREPARED;}
 private void ensureCoreMaintenance(){
  if(coreMaintenance.enabled())return;
  ownsMaintenance=true;persist();
  coreMaintenance.clearSchedule("ValkyriaSeasons");
  coreMaintenance.enable("ValkyriaSeasons",maintenanceReason());
 }
 private void releaseCoreMaintenance(){
  if(!ownsMaintenance)return;
  if(coreMaintenance.enabled()&&coreMaintenance.reason().orElse("").equals(maintenanceReason()))
   coreMaintenance.disable("ValkyriaSeasons");
  ownsMaintenance=false;persist();
 }
 public void started(){phase=Phase.ACTIVE;previewed=false;persist();releaseCoreMaintenance();}
 public void ended(String id){
  if(id.equals(season)&&maintenance()){ensureCoreMaintenance();return;}
  if(maintenance())throw new IllegalStateException("Another reset is already pending");
  season=id;phase=Phase.MAINTENANCE;completed.clear();failure="";previewed=false;persist();
  ensureCoreMaintenance();
 }
 @EventHandler(priority=EventPriority.HIGHEST)
 public void login(PlayerLoginEvent e){
  if(!maintenance())return;
  if(phase==Phase.RESETTING||phase==Phase.WAITING_FOR_WORLDS||phase==Phase.FAILED){
   e.disallow(PlayerLoginEvent.Result.KICK_OTHER,"Season reset in progress or requires recovery.");return;
  }
  // Core owns ordinary maintenance access and MOTD. Fail closed if it was manually disabled.
  if(!coreMaintenance.enabled())e.disallow(PlayerLoginEvent.Result.KICK_OTHER,"Season maintenance is being restored.");
 }
 private static boolean world(Target t){return t==Target.OVERWORLD||t==Target.NETHER||t==Target.END;}
 private Plugin worlds(){
  Plugin w=Bukkit.getPluginManager().getPlugin("ValkyriaWorlds");
  if(w==null||!w.isEnabled())throw new IllegalStateException("ValkyriaWorlds unavailable");
  return w;
 }
 private boolean worldComplete()throws Exception{
  Plugin w=worlds();
  return Boolean.TRUE.equals(w.getClass().getMethod("seasonRestoreComplete",String.class).invoke(w,season));
 }
 private void requestWorlds()throws Exception{
  Plugin w=worlds();
  w.getClass().getMethod("requestSeasonRestore",String.class).invoke(w,season);
 }
 private Map<Target,SeasonResetHandler> handlers(){
  Map<Target,SeasonResetHandler> out=new EnumMap<>(Target.class);
  for(RegisteredServiceProvider<SeasonResetHandler> reg:Bukkit.getServicesManager().getRegistrations(SeasonResetHandler.class)){
   SeasonResetHandler h=reg.getProvider();Target t=h.target();
   if(t==null||!reg.getPlugin().isEnabled()||!t.owner().equals(reg.getPlugin().getName()))continue;
   if(out.putIfAbsent(t,h)!=null)throw new IllegalStateException("Duplicate handler for "+t);
  }
  for(Target t:Target.values())if(!out.containsKey(t)){
   Plugin owner=Bukkit.getPluginManager().getPlugin(t.owner());
   if(owner==null||!owner.isEnabled())continue;
   try{owner.getClass().getMethod("validateSeasonReset",String.class,String.class);owner.getClass().getMethod("resetSeasonData",String.class,String.class);out.put(t,new Bridge(owner,t));}catch(NoSuchMethodException ignored){}
  }
  return out;
 }
 public boolean command(CommandSender s,String[] a){
  String cmd=a[0].toLowerCase(Locale.ROOT);
  if(cmd.equals("status")){
   s.sendMessage("Season reset: "+phase+" | "+season+" | completed "+completed.size()+"/"+Target.values().length);
   if(!failure.isBlank())s.sendMessage("Failure: "+failure);return true;
  }
  if(!cmd.equals("reset"))return false;
  if(a.length!=2){s.sendMessage("/season reset preview | confirm");return true;}
  if(!maintenance()||phase==Phase.PREPARED||phase==Phase.RESETTING||season.isBlank()){s.sendMessage("No eligible ended season.");return true;}
  try{
   Map<Target,SeasonResetHandler> handlers=handlers();
   if(a[1].equalsIgnoreCase("preview")){
    for(Target t:Target.values())s.sendMessage(t+" ("+t.owner()+"): "+(completed.contains(t)?"DONE":handlers.containsKey(t)?"READY TO VALIDATE":"MISSING HANDLER"));
    previewed=true;return true;
   }
   if(!a[1].equalsIgnoreCase("confirm")||!previewed){s.sendMessage("Run /season reset preview first.");return true;}
   previewed=false;
   if(!(s instanceof org.bukkit.command.ConsoleCommandSender)){s.sendMessage("Run confirmation from the server console during maintenance.");return true;}
   if(!Bukkit.getOnlinePlayers().isEmpty()){s.sendMessage("All players, including maintenance bypass users, must disconnect before confirmation. Run preview again when empty.");return true;}
   ensureCoreMaintenance();
   for(Target t:Target.values())if(!completed.contains(t)){
    if(!handlers.containsKey(t))throw new IllegalStateException("Missing handler: "+t);
    handlers.get(t).validate(season);
   }
   phase=Phase.RESETTING;failure="";persist();
   for(Target t:Target.values())if(!completed.contains(t)){
    if(world(t)&&!worldComplete()){
     phase=Phase.WAITING_FOR_WORLDS;persist();
     requestWorlds();
     s.sendMessage("World restoration requested. Run the offline helper season-restore after shutdown; restart and repeat preview/confirm.");
     return true;
    }
    handlers.get(t).reset(season);
    completed.add(t);persist();
   }
   phase=Phase.PREPARED;persist();s.sendMessage("Season reset completed. Use /season start <id> <duration>.");
  }catch(Exception e){
   phase=Phase.FAILED;failure=e.toString();
   try{persist();}catch(Exception ignored){}
   plugin.getLogger().log(java.util.logging.Level.SEVERE,"Season reset blocked",e);s.sendMessage("Reset blocked: "+failure);
  }
  return true;
 }
}
