package org.avp.client.model;

import org.avp.client.model.geometry.FacehuggerModel;
import org.avp.client.model.geometry.RoyalFacehuggerModel;
import org.avp.entity.parasite.FacehuggerEntity;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * Facehugger animation (new - the 1.12.2 model didn't move): the eight legs scuttle as it
 * runs, the long tail sways, and on a face the legs grip tight, the tail curls and the
 * air sacs pump.
 */
public class FacehuggerEntityModel extends AvpEntityModel<FacehuggerEntity, GeneratedModel>
{
    private final ModelPart[] leftLegs;
    private final ModelPart[] rightLegs;
    private final ModelPart[] tail;
    private final ModelPart[] sacs;

    public FacehuggerEntityModel(ModelPart root, boolean royal)
    {
        super(royal ? new RoyalFacehuggerModel(root) : new FacehuggerModel(root));
        var parts = model.parts();
        leftLegs = new ModelPart[] { parts.get("lLeg1a"), parts.get("lLeg2a"), parts.get("lLeg3a"), parts.get("lLeg4a") };
        rightLegs = new ModelPart[] { parts.get("rLeg1a"), parts.get("rLeg2a"), parts.get("rLeg3a"), parts.get("rLeg4a") };
        tail = new ModelPart[royal ? 16 : 15];
        for (int i = 0; i < tail.length; i++)
        {
            tail[i] = parts.get("tail" + (i < 9 ? "0" : "") + (i + 1));
        }
        sacs = new ModelPart[] { parts.get("lAirSac"), parts.get("rAirSac") };
    }

    @Override
    protected void animate(FacehuggerEntity hugger, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch)
    {
        boolean attached = hugger.isAttached();
        boolean spent = !hugger.isFertile() && !attached;
        for (int i = 0; i < 4; i++)
        {
            float step = attached ? 0 : Mth.sin(limbSwing * 1.8F + i * Mth.HALF_PI) * 0.45F * limbSwingAmount;
            float grip = attached ? 0.45F + Mth.sin(age * 0.6F + i) * 0.03F : spent ? -0.35F : 0F;
            leftLegs[i].zRot += step + grip;
            rightLegs[i].zRot += step - grip;
            leftLegs[i].yRot += Mth.cos(limbSwing * 1.8F + i * Mth.HALF_PI) * 0.25F * (attached ? 0 : limbSwingAmount);
            rightLegs[i].yRot -= Mth.cos(limbSwing * 1.8F + i * Mth.HALF_PI) * 0.25F * (attached ? 0 : limbSwingAmount);
        }
        if (attached)
        {
            // The tail drops below the muzzle, turns inward and then coils horizontally around the neck.
            tail[0].yRot += 0.48F;
            tail[0].xRot -= 0.20F;
            tail[1].xRot -= 0.34F;
            tail[2].xRot -= 0.47F;
            tail[3].xRot -= 0.43F;
            for (int k = 4; k < tail.length; k++)
            {
                tail[k].yRot += hugger.host() instanceof net.minecraft.world.entity.animal.Cow ? 0.32F : 0.43F;
            }
        }
        else if (!spent)
        {
            for (int k = 0; k < tail.length; k++)
            {
                tail[k].yRot += Mth.sin(age * 0.15F - k * 0.45F) * (0.06F + limbSwingAmount * 0.08F);
            }
        }
        float breath = attached ? 1F + Mth.sin(age * 0.25F) * 0.12F : 1F + Mth.sin(age * 0.08F) * 0.03F;
        for (ModelPart sac : sacs)
        {
            sac.xScale = breath;
            sac.zScale = breath;
        }
    }
}
