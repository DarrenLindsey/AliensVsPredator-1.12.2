package org.avp.entity.joe;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.avp.registry.ModEntities;

/**
 * Pins down how JOE-SCRIPT programs behave today: the language (values, blocks, functions, jumps, responses), the
 * place a program keeps across a save, and a few statements that take time. These guard the move of the interpreter
 * and its tasks out of WorkingJoeEntity; they describe current behaviour, not a wish list.
 */
@GameTestHolder("avp")
@PrefixGameTestTemplate(false)
public final class JoeScriptSmoke {
    private static final BlockPos START = new BlockPos(2, 1, 2);

    private static void floor(GameTestHelper test) {
        for (int x = 0; x <= 11; x++) {
            for (int z = 0; z <= 7; z++) test.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        }
    }

    private static WorkingJoeEntity joe(GameTestHelper test, BlockPos local) {
        floor(test);
        var joe = ModEntities.WORKING_JOE.get().create(test.getLevel());
        var at = test.absolutePos(local);
        joe.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        test.getLevel().addFreshEntity(joe);
        return joe;
    }

    private static WorkingJoeEntity running(GameTestHelper test, String program) {
        var joe = joe(test, START);
        List<String> errors = joe.loadProgram(program, null);
        test.assertTrue(errors.isEmpty(), "Program was rejected: " + errors);
        return joe;
    }

    private static Object var(WorkingJoeEntity joe, String name) {
        return joe.vars.get(name);
    }

    private static double num(WorkingJoeEntity joe, String name) {
        return var(joe, name) instanceof Number n ? n.doubleValue() : Double.NaN;
    }

    private static boolean finished(WorkingJoeEntity joe) {
        return "program finished".equals(joe.currentActivity());
    }

    private static String abs(GameTestHelper test, BlockPos local) {
        var p = test.absolutePos(local);
        return p.getX() + " " + p.getY() + " " + p.getZ();
    }

    // ------------------------------------------------------------------ the language

    @GameTest(template = "colony_outage_empty", timeoutTicks = 100)
    public static void valuesAndOperators(GameTestHelper test) {
        var joe = running(test, """
                set n = 5
                set n = n * 2 + 1
                set q = 7 / 2
                set m = 7 % 3
                set s = "wheat: " + 3
                set b = 7 > 3 and not (2 == 3)
                set u = unknown + 1
                set p = (1 + 2) * 3
                stop
                """);
        test.succeedWhen(() -> {
            test.assertTrue(finished(joe), "Program did not reach stop");
            test.assertTrue(num(joe, "n") == 11 && num(joe, "q") == 3.5 && num(joe, "m") == 1 && num(joe, "p") == 9,
                    "Arithmetic: " + joe.vars);
            test.assertTrue(Boolean.TRUE.equals(var(joe, "b")), "Logic: " + joe.vars);
            test.assertTrue(num(joe, "u") == 1, "Unknown variables should be 0: " + joe.vars);
            test.assertTrue("wheat: 3".equals(var(joe, "s")), "Text joining: " + var(joe, "s"));
        });
    }

    @GameTest(template = "colony_outage_empty", timeoutTicks = 100)
    public static void blocksAndLoops(GameTestHelper test) {
        var joe = running(test, """
                set x = 3
                if x > 5
                  set branch = 1
                elif x == 3
                  set branch = 2
                else
                  set branch = 3
                end
                set w = 0
                while w < 4
                  set w = w + 1
                end
                set r = 0
                repeat 5
                  set r = r + 1
                end
                set f = 0
                for i = 1 to 10 step 3
                  set f = f + i
                end
                set k = 0
                forever
                  set k = k + 1
                  # one-line "if X: break/continue" is rejected today (only the block form works)
                  if k == 2
                    continue
                  end
                  if k >= 6
                    break
                  end
                end
                if x == 3: set one = 1
                unless x == 3: set one = 99
                stop
                """);
        test.succeedWhen(() -> {
            test.assertTrue(finished(joe), "Program did not reach stop");
            test.assertTrue(num(joe, "branch") == 2, "if/elif/else picked branch " + var(joe, "branch"));
            test.assertTrue(num(joe, "w") == 4 && num(joe, "r") == 5, "while/repeat: " + joe.vars);
            // 1 + 4 + 7 + 10
            test.assertTrue(num(joe, "f") == 22, "for with step: " + var(joe, "f"));
            test.assertTrue(num(joe, "k") == 6, "forever with continue/break: " + var(joe, "k"));
            test.assertTrue(num(joe, "one") == 1, "one-line if/unless: " + var(joe, "one"));
        });
    }

    @GameTest(template = "colony_outage_empty", timeoutTicks = 100)
    public static void functionsAndJumps(GameTestHelper test) {
        var joe = running(test, """
                set total = 0
                call addtwice
                call addtwice
                jump skip
                set total = 1000
                label skip
                stop
                func addtwice
                  call addone
                  call addone
                  return
                end
                func addone
                  set total = total + 1
                end
                """);
        test.succeedWhen(() -> {
            test.assertTrue(finished(joe), "Program did not reach stop");
            test.assertTrue(num(joe, "total") == 4, "nested calls and jump: total=" + var(joe, "total"));
        });
    }

    @GameTest(template = "colony_outage_empty", timeoutTicks = 100)
    public static void aProgramStartsOverAtTheEnd(GameTestHelper test) {
        var joe = running(test, """
                set laps = laps + 1
                wait 0.1
                """);
        test.succeedWhen(() -> test.assertTrue(num(joe, "laps") >= 3, "A program without stop should loop; laps=" + var(joe, "laps")));
    }

    @GameTest(template = "colony_outage_empty", timeoutTicks = 20)
    public static void badProgramsAreRejectedWithLineNumbers(GameTestHelper test) {
        var joe = joe(test, START);
        var unclosed = joe.loadProgram("set a = 1\nif a == 1\n  set b = 2\n", null);
        test.assertTrue(!unclosed.isEmpty() && unclosed.get(0).startsWith("Line "), "An unclosed if should be an error: " + unclosed);
        var unknown = joe.loadProgram("set a = 1\nfrobnicate 3\n", null);
        test.assertTrue(!unknown.isEmpty() && unknown.get(0).startsWith("Line 2"), "An unknown statement should name line 2: " + unknown);
        var oneLineBreak = joe.loadProgram("forever\n  if 1 == 1: break\nend\n", null);
        test.assertTrue(!oneLineBreak.isEmpty(), "One-line 'if X: break' is rejected today, although the guide says any statement works");
        var stray = joe.loadProgram("end\n", null);
        test.assertTrue(!stray.isEmpty(), "A stray end should be an error");
        test.assertTrue(joe.vars.isEmpty() && !finished(joe), "A rejected program must not run");
        test.succeed();
    }

    // ------------------------------------------------------------------ responses and saving

    @GameTest(template = "colony_outage_empty", timeoutTicks = 200)
    public static void whenRedstoneRunsItsResponseAndCarriesOn(GameTestHelper test) {
        var lamp = new BlockPos(6, 1, 2);
        var joe = running(test, "when redstone " + abs(test, lamp) + ": set fired = fired + 1\n"
                + "forever\n  set ticks = ticks + 1\n  wait 0.1\nend\n");
        double[] before = {0};
        test.runAtTickTime(20, () -> {
            test.assertTrue(var(joe, "fired") == null, "The response ran without a signal: fired=" + var(joe, "fired"));
            before[0] = num(joe, "ticks");
            test.setBlock(lamp.east(), Blocks.REDSTONE_BLOCK);
        });
        test.runAtTickTime(80, () -> {
            test.assertTrue(num(joe, "fired") == 1, "The redstone response should run once per new signal; fired=" + var(joe, "fired"));
            test.assertTrue(num(joe, "ticks") > before[0], "The main program should carry on after the response");
            test.succeed();
        });
    }

    @GameTest(template = "colony_outage_empty", timeoutTicks = 200)
    public static void aSavedJoeKeepsItsPlaceAndVariables(GameTestHelper test) {
        var joe = running(test, """
                set stage = 1
                wait 2
                set stage = 2
                stop
                """);
        test.runAtTickTime(15, () -> {
            test.assertTrue(num(joe, "stage") == 1, "Expected to be waiting at stage 1");
            var copy = ModEntities.WORKING_JOE.get().create(test.getLevel());
            var tag = new net.minecraft.nbt.CompoundTag();
            joe.saveWithoutId(tag);
            joe.discard();
            copy.load(tag);
            test.getLevel().addFreshEntity(copy);
            test.runAtTickTime(120, () -> {
                test.assertTrue(num(copy, "stage") == 2 && finished(copy),
                        "A Joe loaded from its save should resume its program; vars=" + copy.vars + ", " + copy.currentActivity());
                test.succeed();
            });
        });
    }

    // ------------------------------------------------------------------ statements that take time

    @GameTest(template = "colony_outage_empty", timeoutTicks = 400)
    public static void gotoWithVariablesThenHaul(GameTestHelper test) {
        var from = new BlockPos(5, 1, 5);
        var to = new BlockPos(8, 1, 5);
        var target = new BlockPos(6, 1, 3);
        test.setBlock(from, Blocks.CHEST);
        test.setBlock(to, Blocks.CHEST);
        ((Container)test.getBlockEntity(from)).setItem(0, new ItemStack(Items.DIRT, 10));
        var t = test.absolutePos(target);
        var joe = running(test, "set tx = " + t.getX() + "\nset ty = " + t.getY() + "\nset tz = " + t.getZ() + "\n"
                + "goto $tx $ty $tz\nset arrived = 1\n"
                + "haul " + abs(test, from) + " -> " + abs(test, to) + " dirt 6\nstop\n");
        test.succeedWhen(() -> {
            test.assertTrue(num(joe, "arrived") == 1, "goto with $variables never finished");
            test.assertTrue(finished(joe), "Program did not reach stop; doing: " + joe.currentActivity());
            var dest = (Container)test.getBlockEntity(to);
            var src = (Container)test.getBlockEntity(from);
            test.assertTrue(dest.countItem(Items.DIRT) == 6 && src.countItem(Items.DIRT) == 4,
                    "haul should move 6 dirt; destination has " + dest.countItem(Items.DIRT) + ", source " + src.countItem(Items.DIRT));
        });
    }
}
