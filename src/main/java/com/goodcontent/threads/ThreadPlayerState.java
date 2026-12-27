package com.goodcontent.threads;

import com.goodcontent.threads.compat.goodcontent.WorldLifecycleThreads;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.fml.ModList;
import java.io.IOException;
import java.util.*;

/** Discovery history is scoped to a server/lineage, never to a process-global player UUID. */
public final class ThreadPlayerState {
 private static final ResourceLocation LINEAGE_KEY=new ResourceLocation("threads","threads");
 private static final Map<MinecraftServer,Map<UUID,ThreadPlayerState>> CACHE=new WeakHashMap<>();
 public final Set<String> known=new LinkedHashSet<>(),unread=new LinkedHashSet<>(),discovered=new LinkedHashSet<>(),pendingNotices=new LinkedHashSet<>();
 public final Map<String,Integer> generationCounts=new HashMap<>();
 public final Map<String,Long> firstGeneration=new HashMap<>(),lastGeneration=new HashMap<>(),discoveryOrder=new HashMap<>();
 public final Map<String,String> contexts=new HashMap<>();
 private final Set<String> outcomes=new LinkedHashSet<>();
 public long generation;
 private long nextOrder;
 private boolean writable=true;

 public static ThreadPlayerState get(ServerPlayer player){return get(player.server,player.getUUID());}
 public static ThreadPlayerState get(MinecraftServer server,UUID player){return CACHE.computeIfAbsent(server,s->new HashMap<>()).computeIfAbsent(player,id->load(server,id));}
 private static ThreadPlayerState load(MinecraftServer server,UUID player){
  try {
   var state=fromTag(read(server,player));
   if(!state.writable)com.mojang.logging.LogUtils.getLogger().warn("Threads discovery data uses an unsupported schema; leaving it unchanged");
   return state;
  }catch(IOException failure){
   com.mojang.logging.LogUtils.getLogger().warn("Could not load Threads discovery data; leaving it unchanged",failure);
   var state=new ThreadPlayerState();state.writable=false;return state;
  }
 }
 public boolean writable(){return writable;}
 void suspendWrites(){writable=false;}
 public static void forget(ServerPlayer player){var cache=CACHE.get(player.server);if(cache!=null)cache.remove(player.getUUID());}
 public static long currentGeneration(MinecraftServer server){if(!ModList.get().isLoaded("lineage"))return 0;try{return WorldLifecycleThreads.generation(server);}catch(IOException e){throw new IllegalStateException("Cannot read lineage generation",e);}}
 public boolean discover(String id,String route,String correlation,String context,long atGeneration){
  if(!writable||!ThreadDefinitions.INSTANCE.contains(id)||!validCorrelation(correlation)||atGeneration!=generation||discovered.contains(id))return false;
  String outcome=id+":"+correlation;
  if(!outcomes.add(outcome))return false;
  boolean first=known.add(id);discovered.add(id);pendingNotices.add(id);
  if(first){unread.add(id);if(nextOrder==Long.MAX_VALUE)compactOrder();discoveryOrder.put(id,++nextOrder);}
  generationCounts.merge(id,1,(old,one)->old==Integer.MAX_VALUE?old:old+1);firstGeneration.putIfAbsent(id,generation);lastGeneration.put(id,generation);
  if(context!=null&&!context.isBlank())contexts.put(id,ThreadSignals.boundedContext(context));
  return true;
 }
 public boolean markRead(String id){return writable&&known.contains(id)&&unread.remove(id);}
 public void enterGeneration(long next){if(!writable||next==generation)return;if(next<generation)throw new IllegalArgumentException("Cannot rewind lineage generation");generation=next;discovered.clear();outcomes.clear();}
 static ThreadPlayerState fromTag(Tag raw){
  var s=new ThreadPlayerState();
  if(raw==null||raw instanceof CompoundTag empty&&empty.isEmpty())return s;
  if(!(raw instanceof CompoundTag root)||!root.contains("schema",Tag.TAG_INT)||root.getInt("schema")!=1){s.writable=false;return s;}
  s.generation=Math.max(0,root.getLong("generation"));s.nextOrder=Math.max(0,root.getLong("nextOrder"));
  readSet(root,"known",s.known);readSet(root,"unread",s.unread);s.unread.retainAll(s.known);
  readSet(root,"discovered",s.discovered);s.discovered.retainAll(s.known);readSet(root,"pendingNotices",s.pendingNotices);s.pendingNotices.retainAll(s.known);
  for(String id:s.known){s.generationCounts.put(id,Math.max(1,root.getCompound("generationCounts").getInt(id)));s.firstGeneration.put(id,Math.max(0,root.getCompound("firstGeneration").getLong(id)));s.lastGeneration.put(id,Math.max(0,root.getCompound("lastGeneration").getLong(id)));long order=Math.max(1,root.getCompound("discoveryOrder").getLong(id));s.discoveryOrder.put(id,order);s.nextOrder=Math.max(s.nextOrder,order);String context=root.getCompound("contexts").getString(id);if(context.length()<=256)s.contexts.put(id,context);}
  root.getList("outcomes",Tag.TAG_STRING).stream().map(Tag::getAsString).filter(v->{int split=v.indexOf(':');return split>0&&v.length()<=177&&s.discovered.contains(v.substring(0,split));}).limit(ThreadArt.IDS.size()).forEach(s.outcomes::add);
  if(s.nextOrder==Long.MAX_VALUE||new HashSet<>(s.discoveryOrder.values()).size()!=s.discoveryOrder.size())s.compactOrder();
  return s;
 }
 private void compactOrder(){
  var ids=known.stream().filter(discoveryOrder::containsKey)
   .sorted(Comparator.<String>comparingLong(discoveryOrder::get).thenComparing(Comparator.naturalOrder())).toList();
  nextOrder=0;for(String id:ids)discoveryOrder.put(id,++nextOrder);
 }
 CompoundTag toTag(){var root=new CompoundTag();root.putInt("schema",1);root.putLong("generation",generation);root.putLong("nextOrder",nextOrder);root.put("known",strings(known));root.put("unread",strings(unread));root.put("discovered",strings(discovered));root.put("pendingNotices",strings(pendingNotices));root.put("outcomes",strings(outcomes));var counts=new CompoundTag();generationCounts.forEach(counts::putInt);root.put("generationCounts",counts);root.put("firstGeneration",longs(firstGeneration));root.put("lastGeneration",longs(lastGeneration));root.put("discoveryOrder",longs(discoveryOrder));var context=new CompoundTag();contexts.forEach(context::putString);root.put("contexts",context);return root;}
 public void save(ServerPlayer player){save(player.server,player.getUUID());}
 public void save(MinecraftServer server,UUID player){persist(root->{if(ModList.get().isLoaded("lineage")){try{WorldLifecycleThreads.writePlayerData(server,LINEAGE_KEY,player,root);return;}catch(IOException e){throw new IllegalStateException("Cannot save lineage discoveries",e);}}var data=worldData(server);data.players.put(player.toString(),root);data.setDirty();});}
 void persist(java.util.function.Consumer<CompoundTag> writer){if(writable)writer.accept(toTag());}
 private static Tag read(MinecraftServer server,UUID player)throws IOException{if(ModList.get().isLoaded("lineage"))return WorldLifecycleThreads.readPlayerData(server,LINEAGE_KEY,player);var data=worldData(server);return data.unreadable==null?data.players.get(player.toString()):StringTag.valueOf("unreadable");}
 private static WorldData worldData(MinecraftServer server){return server.overworld().getDataStorage().computeIfAbsent(WorldData::new,WorldData::new,"threads_discoveries");}
 private static final class WorldData extends SavedData {
  private final CompoundTag players,unreadable;
  WorldData(){players=new CompoundTag();unreadable=null;}
  WorldData(CompoundTag tag){players=tag.getCompound("players");unreadable=tag.contains("players",Tag.TAG_COMPOUND)?null:tag.copy();}
  @Override public CompoundTag save(CompoundTag tag){if(unreadable!=null)return unreadable.copy();tag.put("players",players);return tag;}
 }
 private static void readSet(CompoundTag tag,String key,Set<String> out){tag.getList(key,Tag.TAG_STRING).stream().map(Tag::getAsString).filter(ThreadDefinitions.INSTANCE::contains).forEach(out::add);}
 private static ListTag strings(Collection<String> values){var list=new ListTag();values.forEach(v->list.add(StringTag.valueOf(v)));return list;}
 private static CompoundTag longs(Map<String,Long> values){var out=new CompoundTag();values.forEach(out::putLong);return out;}
 public static boolean validCorrelation(String value){return value!=null&&!value.isBlank()&&value.length()<=128&&value.chars().allMatch(c->c>=0x21&&c<=0x7e);}
}
