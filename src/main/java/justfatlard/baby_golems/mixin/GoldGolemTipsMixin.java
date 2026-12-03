package justfatlard.baby_golems.mixin;

import justfatlard.baby_golems.Babies;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * No gilt bar on a baby gold golem's card, since it has none: the card has room for one bar, and a
 * baby's is how far it has grown.
 *
 * <p>Pseudo, and offered by {@link justfatlard.baby_golems.GoldGolemMixins} only where gold-golem is installed.
 */
@Pseudo
@Mixin(targets = "justfatlard.gold_golem.integration.GoldGolemTips")
public abstract class GoldGolemTipsMixin {

	@Inject(method = "gilt", at = @At("HEAD"), cancellable = true)
	private static void babyGolems$noGiltBar(Entity entity, ServerPlayer player, CallbackInfoReturnable<Object> cir) {
		if (Babies.is(entity)) cir.setReturnValue(null);
	}
}
