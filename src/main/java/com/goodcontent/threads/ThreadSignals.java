package com.goodcontent.threads;
import com.goodcontent.threads.diagnostics.PlaytestDiagnostics;
import com.goodcontent.threads.diagnostics.PlaytestLog;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import com.goodcontent.hudnotifications.GameplayNotice;
import com.goodcontent.hudnotifications.GameplayNotices;
import com.goodcontent.hudnotifications.NoticeTheme;
import java.util.*;
/** Authoritative outcome ingress. A route matches one completed native effect, never setup. */
public final class ThreadSignals {
 private ThreadSignals(){}
 /** @deprecated A stable token identifying the committed operation is required; this overload cannot grant credit. */
 @Deprecated public static void emit(ServerPlayer player,String type,String value){emit(player,type,value,null,"");}
 public static void emit(ServerPlayer player,String type,String value,String correlation){emit(player,type,value,correlation,"");}
 public static void emit(ServerPlayer player,String type,String value,String correlation,String context){if(player!=null)emit(player.server,player.getUUID(),type,value,correlation,context);}
 public static void emit(MinecraftServer server,UUID owner,String type,String value,String correlation,String context){
  if(server==null||owner==null||type==null||!type.matches("[a-z0-9_]{1,32}")||value==null||value.length()>160||!ThreadPlayerState.validCorrelation(correlation) ){
   if(PlaytestDiagnostics.LOG.enabled("signals"))PlaytestDiagnostics.LOG.event("signals","thread.signal","server","rejected","invalid_envelope",null);return;
  }
  if(!server.isSameThread()){server.execute(()->emit(server,owner,type,value,correlation,context));
   if(PlaytestDiagnostics.LOG.enabled("signals"))PlaytestDiagnostics.LOG.event("signals","thread.signal","server","queued","server_dispatch_submitted",null);return;}
  var routes=matchingRoutes(type,value);
  if(routes.isEmpty()){
   if(PlaytestDiagnostics.LOG.enabled("signals"))PlaytestDiagnostics.LOG.event("signals","thread.signal","server","unchanged",SignalObservation.unchangedReason(false),null);return;
  }
  String detail=boundedContext(context);
  var state=ThreadPlayerState.get(server,owner);if(!enterCurrentGeneration(server,state))return;
  boolean changed=false;
  for(var entry:routes.entrySet())changed|=state.discover(entry.getKey(),entry.getValue(),correlation,detail,state.generation);
  if(!changed){if(PlaytestDiagnostics.LOG.enabled("signals"))PlaytestDiagnostics.LOG.event("signals","thread.signal","server","unchanged",SignalObservation.unchangedReason(true),null);return;}
  state.save(server,owner);
  if(PlaytestDiagnostics.LOG.enabled("signals"))PlaytestDiagnostics.LOG.event("signals","thread.credit","server","saved","state_backend_updated",()->PlaytestLog.fields("type",type,"generation",state.generation));
  var player=server.getPlayerList().getPlayer(owner);if(player!=null)deliver(player);
 }
 private record RouteEntry(String card,ThreadDefinition.Route route){}
 private static final class Routes {
  static final Map<String,List<RouteEntry>> BY_TYPE=build();
  private static Map<String,List<RouteEntry>> build(){
   var table=new LinkedHashMap<String,List<RouteEntry>>();
   for(var d:ThreadDefinitions.INSTANCE.all())for(var route:d.discoveryRoutes())
    table.computeIfAbsent(route.type(),unused->new ArrayList<>()).add(new RouteEntry(d.id(),route));
   table.replaceAll((ignored,entries)->List.copyOf(entries));return Map.copyOf(table);
  }
 }
 static boolean tracksType(String type){return Routes.BY_TYPE.containsKey(type);}
 static Map<String,String> matchingRoutes(String type,String value){
  var candidates=Routes.BY_TYPE.get(type);
  if(candidates==null)return Map.of();
  var routes=new LinkedHashMap<String,String>();
  for(var entry:candidates)if(matches(entry.route().value(),value))routes.putIfAbsent(entry.card(),entry.route().id());
  return routes;
 }
 public static boolean login(ServerPlayer player){
  var state=ThreadPlayerState.get(player);
  if(!enterCurrentGeneration(player.server,state))return false;
  state.save(player);deliver(player);return true;
 }
 private static boolean enterCurrentGeneration(MinecraftServer server,ThreadPlayerState state){
  if(!state.writable())return false;
  try{
   long current=ThreadPlayerState.currentGeneration(server);
   if(current<state.generation){state.suspendWrites();return false;} // a rolled-back world may not rewrite newer history
   state.enterGeneration(current);return true;
  }catch(IllegalStateException failure){
   if(!(failure.getCause() instanceof java.io.IOException))throw failure;
   state.suspendWrites();
   com.mojang.logging.LogUtils.getLogger().warn("Cannot load the current Threads generation",failure);return false;
  }
 }
 public static void deliver(ServerPlayer player){
  var state=ThreadPlayerState.get(player);
  if(!state.writable())return;
  int pending=state.pendingNotices.size();int notices=0;
  if(pending==0){ThreadNetwork.sync(player);return;}
  for(String id:state.pendingNotices){
   var d=ThreadDefinitions.INSTANCE.get(id);
   if(d==null)continue;
   boolean reminder=state.generationCounts.getOrDefault(id,0)>1;
   long generation=state.lastGeneration.getOrDefault(id,state.generation);
   GameplayNotices.send(player,new GameplayNotice("thread:"+id+":"+generation,NoticeTheme.THREADS,
    Component.translatable(reminder?"message.threads.thread_remembered":"message.threads.thread_discovered",d.title()),
    Component.translatable("message.threads.thread_reader_hint",Component.keybind("key.threads.open_reader")),
    d.aspect()==null?d.topic().color():d.aspect().color()));notices++;
  }
  ThreadNetwork.sync(player);
  state.pendingNotices.clear();state.save(player);
  final int submitted=notices;
  if(pending>0&&PlaytestDiagnostics.LOG.enabled("delivery"))PlaytestDiagnostics.LOG.event("delivery","thread.delivery","server","submitted",SignalObservation.deliveryReason(submitted),()->PlaytestLog.fields("pending_processed",pending,"notices_submitted",submitted,"generation",state.generation));
 }
 public static String boundedContext(String context){
  if(context==null)return "";
  if(context.length()<=256)return context;
  int end=Character.isHighSurrogate(context.charAt(255))?255:256;
  return context.substring(0,end);
 }
 private static boolean matches(String expected,String actual){if(expected.equals("*"))return true;return Arrays.asList(expected.split("\\|",-1)).contains(actual);}
}
