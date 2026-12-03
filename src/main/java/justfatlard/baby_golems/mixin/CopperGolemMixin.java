package justfatlard.baby_golems.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import justfatlard.baby_golems.Babies;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A baby copper golem oxidizes, but never sets into a statue. A statue keeps only a golem's name,
 * so the golem that comes back out of it under an axe would be a grown one, and the ingots fed to
 * the baby would be lost with it.
 */
@Mixin(CopperGolem.class)
public abstract class CopperGolemMixin {

	@ModifyReturnValue(method = "canTurnToStatue", at = @At("RETURN"))
	private boolean babyGolems$babiesStayGolems(boolean can) {
		return can && !Babies.is((CopperGolem) (Object) this);
	}
}
