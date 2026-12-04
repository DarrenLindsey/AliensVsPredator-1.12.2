package org.avp.client.model;

import org.avp.client.model.geometry.FacehuggerModel;
import org.avp.client.model.geometry.RoyalFacehuggerModel;
import org.avp.entity.parasite.FacehuggerEntity;

import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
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
    private final PartPose[] neckCoil;
    private final PartPose[] cowNeckCoil;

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
        neckCoil = neckCoil(27.25F, 5.5F, 4.45F);
        cowNeckCoil = neckCoil(27.8F, 6.5F, 4.8F);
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
            PartPose[] coil = hugger.host() instanceof net.minecraft.world.entity.animal.Cow ? cowNeckCoil : neckCoil;
            for (int i = 0; i < tail.length; i++)
            {
                tail[i].loadPose(coil[i]);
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
    /** Bake the connected joints along an arc around the throat, in the rig's pixel coordinates. */
    private PartPose[] neckCoil(float centreY, float centreZ, float radius)
    {
        final int approachSegments = 4;
        Vector3f[] points = new Vector3f[tail.length + 1];
        Vector3f root = new Vector3f(tail[0].x, tail[0].y, tail[0].z);
        Vector3f front = new Vector3f(0, centreY - radius, centreZ);
        for (int i = 0; i <= tail.length; i++)
        {
            if (i < approachSegments)
            {
                points[i] = root.lerp(front, i / (float) approachSegments, new Vector3f());
            }
            else
            {
                float angle = 2.85F * (i - approachSegments) / (tail.length - approachSegments);
                points[i] = new Vector3f(radius * Mth.sin(angle), centreY - radius * Mth.cos(angle),
                        centreZ + 0.4F * Mth.sin(angle * 0.5F));
            }
        }

        PartPose[] coil = new PartPose[tail.length];
        Quaternionf parentRotation = new Quaternionf();
        Vector3f parentPosition = new Vector3f();
        Vector3f forward = new Vector3f(0, 0, 1);
        for (int i = 0; i < tail.length; i++)
        {
            Vector3f direction = points[i + 1].sub(points[i], new Vector3f()).normalize();
            Quaternionf rotation = new Quaternionf().rotationTo(forward, direction);
            Quaternionf inverseParent = new Quaternionf(parentRotation).conjugate();
            Vector3f offset = inverseParent.transform(points[i].sub(parentPosition, new Vector3f()));
            Matrix3f local = new Matrix3f().set(inverseParent.mul(rotation));
            // ModelPart applies rotations in Z-Y-X order. Extract that same order from the local matrix.
            double horizontal = Math.hypot(local.m00(), local.m01());
            float pitch = (float) Math.atan2(local.m12(), local.m22());
            float yaw = (float) Math.atan2(-local.m02(), horizontal);
            float roll = (float) Math.atan2(local.m01(), local.m00());
            if (horizontal < 1.0E-5)
            {
                pitch = 0;
                roll = (float) Math.atan2(-local.m10(), local.m11());
            }
            coil[i] = PartPose.offsetAndRotation(offset.x, offset.y, offset.z, pitch, yaw, roll);
            parentPosition = points[i];
            parentRotation = rotation;
        }
        return coil;
    }

}
