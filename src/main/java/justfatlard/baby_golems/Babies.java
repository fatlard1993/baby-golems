package justfatlard.baby_golems;

import java.util.List;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.golem.IronGolem;
import org.jspecify.annotations.Nullable;

/**
 * Which golems are babies, how far each has grown, and the size that makes it.
 *
 * <p>A baby is the game's own golem, smaller. Size, health and strength go through the golem's own
 * attributes, which are saved with it and sent to every client, vanilla ones included, so every
 * player sees a baby at its true size with its hitbox to match.
 *
 * <p>A baby does not grow by itself. It grows by the ingot, a step for each, from half a grown one's
 * size at birth to its full size at the last ingot.
 */
public final class Babies {
	private Babies() {}

	/** A newborn's size, health and strength, against a grown one's: a baby animal's half. */
	public static final float NEWBORN = 0.5F;

	/** Ingots fed so far. Present only on a baby: growing up takes it away. */
	public static final AttachmentType<Integer> FED = AttachmentRegistry.createPersistent(
		Identifier.fromNamespaceAndPath(Main.MOD_ID, "fed"), Codec.INT);

	/**
	 * Loads the class, which is what registers {@link #FED}. It must happen at init: a golem read
	 * from a save before then has its fed count thrown away as an unknown attachment, and is no
	 * longer a baby.
	 */
	static void init() {}

	/**
	 * Marks a baby to mods that do not compile against this one, and to command lines:
	 * {@code @e[tag=baby-golems.baby]}. copper-golem-workers reads it to refuse babies programs.
	 */
	public static final String TAG = "baby-golems.baby";

	private static final Identifier SIZE = Identifier.fromNamespaceAndPath(Main.MOD_ID, "baby_size");
	private static final List<Holder<Attribute>> SIZED = List.of(Attributes.SCALE, Attributes.MAX_HEALTH, Attributes.ATTACK_DAMAGE);

	public static boolean is(@Nullable Entity entity) {
		return entity instanceof Mob && entity.hasAttached(FED) && Kind.of(entity) != null;
	}

	public static int fed(Mob baby) {
		return baby.getAttachedOrElse(FED, 0);
	}

	/** How far grown, from 0 at birth to 1. A grown golem is 1. */
	public static float grown(Mob golem) {
		Kind kind = Kind.of(golem);
		if (kind == null || !is(golem)) return 1F;
		return Math.min(1F, (float) fed(golem) / kind.ingotsToGrow());
	}

	/** Its size against a grown one's, this far grown. */
	public static float sizeAt(float grown) {
		return NEWBORN + (1F - NEWBORN) * grown;
	}

	/**
	 * A newborn of {@code parent}'s kind, standing where it stands, finished spawning but not yet
	 * added to the level. Bred or hatched, it is made by a player, as a built golem is: it never
	 * turns on one, and a village does not count it among the golems it raised.
	 */
	static @Nullable Mob newbornBeside(ServerLevel level, Mob parent, EntitySpawnReason reason) {
		if (!(parent.getType().create(level, reason) instanceof Mob baby)) return null;
		baby.snapTo(parent.getX(), parent.getY(), parent.getZ(), parent.getYRot(), 0F);
		baby.finalizeSpawn(level, level.getCurrentDifficultyAt(parent.blockPosition()), reason, null);
		if (baby instanceof IronGolem iron) iron.setPlayerCreated(true);
		born(baby);
		return baby;
	}

	/** Makes a newborn of this golem, at full health for its size. */
	public static void born(Mob baby) {
		baby.setAttached(FED, 0);
		applySize(baby);
		Gentle.calm(baby);
		baby.setHealth(baby.getMaxHealth());
	}

	/**
	 * The size for how far it has grown, written into its attributes. Each modifier has a fixed id,
	 * so saying it again replaces rather than stacks; it is said on every load as well as every
	 * ingot, so the save follows whatever this version thinks a baby's size is, and a baby from before
	 * the tag existed is tagged.
	 */
	public static void applySize(Mob golem) {
		if (!is(golem)) return;
		golem.addTag(TAG);
		AttributeModifier smaller = new AttributeModifier(SIZE, sizeAt(grown(golem)) - 1F, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
		for (Holder<Attribute> attribute : SIZED) {
			AttributeInstance instance = golem.getAttribute(attribute);
			if (instance != null) instance.addOrReplacePermanentModifier(smaller);
		}
		if (golem.getHealth() > golem.getMaxHealth()) golem.setHealth(golem.getMaxHealth());
		golem.refreshDimensions();
		Shapes.dress(golem, Kind.of(golem), fed(golem));
	}

	/** Grown: no longer a baby, and its own full size. */
	static void growUp(Mob golem) {
		golem.removeAttached(FED);
		golem.removeTag(TAG);
		Gentle.free(golem);
		for (Holder<Attribute> attribute : SIZED) {
			AttributeInstance instance = golem.getAttribute(attribute);
			if (instance != null) instance.removeModifier(SIZE);
		}
		golem.refreshDimensions();
		Shapes.undress(golem);
	}

	/**
	 * Whether the golem, grown to {@code grown}, still fits where it stands. A baby that would grow
	 * into a ceiling or a wall and suffocate refuses the ingot instead.
	 */
	static boolean roomToGrow(Mob baby, float grown) {
		float ratio = sizeAt(grown) / sizeAt(grown(baby));
		EntityDimensions bigger = baby.getDimensions(baby.getPose()).scale(ratio);
		return baby.level().noCollision(baby, bigger.makeBoundingBox(baby.position()));
	}
}
