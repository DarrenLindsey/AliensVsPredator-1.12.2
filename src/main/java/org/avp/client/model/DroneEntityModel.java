package org.avp.client.model;

import org.avp.client.model.geometry.DroneModel;
import org.avp.entity.xenomorph.DroneEntity;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Drone movement with distinct hunting, striking and host-carrying poses. */
public class DroneEntityModel extends AvpEntityModel<DroneEntity, DroneModel>
{
    private final ModelPart[] headParts;
    private final ModelPart[] leftArm;
    private final ModelPart[] rightArm;

    public DroneEntityModel(ModelPart root)
    {
        super(new DroneModel(root));
        headParts = new ModelPart[] { model.head1, model.head2, model.head3, model.head4, model.head5, model.head6 };
        leftArm = new ModelPart[] { model.leftarm1, model.leftarm2, model.leftarm3, model.leftarm4 };
        rightArm = new ModelPart[] { model.rightarm1, model.rightarm2, model.rightarm3, model.rightarm4 };
    }

    @Override
    protected void animate(DroneEntity drone, float swing, float swingAmount, float age, float netHeadYaw, float headPitch)
    {
        DroneModel m = model;
        boolean carrying = drone.isVehicle();
        float strike = carrying ? 0 : Mth.sin(drone.getAttackAnim(age - drone.tickCount) * Mth.PI);
        boolean hunting = !carrying && drone.isAggressive();
        float angle = Mth.cos(age * 4.0F * 0.1F) * (float) Math.PI * 0.5F * swingAmount;
        float distMult = 0.25F;
        if (swingAmount < 0.01F)
        {
            angle = Mth.cos(age * 0.07F);
            distMult = 0.95F;
        }
        // curl the tail up over the back when there's a wall behind (it's ~4 blocks long)
        float curl = drone.updateTailCurl(4.2F * drone.getScale());
        doTail(angle * (1F - curl * 0.7F), distMult, curl);

        float head = netHeadYaw * Mth.DEG_TO_RAD * (carrying ? .38F : .75F);
        float tilt = headPitch * Mth.DEG_TO_RAD * .46F + (hunting ? .14F : 0) - strike * .19F;
        for (ModelPart part : headParts)
        {
            part.yRot = head;
            part.xRot += tilt;
        }
        float walk = Mth.cos(swing * 0.6662F) * (carrying ? 0.96F : 1.4F) * swingAmount;
        float walkOpposite = -walk;
        m.leftleg1.xRot = walk - 0.8028515F;
        m.leftleg2.xRot = walk - 0.4014257F;
        m.leftleg3.xRot = walk - 0.8028515F;
        m.leftleg4.xRot = walk;
        m.rightleg1.xRot = walkOpposite - 0.8028515F;
        m.rightleg2.xRot = walkOpposite - 0.4014257F;
        m.rightleg3.xRot = walkOpposite - 0.8028515F;
        m.rightleg4.xRot = walkOpposite;
        float reach = carrying ? -.62F : hunting ? -.16F : .3665191F;
        float armSwing = carrying ? .11F : 1F;
        float grip = carrying ? .18F : 0;
        poseArm(rightArm, reach + walk * armSwing - strike * 1.05F, -grip);
        poseArm(leftArm, reach + walkOpposite * armSwing - strike * .38F, grip);
    }

    private static void poseArm(ModelPart[] parts, float angle, float grip)
    {
        for (ModelPart arm : parts)
        {
            arm.xRot = angle;
            arm.yRot += grip;
        }
    }

    /**
     * 1.12.2 ModelDrone.doTail: each tail segment hangs off the end of the one before it.
     * New: "curl" bends each segment a little further upwards (up to ~200 degrees in total),
     * so the tail rolls up over the back when there's a wall behind. With curl 0 this is exactly
     * the 1.12.2 tail.
     */
    private void doTail(float angle, float distMult, float curl)
    {
        DroneModel m = model;
        ModelPart[] tail = { m.tail1, m.tail2, m.tail3, m.tail4, m.tail5, m.stabber };
        ModelPart[] spikes = { m.tailSpikes1, m.tailSpikes2, m.tailSpikes3, m.tailSpikes4, m.tailSpikes5, null };
        // the modelled drop between segments (read before anything moves)
        float[] drop = new float[tail.length];
        for (int k = 1; k < tail.length; k++)
        {
            drop[k] = tail[k].y - tail[k - 1].y;
        }
        float bend = curl * 0.6F; // extra upward bend per segment, radians
        float multiplier = 0.25F;
        for (int k = 0; k < tail.length; k++)
        {
            if (k >= 2)
            {
                multiplier += distMult; // 1.12.2: 0.25, then + distMult for each segment after tail2
            }
            float yaw = k == 0 ? angle / 1.5F : angle * multiplier;
            float up = bend * (k + 1);
            tail[k].yRot = yaw;
            tail[k].xRot += up;
            if (k > 0)
            {
                place(tail[k], tail[k - 1], bend * k, drop[k]);
            }
            if (spikes[k] != null)
            {
                spikes[k].yRot = yaw;
                spikes[k].xRot += up;
                if (k > 0)
                {
                    place(spikes[k], tail[k - 1], bend * k, drop[k]);
                }
            }
        }
    }

    /** Puts a segment at the far end of the previous one (10 pixels along it), raised by its curl. */
    private static void place(ModelPart part, ModelPart previous, float previousUp, float drop)
    {
        float along = Mth.cos(previousUp) * 10.0F;
        part.z = previous.z + Mth.cos(previous.yRot) * along;
        part.x = previous.x + Mth.sin(previous.yRot) * along;
        part.y = previous.y + drop * Mth.cos(previousUp) - Mth.sin(previousUp) * 10.0F; // model y points down
    }
}
