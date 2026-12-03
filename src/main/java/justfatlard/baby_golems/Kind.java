package justfatlard.baby_golems;

import java.util.List;
import java.util.function.Predicate;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * A golem that breeds, by the metal it is made of: the block two grown ones are given to breed, and
 * the ingots a baby is fed to grow.
 *
 * <p>Named by entity type id rather than class, for two reasons. The gold golem belongs to another
 * mod, which this one does not compile against, so a gold golem breeds wherever that mod is
 * installed and nothing breaks where it is not. And the gold golem is an {@code IronGolem}
 * underneath, so a class test would let an iron golem and a gold golem breed together.
 *
 * @param ingotsToGrow how many ingots a newborn is fed before it is grown
 * @param notForBabies what a grown one takes and a baby refuses
 */
public record Kind(Identifier type, Predicate<ItemStack> breedsWith, Item ingot, int ingotsToGrow,
		Predicate<ItemStack> notForBabies) {

	/** Every block of copper, weathered or waxed: all of them are a block of the metal. */
	private static final List<Item> COPPER_BLOCKS = Items.COPPER_BLOCK.asList();

	public static final Kind IRON = new Kind(Identifier.withDefaultNamespace("iron_golem"),
		stack -> stack.is(Items.IRON_BLOCK), Items.IRON_INGOT, 24, stack -> false);
	public static final Kind COPPER = new Kind(Identifier.withDefaultNamespace("copper_golem"),
		stack -> COPPER_BLOCKS.stream().anyMatch(stack::is), Items.COPPER_INGOT, 9, stack -> false);
	public static final Kind GOLD = new Kind(Identifier.fromNamespaceAndPath("gold-golem-justfatlard", "gold_golem"),
		stack -> stack.is(Items.GOLD_BLOCK), Items.GOLD_INGOT, 24,
		// A baby gold golem has no gilt to top up (GoldGolemMixin), so it takes no nugget or carrot for it.
		stack -> stack.is(Items.GOLD_NUGGET) || stack.is(Items.GOLDEN_CARROT));

	private static final List<Kind> ALL = List.of(IRON, COPPER, GOLD);

	/** What kind of breeding golem this is, or null for anything else. */
	public static @Nullable Kind of(@Nullable Entity entity) {
		if (entity == null) return null;
		Identifier type = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
		for (Kind kind : ALL) {
			if (kind.type.equals(type)) return kind;
		}
		return null;
	}
}
