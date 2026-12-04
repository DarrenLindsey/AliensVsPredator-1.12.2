package org.avp.entity.joe;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.annotation.Nullable;

import org.avp.entity.joe.JoeProgram.Cond;
import org.avp.entity.joe.JoeProgram.Instr;
import org.avp.field.FieldProjectorBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Runs a Working Joe's JOE-SCRIPT program: where it is in the program, the call stack, the variables, the "when"
 * responses and the message inbox. Instant statements (set, jumps, calls) run here; statements that take time start a
 * {@link JoeTask} that ticks until it's done. The Joe it belongs to supplies the body: moving, senses,
 * talking and its inventory.
 */
final class JoeRunner
{
    private final WorkingJoeEntity joe;

    @Nullable
    JoeProgram program;
    /** The next statement to run. */
    int pc;
    /** Where the running task's statement is (to resume after a "when ... call"). */
    int taskPc;
    /** Reached "stop". */
    boolean halted;
    /** Program variables. */
    final Map<String, Object> vars = new HashMap<>();
    /** Return addresses for "call". */
    final Deque<Integer> stack = new ArrayDeque<>();
    private final Deque<String[]> inbox = new ArrayDeque<>();
    private long lastFault = -1000;

    // running state (not saved: a statement restarts after a reload)
    @Nullable
    JoeTask task, interrupt;
    boolean wasNight, wasLow, hurtFlag;
    long seenAlarm;
    final Map<Integer, Long> cooldown = new HashMap<>();
    final Map<Integer, Boolean> redstoneWas = new HashMap<>();

    JoeRunner(WorkingJoeEntity joe)
    {
        this.joe = joe;
    }

    /** Runs instant statements (set, jumps, calls...) until one that takes time starts, or 200 steps. */
    void runProgram()
    {
        if (program == null)
        {
            return;
        }
        if (interrupt != null)
        {
            if (interrupt.tick())
            {
                interrupt = null;
            }
            return;
        }
        for (int steps = 0; task == null && steps < 200; steps++)
        {
            if (halted)
            {
                return;
            }
            if (pc >= program.body.size() || pc < 0)
            {
                if (!stack.isEmpty())
                {
                    pc = stack.pop();
                    continue;
                }
                pc = 0; // programs loop
                if (program.body.isEmpty())
                {
                    return;
                }
            }
            taskPc = pc;
            Instr instr = program.body.get(pc++);
            task = execute(instr);
        }
        if (task != null && task.tick())
        {
            task = null;
        }
    }

    /** Runs one statement: instant ones happen now (returns null); ones that take time return a task. */
    @Nullable
    JoeTask execute(Instr instr)
    {
        try
        {
            if (instr.dynamic)
            {
                List<String> problems = new ArrayList<>();
                Instr real = JoeProgram.reparse(substitute(instr.raw), instr.line, joe.anchor, problems);
                if (real == null)
                {
                    fault(instr.line, problems.isEmpty() ? "bad statement" : problems.get(0));
                    return null;
                }
                instr = real;
            }
            switch (instr.op)
            {
                case SET ->
                {
                    vars.put(instr.text, instr.expr.eval(joe.context));
                    if (vars.size() > 256)
                    {
                        fault(instr.line, "too many variables (256 at most)");
                    }
                    return null;
                }
                case BRANCH ->
                {
                    if (!JoeExpr.truthy(instr.expr.eval(joe.context)))
                    {
                        pc = instr.target;
                    }
                    return null;
                }
                case GOTOPC ->
                {
                    pc = instr.target;
                    return null;
                }
                case CALL ->
                {
                    if (stack.size() >= 32)
                    {
                        fault(instr.line, "too many nested calls (32 at most)");
                        return null;
                    }
                    stack.push(pc);
                    pc = instr.target;
                    return null;
                }
                case RETURN ->
                {
                    pc = stack.isEmpty() ? program.body.size() : stack.pop();
                    return null;
                }
                case IF, UNLESS ->
                {
                    return JoeExpr.truthy(instr.expr.eval(joe.context)) ? execute(instr.inner) : null;
                }
                default ->
                {
                    return taskFor(instr);
                }
            }
        }
        catch (JoeExpr.ExprError e)
        {
            fault(instr.line, e.getMessage());
            return null;
        }
    }

    /** A runtime error: logged, reported now and then, and the statement is skipped. */
    void fault(int line, String message)
    {
        joe.log("ERROR line " + line + ": " + message);
        if (joe.level().getGameTime() - lastFault > 200)
        {
            lastFault = joe.level().getGameTime();
            joe.report("Program error on line " + line + ": " + message);
        }
    }

    /** Puts $variable values into a statement. */
    String substitute(String raw)
    {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < raw.length(); i++)
        {
            char c = raw.charAt(i);
            if (c == '$' && i + 1 < raw.length() && (Character.isLetter(raw.charAt(i + 1)) || raw.charAt(i + 1) == '_'))
            {
                int j = i + 1;
                while (j < raw.length() && (Character.isLetterOrDigit(raw.charAt(j)) || raw.charAt(j) == '_'))
                {
                    j++;
                }
                out.append(JoeExpr.text(joe.context.variable(raw.substring(i + 1, j).toLowerCase(Locale.ROOT))));
                i = j - 1;
            }
            else
            {
                out.append(c);
            }
        }
        return out.toString();
    }

    /** "when" handlers. */
    void checkEvents(ServerLevel server)
    {
        if (interrupt != null)
        {
            return;
        }
        boolean night = server.isNight();
        boolean low = joe.isLowPower();
        boolean hurt = hurtFlag;
        hurtFlag = false;
        long alarm = JoeNetwork.alarmSeq(joe.owner);
        boolean newAlarm = alarm != seenAlarm && JoeNetwork.alarmPos(joe.owner) != null;
        seenAlarm = alarm;
        boolean handled = false;
        for (int i = 0; i < program.handlers.size() && !handled; i++)
        {
            JoeProgram.Handler h = program.handlers.get(i);
            boolean fire = switch (h.event())
            {
                case NIGHT -> night && !wasNight;
                case DAY -> !night && wasNight;
                case LOWPOWER -> low && !wasLow;
                case HURT -> hurt;
                case ALARM -> newAlarm;
                case HOSTILE -> joe.nearestHostile(12) != null && ready(i, 200);
                case PLAYER -> joe.strangerNear() && ready(i, 400);
                case REDSTONE ->
                {
                    if (h.action().op == JoeProgram.Op.REPAIRSPARE && !server.isLoaded(h.pos()))
                    {
                        // An unavailable watch point is not proof of a low signal.
                        redstoneWas.remove(i);
                        yield false;
                    }
                    boolean on = joe.powered(h.pos());
                    boolean was = redstoneWas.getOrDefault(i, on);
                    redstoneWas.put(i, on);
                    yield on && !was;
                }
                case MESSAGE -> takeMessage(h.channel());
                default -> false;
            };
            if (fire)
            {
                cooldown.put(i, joe.level().getGameTime());
                respond(h.action());
                handled = true;
            }
        }
        if (!handled && newAlarm && joe.security && program.handlers.stream().noneMatch(h -> h.event() == Cond.ALARM))
        {
            BlockPos at = JoeNetwork.alarmPos(joe.owner);
            if (at != null && at.closerThan(joe.blockPosition(), 64))
            {
                interrupt = new GotoTask(joe, at, 3.0);
            }
        }
        wasNight = night;
        wasLow = low;
    }

    /** Runs a response: "call" jumps into the function (then carries on where it was); anything else runs on its own. */
    private void respond(Instr action)
    {
        if (action.op == JoeProgram.Op.CALL && action.target >= 0)
        {
            if (stack.size() < 32)
            {
                stack.push(task != null ? taskPc : pc); // redo what it was doing afterwards
                task = null;
                joe.getNavigation().stop();
                pc = action.target;
            }
            return;
        }
        interrupt = action.op == JoeProgram.Op.REPAIRSPARE ? joe.startOutageSpare(action.a, action.b) : execute(action);
    }

    private boolean takeMessage(String channel)
    {
        for (var it = inbox.iterator(); it.hasNext();)
        {
            String[] m = it.next();
            if (channel.isEmpty() || channel.equals(m[0]))
            {
                it.remove();
                vars.put("channel", m[0]);
                vars.put("msg", m[1]);
                vars.put("sender", m[2]);
                return true;
            }
        }
        return false;
    }

    /** A message from another Joe on the network. */
    void deliver(String channel, String message, String from)
    {
        inbox.addLast(new String[] { channel, message, from });
        while (inbox.size() > 16)
        {
            inbox.removeFirst();
        }
    }

    private boolean ready(int handler, int ticks)
    {
        return joe.level().getGameTime() - cooldown.getOrDefault(handler, -100_000L) > ticks;
    }

    @Nullable
    private JoeTask taskFor(Instr instr)
    {
        switch (instr.op)
        {
            case GOTO ->
            {
                BlockPos target = switch (instr.place)
                {
                    case HOME -> joe.home != null ? joe.home : joe.anchor;
                    case ALARM -> JoeNetwork.alarmPos(joe.owner);
                    case OWNER -> joe.ownerPlayer() != null ? joe.ownerPlayer().blockPosition() : null;
                    case POINT -> instr.points.get(0);
                };
                return target == null ? null : new GotoTask(joe, target, 1.5);
            }
            case PATROL ->
            {
                return new PatrolTask(joe, instr.points);
            }
            case WAIT ->
            {
                return new WaitTask(joe, instr.n);
            }
            case SAY ->
            {
                joe.say(substitute(instr.text));
                return null;
            }
            case REPORT ->
            {
                String text = substitute(instr.text);
                joe.report(text);
                joe.log("REPORT " + text);
                return null;
            }
            case PRINT ->
            {
                joe.log(substitute(instr.text));
                return null;
            }
            case SEND ->
            {
                JoeNetwork.send(joe, instr.text, substitute(instr.extra));
                return null;
            }
            case HAUL ->
            {
                return new HaulTask(joe, instr);
            }
            case FARM ->
            {
                return new FarmTask(joe, instr);
            }
            case MAINTAIN ->
            {
                return new MaintainTask(joe, instr);
            }
            case LEVER, PRESS, OPEN, CLOSE ->
            {
                return new SwitchTask(joe, instr);
            }
            case GUARD ->
            {
                return new GuardTask(joe, instr);
            }
            case FOLLOW ->
            {
                return new FollowTask(joe, instr.m);
            }
            case CHARGE ->
            {
                BlockPos charger = JoeChargerBlockEntity.nearest(joe.level(), joe.blockPosition(), 96);
                if (charger == null)
                {
                    joe.report("Unable to recharge: no Joe charger within range.");
                    return null;
                }
                return new ChargeTask(joe, charger);
            }
            case SECURITY ->
            {
                joe.security = instr.flag;
                return null;
            }
            case FIELD ->
            {
                if (!joe.blockPosition().closerThan(instr.a, 4.5))
                {
                    fault(instr.line, "too far from the field projector at " + WorkingJoeEntity.where(instr.a));
                }
                else if (joe.level().getBlockEntity(instr.a) instanceof FieldProjectorBlockEntity projector)
                {
                    String problem = projector.scriptCommand(joe.owner(), instr.text, instr.n, instr.m, instr.k);
                    if (problem != null)
                    {
                        fault(instr.line, problem);
                    }
                }
                else
                {
                    fault(instr.line, "there is no field projector at " + WorkingJoeEntity.where(instr.a));
                }
                return null;
            }
            case ALARM ->
            {
                JoeNetwork.raiseAlarm(joe, joe.blockPosition(), "an alarm");
                return null;
            }
            case LABEL, NOP ->
            {
                return null;
            }
            case JUMP ->
            {
                pc = program.labels.getOrDefault(instr.text, pc);
                return new WaitTask(joe, 1); // a loop with nothing in it can't hang the server
            }
            case STOP ->
            {
                halted = true;
                pc = 0;
                stack.clear();
                joe.report("Program complete.");
                return null;
            }
            default ->
            {
                return JoeActions.task(joe, instr);
            }
        }
    }
}
