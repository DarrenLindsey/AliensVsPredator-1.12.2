package org.avp.smoke;
import appeng.api.config.Actionable;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.crafting.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.blockentity.storage.DriveBlockEntity;
import java.util.concurrent.Future;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.avp.block.entity.PowerMachineBlockEntity;
import org.avp.registry.ModBlocks;

@GameTestHolder("avp")
@PrefixGameTestTemplate(false)
public final class ClassicSyncCraftSmoke {
  @GameTest(template="colony_outage_empty",timeoutTicks=500)
  public static void ae2AutocraftsOneSyncCore(GameTestHelper test) {
    var p=new BlockPos(2,1,3);
    for(int x=1;x<=10;x++) for(int z=2;z<=5;z++) test.setBlock(new BlockPos(x,0,z),Blocks.STONE);
    test.setBlock(p,ModBlocks.POWERCELL.get());
    test.setBlock(p.east(),ModBlocks.POWERLINE.get());
    String[] machines={"energy_acceptor","energy_cell","drive","pattern_provider","1k_crafting_storage"};
    for(int i=0;i<machines.length;i++) place(test,p.east(i+2),machines[i]);
    place(test,p.east(5).south(),"molecular_assembler");
    place(test,p.east(6).east(),"crafting_accelerator");
    var drive=(DriveBlockEntity)test.getBlockEntity(p.east(4));
    var provider=(PatternProviderBlockEntity)test.getBlockEntity(p.east(5));
    drive.getInternalInventory().setItemDirect(0,new ItemStack(item("ae2","item_storage_cell_1k")));
    var power=((PowerMachineBlockEntity)test.getBlockEntity(p)).getEnergy();
    power.fill(160_000);
    var result=new ItemStack(item("neosync","sync_core"));
    var key=AEItemKey.of(result);
    var testPlayer = new net.neoforged.neoforge.common.util.FakePlayer(test.getLevel(), new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "CraftTester")); var action=IActionSource.ofPlayer(testPlayer,provider);
    Item[] ingredients={Items.DAYLIGHT_DETECTOR,Items.LAPIS_BLOCK,Items.DAYLIGHT_DETECTOR,Items.QUARTZ,Items.ENDER_PEARL,
        Items.QUARTZ,Items.EMERALD,Items.REDSTONE_BLOCK,Items.EMERALD};
    ItemStack[] gridItems=java.util.Arrays.stream(ingredients).map(ItemStack::new).toArray(ItemStack[]::new);
    @SuppressWarnings("unchecked")
    RecipeHolder<CraftingRecipe> recipe=(RecipeHolder<CraftingRecipe>)(RecipeHolder<?>)test.getLevel().getRecipeManager()
        .byKey(ResourceLocation.fromNamespaceAndPath("neosync","sync_core")).orElseThrow();
    class Job {
      Future<ICraftingPlan> plan;
      boolean submitted;
      ICraftingCPU cpu;
      int powerAtSubmit;
    }
    var job=new Job();
    test.runAtTickTime(60,()->{
      var grid=provider.getMainNode().getGrid();
      test.assertTrue(grid!=null && grid.getEnergyService().isNetworkPowered(),"ME grid did not power up");
      var storage=grid.getStorageService().getInventory();
      test.assertTrue(storage.getAvailableStacks().get(key)==0L,"ME already contains a Sync Core");
      for(Item input:ingredients) test.assertTrue(storage.insert(AEItemKey.of(input),1,Actionable.MODULATE,action)==1,"ME refused recipe input "+input);
      var pattern=PatternDetailsHelper.encodeCraftingPattern(recipe,gridItems,result,false,false);
      test.assertTrue(!pattern.isEmpty(),"AE2 did not encode the installed recipe");
      provider.getLogic().getPatternInv().setItemDirect(0,pattern);
    });
    test.runAtTickTime(90,()->{
      var grid=provider.getMainNode().getGrid();
      var craft=grid.getCraftingService();
      test.assertTrue(!craft.getCraftingFor(key).isEmpty(),"ME did not advertise the core recipe");
      job.plan=craft.beginCraftingCalculation(test.getLevel(),new ICraftingSimulationRequester(){public IActionSource getActionSource(){return action;} public appeng.api.networking.IGridNode getGridNode(){return provider.getMainNode().getNode();}},key,1,CalculationStrategy.REPORT_MISSING_ITEMS);
    });
    for(int t=100;t<450;t+=5) test.runAtTickTime(t,()->{
      if(job.plan==null || !job.plan.isDone()) return;
      var grid=provider.getMainNode().getGrid();
      if(!job.submitted) {
        try {
          var plan=job.plan.get();
          test.assertTrue(!plan.simulation(),"ME could not plan a real Sync Core job. Missing="+describe(plan.missingItems())+"; available="+describe(grid.getStorageService().getInventory().getAvailableStacks())+"; used="+describe(plan.usedItems()));
          job.powerAtSubmit=power.getEnergyStored();
          var service=grid.getCraftingService();
          var cpu=service.getCpus().stream().findFirst().orElseThrow();
          var submit=service.submitJob(plan,null,cpu,true,action);
          test.assertTrue(submit.successful(),"ME could not submit the core job: "+submit.errorCode()+" detail="+submit.errorDetail()+" bytes="+plan.bytes()+" CPUs="+grid.getCraftingService().getCpus().stream().map(c->c.getAvailableStorage()+"/"+c.getSelectionMode()).toList());
          job.submitted=true;
          job.cpu=cpu;
        }catch(InterruptedException ex){Thread.currentThread().interrupt();throw new IllegalStateException(ex);}
         catch(java.util.concurrent.ExecutionException ex){throw new IllegalStateException(ex);}
        return;
      }
      if(job.cpu.isBusy()) return;
      var actual=grid.getStorageService().getInventory().getAvailableStacks();
      test.assertTrue(actual.get(key)==1L,"ME didn't return exactly one Sync Core");
      for(var input:ingredients) test.assertTrue(actual.get(AEItemKey.of(input))==0L,"Incorrect ingredient debit: "+input);
      test.assertTrue(power.getEnergyStored()<job.powerAtSubmit,"No AVP input was observed during crafting");
      com.mojang.logging.LogUtils.getLogger().info("SYNC_CRAFT: ME returned exactly one core, debited all nine inputs, and drew {} AVP FE during the job",job.powerAtSubmit-power.getEnergyStored());
      testPlayer.discard();
      test.succeed();
    });
  }
  private static String describe(appeng.api.stacks.KeyCounter c) { var b=new StringBuilder(); for(var e:c) b.append(e.getKey()).append("=").append(e.getLongValue()).append(","); return b.toString(); }
  private static Item item(String mod,String name) {
    return BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath(mod,name)).orElseThrow();
  }
  private static void place(GameTestHelper test,BlockPos p,String name) {
    test.setBlock(p,BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath("ae2",name)).orElseThrow());
  }
}
