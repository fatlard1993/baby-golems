package justfatlard.baby_golems.mixin;

import justfatlard.baby_golems.Babies;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A baby gold golem has no gilt, so it mends nobody. Emptied at the top of every tick, ahead of the
 * pulse that would spend it, which also undoes the gilt the golem earns back by itself.
 *
 * <p>Pseudo, and offered by {@link justfatlard.baby_golems.GoldGolemMixins} only where gold-golem is installed.
 */
@Pseudo
@Mixin(targets = "justfatlard.gold_golem.GoldGolem")
public abstract class GoldGolemMixin {

	@Shadow
	private int gilt;

	@Inject(method = "aiStep", at = @At("HEAD"))
	private void babyGolems$noGilt(CallbackInfo ci) {
		if (Babies.is((Entity) (Object) this)) this.gilt = 0;
	}
}
