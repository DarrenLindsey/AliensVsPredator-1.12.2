package org.avp.client.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.avp.client.model.geometry.MatriarchModel;
import org.avp.client.model.geometry.WarriorModel;
import org.avp.entity.xenomorph.AdultXenomorphEntity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;

/**
 * Animation for every catalog creature, worked out from the part names of its 1.12.2 model:
 * heads turn to look, legs walk (left and right out of step), arms swing against the legs,
 * tails sway (more towards the tip), wings flap and jaws work while it attacks. A first pass -
 * each creature can get hand-made animation in the model continuity pass.
 */
public class CreatureEntityModel<T extends Mob> extends AvpEntityModel<T, GeneratedModel>
{
    private enum Role
    {
        HEAD, JAW, LEFT_LEG, RIGHT_LEG, LEFT_ARM, RIGHT_ARM, TAIL, LEFT_WING, RIGHT_WING, OTHER
    }

    private record Animated(ModelPart part, Role role, int index, boolean topLevel)
    {
    }

    private final List<Animated> animated = new ArrayList<>();
    private final ModelPart[][] warriorTail;
    /** 0..255: drawn see-through (a cloaked Yautja). 255 = solid. */
    public int alpha = 255;

    public CreatureEntityModel(GeneratedModel model)
    {
        super(model);
        warriorTail = model instanceof WarriorModel warrior
                ? new ModelPart[][] { { warrior.tail1, warrior.tail2, warrior.tail3, warrior.tail4, warrior.tail5, warrior.stabber },
                        { warrior.tailSpikes1, warrior.tailSpikes2, warrior.tailSpikes3, warrior.tailSpikes4, warrior.tailSpikes5 } }
                : null;
        int tail = 0;
        for (Map.Entry<String, ModelPart> e : model.parts().entrySet())
        {
            Role role = roleOf(e.getKey());
            if (role != Role.OTHER)
            {
                boolean top = model.root().hasChild(e.getKey()) && model.root().getChild(e.getKey()) == e.getValue();
                animated.add(new Animated(e.getValue(), role, role == Role.TAIL ? tail++ : 0, top));
            }
        }
    }

    /** Parts whose name says they're a tail (left out when centring the model on its hitbox). */
    public static boolean isTail(String name)
    {
        String n = name.toLowerCase(Locale.ROOT);
        return n.contains("tail") || n.contains("stabber");
    }

    private static Role roleOf(String name)
    {
        String n = name.toLowerCase(Locale.ROOT);
        if (isTail(name))
        {
            return Role.TAIL;
        }
        if (n.contains("jaw") || n.contains("mouth") && !n.contains("inner"))
        {
            return Role.JAW;
        }
        if (n.contains("head") || n.contains("neck") || n.contains("face") || n.contains("skull") || n.contains("dome"))
        {
            return Role.HEAD;
        }
        boolean left = n.startsWith("left") || n.startsWith("l") && name.length() > 1 && Character.isUpperCase(name.charAt(1))
                || n.contains("left");
        boolean right = n.startsWith("right") || n.startsWith("r") && name.length() > 1 && Character.isUpperCase(name.charAt(1))
                || n.contains("right");
        if (n.contains("wing"))
        {
            return left ? Role.LEFT_WING : right ? Role.RIGHT_WING : Role.OTHER;
        }
        if (n.contains("leg") || n.contains("thigh") || n.contains("shin") || n.contains("foot") || n.contains("knee") || n.contains("calf"))
        {
            return left ? Role.LEFT_LEG : right ? Role.RIGHT_LEG : Role.OTHER;
        }
        if (n.contains("arm") || n.contains("hand") || n.contains("claw") || n.contains("finger"))
        {
            return left ? Role.LEFT_ARM : right ? Role.RIGHT_ARM : Role.OTHER;
        }
        return Role.OTHER;
    }

    @Override
    protected void animate(T entity, float swing, float swingAmount, float age, float netHeadYaw, float headPitch)
    {
        float yaw = netHeadYaw * Mth.DEG_TO_RAD * 0.6F;
        float pitch = headPitch * Mth.DEG_TO_RAD * 0.4F;
        boolean warrior = warriorTail != null;
        float guard = warrior && entity.isAggressive() ? 1F : 0F;
        float walk = Mth.cos(swing * 0.6662F) * (warrior ? 1.16F : .9F) * swingAmount;
        float walkOpposite = -walk;
        float attack = entity.getAttackAnim(age - entity.tickCount);
        float strike = Mth.sin(attack * Mth.PI);
        float flap = Mth.sin(age * 0.6F) * 0.7F;
        float tailSwing = Mth.sin(age * 0.08F) * 0.12F * (1F + swingAmount);
        if (model instanceof MatriarchModel queen)
        {
            queen.tailRig.yRot += tailSwing;
            boolean sacVisible = entity instanceof AdultXenomorphEntity matriarch && matriarch.hasDeployedEggSac();
            for (int i = 0; i < queen.sac.size(); i++)
            {
                ModelPart segment = queen.sac.get(i);
                segment.visible = sacVisible;
                float pulse = Mth.sin(age * 0.14F - i * 0.8F) * Mth.sin(i * Mth.PI / queen.sac.size());
                segment.xScale *= 1F + pulse * 0.12F;
                segment.yScale *= 1F + pulse * 0.16F;
            }
            float mouth = 1F + Mth.sin(age * 0.14F - 5.6F) * 0.12F;
            queen.ovipositor.xScale *= mouth;
            queen.ovipositor.yScale *= mouth;
        }
        else
        {
            alignWarriorTail();
            swingTail(tailSwing * (1F - guard * .43F) - (warrior ? strike * .27F : 0F));
        }
        float armSwing = .5F - guard * .38F;
        float leftArm = walkOpposite * armSwing - guard * .57F - strike * (warrior ? .37F : 1.2F);
        float rightArm = walk * armSwing - guard * .44F - strike * (warrior ? 1.05F : 1.2F);
        for (Animated a : animated)
        {
            ModelPart p = a.part;
            switch (a.role)
            {
                case HEAD -> {
                    p.yRot += yaw;
                    p.xRot += pitch;
                }
                case JAW -> {
                    p.yRot += yaw;
                    p.xRot += pitch + strike * (warrior ? .68F : .5F) + guard * .13F + Mth.sin(age * .05F) * .03F;
                }
                case LEFT_LEG -> p.xRot += walk;
                case RIGHT_LEG -> p.xRot += walkOpposite;
                case LEFT_ARM -> p.xRot += leftArm;
                case RIGHT_ARM -> p.xRot += rightArm;
                case TAIL -> {
                    // swung as one piece around its root (see swingTail), so the segments never come apart
                }
                case LEFT_WING -> p.zRot += flap;
                case RIGHT_WING -> p.zRot -= flap;
                default -> {
                }
            }
        }
    }

    /** The legacy Warrior's render code assembled these joints before drawing the tail. */
    private void alignWarriorTail()
    {
        if (warriorTail == null)
        {
            return;
        }
        float rootZ = warriorTail[0][0].z;
        for (ModelPart[] parts : warriorTail)
        {
            for (int i = 1; i < parts.length; i++)
            {
                parts[i].z = rootZ + i * 10;
            }
        }
    }

    /**
     * The tail sways as one rigid piece around the pivot of its first segment: each segment's
     * pivot is turned around the root and the segment turned by the same angle, so the joints
     * stay together whatever the model's part layout (the old per-segment sway pulled them apart).
     */
    private void swingTail(float angle)
    {
        // the root is the segment nearest the body (tails point backwards, +z); only top-level parts are moved
        ModelPart root = null;
        for (Animated a : animated)
        {
            if (a.role == Role.TAIL && a.topLevel && (root == null || a.part.z < root.z))
            {
                root = a.part;
            }
        }
        if (root == null || angle == 0)
        {
            return;
        }
        float cos = Mth.cos(angle), sin = Mth.sin(angle);
        float rx = root.x, rz = root.z;
        for (Animated a : animated)
        {
            if (a.role != Role.TAIL || !a.topLevel)
            {
                continue;
            }
            ModelPart p = a.part;
            float dx = p.x - rx, dz = p.z - rz;
            p.x = rx + dx * cos + dz * sin;
            p.z = rz - dx * sin + dz * cos;
            p.yRot += angle;
        }
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int light, int overlay, int color)
    {
        if (alpha < 255)
        {
            color = (color & 0x00FFFFFF) | (alpha << 24);
        }
        super.renderToBuffer(poseStack, buffer, light, overlay, color);
    }
}
