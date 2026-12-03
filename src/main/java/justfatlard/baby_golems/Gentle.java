package justfatlard.baby_golems;

import justfatlard.baby_golems.mixin.MobAccess;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.monster.Enemy;

/**
 * A baby golem does not fight. It never takes a target ({@code MobMixin} refuses one), so a baby iron
 * golem neither hunts monsters nor hits back, and it keeps away from monsters and runs when hurt, as
 * a baby animal does. Growing up gives it its kind's fight back.
 *
 * <p>The two goals are this mod's own subclasses, so they can be told apart from the golem's and
 * taken away again.
 */
public final class Gentle {
	private Gentle() {}

	/** How near a monster comes before a baby backs off. */
	static final float WARY = 10F;

	/** Gives a baby its caution. Said on birth and on every load; a baby that has it already is left alone. */
	static void calm(Mob baby) {
		if (!(baby instanceof PathfinderMob mob)) return;
		GoalSelector goals = ((MobAccess) baby).babyGolems$goals();
		if (goals.getAvailableGoals().stream().anyMatch(wrapped -> wrapped.getGoal() instanceof Flee)) return;
		baby.setTarget(null);
		goals.addGoal(0, new Flee(mob));
		goals.addGoal(1, new Wary(mob));
	}

	/** Grown: back to its kind's own nature. */
	static void free(Mob golem) {
		((MobAccess) golem).babyGolems$goals().removeAllGoals(goal -> goal instanceof Flee || goal instanceof Wary);
	}

	/** Runs when hurt. */
	static final class Flee extends PanicGoal {
		Flee(PathfinderMob baby) {
			super(baby, 1.4);
		}
	}

	/** Keeps its distance from monsters. */
	static final class Wary extends AvoidEntityGoal<LivingEntity> {
		Wary(PathfinderMob baby) {
			super(baby, LivingEntity.class, WARY, 1.0, 1.3, entity -> entity instanceof Enemy);
		}
	}
}
