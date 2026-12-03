package justfatlard.baby_golems.mixin;

import justfatlard.baby_golems.Babies;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A baby golem takes no target, whoever offers it one: the iron golem's hunt for monsters, its
 * village's defence, its anger at whoever hit it. Every one of them ends in this call, so refusing
 * it here keeps a baby out of every fight at once.
 */
@Mixin(Mob.class)
public abstract class MobMixin {

	@Inject(method = "setTarget", at = @At("HEAD"), cancellable = true)
	private void babyGolems$noFighting(LivingEntity target, CallbackInfo ci) {
		if (target != null && Babies.is((Mob) (Object) this)) ci.cancel();
	}
}
