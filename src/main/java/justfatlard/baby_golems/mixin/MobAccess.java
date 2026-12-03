package justfatlard.baby_golems.mixin;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** A baby's goals, to give it its caution and take it away when it grows up. */
@Mixin(Mob.class)
public interface MobAccess {

	@Accessor("goalSelector")
	GoalSelector babyGolems$goals();
}
