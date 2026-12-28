package com.goodcontent.threads;

import com.google.gson.JsonParser;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

final class ThreadContractsTest {
 private String id(){return ThreadArt.IDS.get(0);}
 @Test void catalogueDefinesEightCompleteExplanationsWithUniqueGlobalOrder(){
  assertEquals(8,ThreadArt.IDS.size());var orders=new HashSet<Integer>();var topics=new HashSet<ThreadTopic>();
  assertFalse(ThreadArt.BY_ID.containsKey("find_recipes_in_emi"));
  var sharp=ThreadArt.BY_ID.get("sharp_edge");assertEquals("onboarding_elapsed",sharp.discoveryRoutes().get(0).type());assertEquals("active_30_seconds",sharp.discoveryRoutes().get(0).value());
  var axe=ThreadArt.BY_ID.get("first_hand_axe");assertEquals("knapped_shard_acquired",axe.discoveryRoutes().get(0).type());assertEquals(6,axe.recipeItems().size());assertTrue(axe.recipeItems().stream().allMatch(ThreadRecipeReference::recipe));
  assertFalse(ThreadArt.BY_ID.get("make_backpack").cause().matches(".*\\b[0-9]+\\b.*"));
  for(var d:ThreadArt.BY_ID.values()){assertTrue(orders.add(d.order()));topics.add(d.topic());assertFalse(d.shortTitle().isBlank());assertTrue(d.shortTitle().length()<=24);assertFalse(d.event().isBlank());assertFalse(d.cause().isBlank());assertFalse(d.action().isBlank());assertFalse(d.discoveryRoutes().isEmpty());assertTrue(d.discoveryRoutes().stream().allMatch(r->!r.producer().isBlank()));}
  assertEquals(Set.of(1,2,3,4,5,10,23,44),orders);assertEquals(Set.of(ThreadTopic.WORLD,ThreadTopic.MATERIALS,ThreadTopic.TRAVEL),topics);
 }
 @Test void retiredHazardsLessonsAndDependencyStayAbsent()throws Exception{
  var root=JsonParser.parseString(Files.readString(Path.of("src/main/resources/data/threads/threads/catalogue.json"))).getAsJsonObject();
  var source=Files.readString(Path.of("src/main/java/com/goodcontent/threads/ProviderHooks.java"));
  var metadata=Files.readString(Path.of("src/main/resources/META-INF/mods.toml"));
  var build=Files.readString(Path.of("build.gradle.kts"));
  for(var id:List.of("gas_pollution","radioactive_disturbance","radiogenic_heat")){
   assertFalse(ThreadArt.BY_ID.containsKey(id),id);
   assertFalse(root.getAsJsonArray("threads").toString().contains("\""+id+"\""),id);
   assertFalse(Files.exists(Path.of("src/main/resources/assets/threads/textures/item/thread_cards/"+id+".png")),id);
  }
  assertFalse(source.contains("ChemicalDiscoveryThreads.class"));
  assertFalse(metadata.contains("better_chemlib_hazards"));
  assertFalse(build.contains("better-chemlib-hazards"));
  var codec=Files.readString(Path.of("src/main/java/com/goodcontent/threads/compat/goodcontent/ChemicalDiscoveryThreads.java"));
  assertTrue(codec.contains("class Sources extends SavedData"));
  assertFalse(codec.contains("ChemicalOutcomeEvent"));
  assertFalse(codec.contains("@SubscribeEvent"));
 }
 @Test void retiredRatlantisAndFollowupThreadsStayAbsent()throws Exception{
  assertFalse(ThreadArt.BY_ID.containsKey("ratlantis_starts_logistics"));
  assertFalse(ThreadArt.BY_ID.containsKey("ratlantis_below_islands"));
  assertFalse(ThreadArt.BY_ID.containsKey("meteor_starts_logistics"));
  assertFalse(ThreadArt.BY_ID.containsKey("overworld_rat_ecology"));
  assertFalse(Files.readString(Path.of("src/main/resources/data/threads/threads/catalogue.json"))
      .contains("better_ratlantis_logistics"));
 }
 @Test void definitionRejectsEmptyExplanationOrNoOutcomeRoutes()throws Exception{
  var root=JsonParser.parseString(Files.readString(Path.of("src/main/resources/data/threads/threads/catalogue.json"))).getAsJsonObject();
  var row=root.getAsJsonArray("threads").get(0).getAsJsonObject().deepCopy();row.addProperty("cause","");assertThrows(IllegalArgumentException.class,()->ThreadDefinition.parse(row));
  var missing=root.getAsJsonArray("threads").get(0).getAsJsonObject().deepCopy();missing.getAsJsonArray("discovery_routes").remove(0);assertThrows(IllegalArgumentException.class,()->ThreadDefinition.parse(missing));
 }
 @Test void routeValuesMustBeAuthoredAndPreviewsUseCanonicalIdentity() throws Exception {
  var root=JsonParser.parseString(Files.readString(Path.of("src/main/resources/data/threads/threads/catalogue.json"))).getAsJsonObject();
  var row=root.getAsJsonArray("threads").get(0).getAsJsonObject().deepCopy();
  var route=row.getAsJsonArray("discovery_routes").get(0).getAsJsonObject();
  route.remove("value");
  assertThrows(IllegalArgumentException.class,()->ThreadDefinition.parse(row));
  route.addProperty("value",false);
  assertThrows(IllegalArgumentException.class,()->ThreadDefinition.parse(row));
  route.addProperty("value","entered");
  row.add("recipe_items",JsonParser.parseString("[\"stone\", \"minecraft:stone\"]"));
  assertThrows(IllegalArgumentException.class,()->ThreadDefinition.parse(row));
  assertEquals(new ThreadRecipeReference("minecraft:stone",false),new ThreadRecipeReference("stone",false));
  assertThrows(IllegalArgumentException.class,()->new ThreadRecipeReference("a".repeat(119),false));
  assertDoesNotThrow(()->ThreadPacketValidation.resource("threads:art", "art"));
  assertThrows(IllegalArgumentException.class,()->ThreadPacketValidation.resource("", "art"));
  assertThrows(IllegalArgumentException.class,()->ThreadPacketValidation.resource("threads:", "art"));
 }
 @Test void shutdownCheckpointSerializesConnectedTimeWithoutLogout(){
  var data=new CompoundTag();var timer=OnboardingTimer.restore(data);
  for(int i=0;i<500;i++)assertFalse(timer.tick(false));
  for(int i=0;i<20;i++)assertFalse(timer.tick(true));
  timer.checkpoint(data);
  var restored=OnboardingTimer.restore(data.copy());
  assertEquals(100,restored.remaining());
  for(int i=0;i<99;i++)assertFalse(restored.tick(false));
  assertTrue(restored.tick(false));assertFalse(restored.tick(false));
 }
 @Test void confirmedDormantHooksHaveNoRegistrationOrPackagedRoute() throws Exception {
  var dir=Path.of("src/main/java/com/goodcontent/threads");
  var hooks=Files.readString(dir.resolve("ProviderHooks.java"));
  var lifecycle=Files.readString(dir.resolve("ThreadEvents.java"));
  for(String disabled:List.of("SereneSeasonsThreads","CreatingSpaceThreads","TrainFuelThreads","WirelessReceiptThreads","TransmissionLossThreads","RelicsThreads","ArsNouveauThreads","WeatherTwoThreads"))
   assertFalse(hooks.contains(disabled),disabled);
  for(String disabled:List.of("LivingChangeTargetEvent","LivingDamageEvent","HostileCollision","CreatingSpaceThreads"))
   assertFalse(lifecycle.contains(disabled),disabled);
  var mixins=Files.readString(Path.of("src/main/resources/threads.mixins.json"));
  for(String disabled:List.of("DynamicTreeFellingMixin","GoetySpellResultMixin","ArsUpdateCasterMixin"))assertFalse(mixins.contains(disabled),disabled);
  for(String kept:List.of("CreatePressOutcomeMixin","Ae2CraftingCpuMixin","TinkerAlloyMixin"))assertTrue(mixins.contains(kept),kept);
  var routes=ThreadArt.BY_ID.values().stream().flatMap(d->d.discoveryRoutes().stream()).map(ThreadDefinition.Route::type).toList();
  for(String disabled:List.of("hostile_collision","train_fuel","wireless_message","transmission","tree_felled","soul_work"))assertFalse(routes.contains(disabled),disabled);
 }
 @Test void oneOutcomeCompletesTeachingAndCountsOnlyOncePerGeneration(){
  var s=new ThreadPlayerState();assertTrue(s.discover(id(),"native","job:1","Iron ingot",0));
  assertTrue(s.known.contains(id()));assertTrue(s.unread.contains(id()));assertTrue(s.discovered.contains(id()));assertEquals(1,s.generationCounts.get(id()));
  assertFalse(s.discover(id(),"native","job:1","Iron ingot",0));assertFalse(s.discover(id(),"native","job:2","Gold ingot",0));assertEquals(1,s.generationCounts.get(id()));
 }
 @Test void successorCreditsKnownCardWithoutMakingItUnread(){
  var s=new ThreadPlayerState();s.discover(id(),"native","job:1","",0);s.markRead(id());s.enterGeneration(1);
  assertTrue(s.known.contains(id()));assertFalse(s.discovered.contains(id()));assertTrue(s.discover(id(),"native","job:2","",1));
  assertFalse(s.unread.contains(id()));assertEquals(2,s.generationCounts.get(id()));assertEquals(0L,s.firstGeneration.get(id()));assertEquals(1L,s.lastGeneration.get(id()));assertEquals(1,s.known.size());
 }
 @Test void discoveryHistoryAndPendingOfflineNoticeSurviveReload(){
  var s=new ThreadPlayerState();s.discover(id(),"native","job:1","Machine finished",0);s.markRead(id());
  var restored=ThreadPlayerState.fromTag(s.toTag());assertEquals(s.known,restored.known);assertEquals(s.unread,restored.unread);assertEquals(s.pendingNotices,restored.pendingNotices);assertEquals(s.contexts,restored.contexts);assertEquals(s.discoveryOrder,restored.discoveryOrder);assertFalse(restored.discover(id(),"native","job:1","",0));
 }
 @Test void generationsDoNotResetOnSameGenerationOrAcceptEarlierEvents(){
  var s=new ThreadPlayerState();s.enterGeneration(4);s.discover(id(),"native","job:1","",4);s.enterGeneration(4);assertTrue(s.discovered.contains(id()));assertFalse(s.discover(ThreadArt.IDS.get(1),"native","job:2","",3));assertThrows(IllegalArgumentException.class,()->s.enterGeneration(3));
 }
 @Test void oldSchemaIsNotMigratedAndIndependentStateSharesNothing(){
  var legacy=new CompoundTag();legacy.putInt("schema",4);assertTrue(ThreadPlayerState.fromTag(legacy).known.isEmpty());var a=new ThreadPlayerState();var b=new ThreadPlayerState();a.discover(id(),"native","job:1","",0);assertTrue(b.known.isEmpty());
 }
 @Test void unsupportedPlayerRowsNeverReachEitherPersistenceWriter(){
  for(var raw:List.<net.minecraft.nbt.Tag>of(net.minecraft.nbt.StringTag.valueOf("foreign"),futureSchema())){
   var state=ThreadPlayerState.fromTag(raw);assertFalse(state.writable());
   state.enterGeneration(2);assertFalse(state.discover(id(),"native","job:1","",0));assertFalse(state.markRead(id()));
   state.persist(tag->fail("unreadable row would be overwritten"));
  }
  var fresh=ThreadPlayerState.fromTag(null);assertTrue(fresh.writable());
  fresh.persist(tag->assertEquals(1,tag.getInt("schema")));
 }
 private static CompoundTag futureSchema(){var tag=new CompoundTag();tag.putInt("schema",9);tag.putString("future","keep");return tag;}
 @Test void exhaustedSavedCountersRetainOrderAndCannotWrapOnDiscovery(){
  var state=new ThreadPlayerState();var first=ThreadArt.IDS.get(0);var second=ThreadArt.IDS.get(1);var third=ThreadArt.IDS.get(2);
  assertTrue(state.discover(first,"native","job:1","",0));assertTrue(state.discover(second,"native","job:2","",0));
  var tag=state.toTag();tag.putLong("nextOrder",Long.MAX_VALUE);
  tag.getCompound("discoveryOrder").putLong(first,Long.MAX_VALUE-2);
  tag.getCompound("discoveryOrder").putLong(second,Long.MAX_VALUE);
  tag.getCompound("generationCounts").putInt(first,Integer.MAX_VALUE);
  var restored=ThreadPlayerState.fromTag(tag);restored.enterGeneration(1);
  assertTrue(restored.discover(third,"native","job:3","",1));assertTrue(restored.discover(first,"native","job:4","",1));
  assertEquals(1L,restored.discoveryOrder.get(first));assertEquals(2L,restored.discoveryOrder.get(second));
  assertEquals(3L,restored.discoveryOrder.get(third));assertEquals(Integer.MAX_VALUE,restored.generationCounts.get(first));
  assertEquals(restored.discoveryOrder,ThreadPlayerState.fromTag(restored.toTag()).discoveryOrder);
 }
 @Test void catalogueAcceptsOnlyPacketSizedArt()throws Exception{
  var root=JsonParser.parseString(Files.readString(Path.of("src/main/resources/data/threads/threads/catalogue.json"))).getAsJsonObject();
  var row=root.getAsJsonArray("threads").get(0).getAsJsonObject().deepCopy();
  row.addProperty("art","threads:"+"a".repeat(120));assertEquals(128,ThreadDefinition.parse(row).art().toString().length());
  row.addProperty("art","threads:"+"a".repeat(121));assertThrows(IllegalArgumentException.class,()->ThreadDefinition.parse(row));
 }
 @Test void contextForPersistedJobMetadataHasABoundedCompleteUnicodePrefix(){
  String space="a".repeat(255);String bounded=ThreadSignals.boundedContext(space+"🧵"+"b".repeat(200_000));
  assertEquals(space,bounded);assertEquals("",ThreadSignals.boundedContext(null));
 }
 @Test void oldestDiscoveryOrderSurvivesLaterGenerationRepeat(){
  var s=new ThreadPlayerState();String first=ThreadArt.IDS.get(3),second=ThreadArt.IDS.get(0);s.discover(first,"native","job:1","",0);s.discover(second,"native","job:2","",0);s.enterGeneration(1);s.discover(first,"native","job:3","",1);assertEquals(1L,s.discoveryOrder.get(first));assertEquals(2L,s.discoveryOrder.get(second));
 }
 @Test void detailLayoutRemainsInsideCompactAndWideScreens(){for(var size:List.of(new int[]{160,160},new int[]{320,240},new int[]{854,480})){var l=ThreadDeckScreen.detailLayout(size[0],size[1]);assertTrue(l.cardX()>=0);assertTrue(l.detailsX()>=0);assertTrue(l.detailsX()+l.panelWidth()<=size[0]);assertTrue(l.cardY()+l.cardHeight()<=size[1]-34);assertTrue(l.panelWidth()>=Math.min(128,Math.max(80,(size[0]-24)/2)));assertTrue(Math.abs(l.cardWidth()*3-l.cardHeight()*2)<=2);}}
}
