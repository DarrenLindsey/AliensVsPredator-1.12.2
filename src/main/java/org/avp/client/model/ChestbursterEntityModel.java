package org.avp.client.model;

import org.avp.client.model.geometry.ChestbursterModel;
import org.avp.entity.xenomorph.ChestbursterEntity;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** A travelling slither runs down the connected tail while the raised head tracks and lunges. */
public class ChestbursterEntityModel extends AvpEntityModel<ChestbursterEntity, ChestbursterModel>
{
    private final ModelPart[] tail;
    private final ModelPart[] head;

    public ChestbursterEntityModel(ModelPart root)
    {
        super(new ChestbursterModel(root));
        tail = new ModelPart[] { model.tail2, model.tail1, model.tail3, model.tail4, model.tail5, model.tail6, model.tail7 };
        head = new ModelPart[] { model.body3, model.body7, model.body12, model.body17, model.mouth };
    }

    @Override
    protected void animate(ChestbursterEntity burster, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch)
    {
        float speed = Mth.clamp(limbSwingAmount, 0, 1);
        float travel = limbSwing * .92F;
        float idle = age * .16F;
        float strike = Mth.sin(burster.getAttackAnim(age - burster.tickCount) * Mth.PI);
        float climbing = burster.onClimbable() ? .07F : 0;
        for (int i = 0; i < tail.length; i++)
        {
            float strideWave = Mth.sin(travel - i * .70F) * speed * (.12F + i * .016F);
            float idleWave = Mth.sin(idle - i * .43F) * (1 - speed) * .035F;
            tail[i].yRot += strideWave + idleWave;
            tail[i].xRot += Mth.cos(travel - i * .70F) * speed * .055F + strike * .024F - climbing;
        }

        float yaw = Mth.clamp(netHeadYaw, -35, 35) * Mth.DEG_TO_RAD * .45F;
        float pitch = Mth.clamp(headPitch, -30, 30) * Mth.DEG_TO_RAD * .35F;
        float lift = Mth.sin(idle) * .035F * (1 - speed) + Mth.cos(travel) * .055F * speed - strike * .16F;
        for (ModelPart part : head)
        {
            part.xRot += pitch + lift;
            part.yRot += yaw;
        }
        model.mouth.xRot += strike * .38F + Mth.sin(idle) * .025F;
        model.body13.xRot += Mth.sin(travel) * speed * .18F;
        model.body14.xRot -= Mth.sin(travel) * speed * .18F;
    }
}
