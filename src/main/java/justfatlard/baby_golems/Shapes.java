package justfatlard.baby_golems;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import justfatlard.pandorical.api.PandoricalApi;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Mob;
import org.jspecify.annotations.Nullable;

/**
 * What a baby golem looks like on a client with Pandorical: baby shaped, not a grown one shrunk. A
 * big head on a short, narrow body, with stubby arms and legs, built from the golem's own parts
 * resized and moved (Pandorical part transforms), so it keeps its texture, its cracks, its flower
 * and every animation it has.
 *
 * <p>One model for every ingot a baby can have been fed: each grows the proportions a step toward a
 * grown one's, as the size grows, so the last ingot leaves it its kind's own shape. They are made
 * here and registered as assets as the server starts, because the gold golem's are built on top of
 * gold-golem's own body, which is only there to read once every mod has started.
 *
 * <p>The size every client sees is the scale attribute's ({@link Babies}). A baby shape stands
 * shorter than a grown one of the same scale, so each model is drawn larger by exactly that much,
 * which puts its head where the hitbox ends.
 */
public final class Shapes {
	private Shapes() {}

	/** A part's pivot height and how far its cubes reach above and below it, in model units, y down. */
	public record Span(float pivot, float top, float bottom) {}

	/**
	 * Where a golem's parts are, as the game builds its model: the legs, the body, and either a head
	 * and arms of their own beside the body, or (the copper golem) a head and arms hung off the body,
	 * which move with it, reaching {@code nestedTop} above its pivot.
	 *
	 * @param feet the height of the soles: 24 for a model built at the game's usual origin, 0 for one
	 *             whose root is moved down to them
	 */
	public record Frame(float feet, Span legs, Span body, @Nullable Float armPivot, @Nullable Span head, float nestedTop) {

		float adultTop() {
			return head != null ? head.pivot + head.top : body.pivot + nestedTop;
		}
	}

	/** How a newborn's parts compare with a grown one's: width and height of each. */
	public record Proportions(float head, float bodyWidth, float bodyHeight, float armWidth, float armHeight,
			float legWidth, float legHeight) {}

	/** {@code IronGolemModel.createBodyLayer}: head, body, arms and legs all top-level. */
	public static final Frame IRON = new Frame(24F, new Span(11F, -3F, 13F), new Span(-7F, -2F, 15F), -7F,
		new Span(-7F, -12F, -2F), 0F);

	/** {@code CopperGolemModel.createBodyLayer}: its root moved down to the feet, head and arms on the body. */
	public static final Frame COPPER = new Frame(0F, new Span(-5F, 0F, 5F), new Span(-5F, -6F, 0F), null, null, -19F);

	/** A golem's baby: a head nine tenths the size on a body half as wide and tall, short arms, short legs. */
	public static final Proportions GOLEM = new Proportions(0.9F, 0.6F, 0.55F, 0.6F, 0.42F, 0.65F, 0.45F);

	/** The copper golem is already a big head on a little body; its baby has stubby legs. */
	public static final Proportions COPPER_BABY = new Proportions(1F, 1F, 1F, 1F, 1F, 0.9F, 0.45F);

	private static final String GOLD_BODY = "assets/gold-golem-justfatlard/pandorical/entity_models/gold_golem.json";

	/** What a kind's babies are drawn from: its frame, its proportions, and a body to lay them over, if any. */
	private record Design(Frame frame, Proportions proportions, @Nullable JsonObject body) {}

	private static final Map<Kind, Design> DESIGNS = new HashMap<>();

	/** Makes and registers every stage's model. Once per server start, after every mod has started. */
	static void register() {
		DESIGNS.clear();
		DESIGNS.put(Kind.IRON, new Design(IRON, GOLEM, null));
		DESIGNS.put(Kind.COPPER, new Design(COPPER, COPPER_BABY, null));
		goldBody().ifPresent(body -> DESIGNS.put(Kind.GOLD, new Design(frameOf(body), GOLEM, body)));
		for (Map.Entry<Kind, Design> entry : DESIGNS.entrySet()) {
			Kind kind = entry.getKey();
			for (int fed = 0; fed < kind.ingotsToGrow(); fed++) {
				JsonObject model = model(entry.getValue(), (float) fed / kind.ingotsToGrow());
				PandoricalApi.content().registerAsset(assetPath(kind, fed), model.toString().getBytes(StandardCharsets.UTF_8));
			}
		}
	}

	/** Draws a baby with the model for how far it has grown, or as it is if its kind has none. */
	static void dress(Mob baby, Kind kind, int fed) {
		Design design = DESIGNS.get(kind);
		if (design == null) return;
		// A save edited past the last ingot still names a model that exists.
		fed = Math.clamp(fed, 0, kind.ingotsToGrow() - 1);
		Solved shape = solve(design.frame, design.proportions, (float) fed / kind.ingotsToGrow());
		PandoricalApi.entityModels().set(baby, modelId(kind, fed), null, shape.drawScale);
	}

	static void undress(Mob golem) {
		PandoricalApi.entityModels().clear(golem);
	}

	public static Identifier modelId(Kind kind, int fed) {
		return Identifier.fromNamespaceAndPath(Main.MOD_ID, "baby_" + kind.type().getPath() + "_" + fed);
	}

	private static String assetPath(Kind kind, int fed) {
		Identifier id = modelId(kind, fed);
		return "assets/" + id.getNamespace() + "/pandorical/entity_models/" + id.getPath() + ".json";
	}

	/** The transforms, and over the gold golem's body, its body: the model for one stage. */
	static JsonObject model(Design design, float grown) {
		JsonObject model = design.body == null ? new JsonObject() : design.body.deepCopy();
		model.add("transforms", solve(design.frame, design.proportions, grown).transforms);
		return model;
	}

	/** A stage worked out: each part's transform, and how much larger it is drawn to stand full height. */
	public record Solved(JsonObject transforms, float drawScale) {}

	/**
	 * The transforms for a baby {@code grown} of the way to grown, from 0 to 1. Every scale moves from
	 * the newborn's toward 1 by the square of that, slowly at first, so a baby halfway to its size is
	 * still a baby's shape, filling out over the last ingots as an animal does; the offsets are solved from them so the soles stay
	 * on the ground and each part meets the one below it as it does on a grown golem. The arms hang
	 * from the shoulders, wherever the body now puts them.
	 */
	public static Solved solve(Frame frame, Proportions newborn, float grown) {
		grown *= grown;
		float head = lerp(newborn.head(), grown);
		float bodyX = lerp(newborn.bodyWidth(), grown), bodyY = lerp(newborn.bodyHeight(), grown);
		float armX = lerp(newborn.armWidth(), grown), armY = lerp(newborn.armHeight(), grown);
		float legX = lerp(newborn.legWidth(), grown), legY = lerp(newborn.legHeight(), grown);
		Span legs = frame.legs, body = frame.body;
		JsonObject transforms = new JsonObject();

		float legOffset = frame.feet - legY * (legs.pivot + legs.bottom);
		float legTop = legY * (legs.pivot + legs.top) + legOffset;
		transforms.add("right_leg", transform(legX, legY, legX, legOffset));
		transforms.add("left_leg", transform(legX, legY, legX, legOffset));

		float bodyGap = (legs.pivot + legs.top) - (body.pivot + body.bottom);
		float bodyOffset = legTop - bodyGap * bodyY - bodyY * (body.pivot + body.bottom);
		float bodyPivot = bodyY * body.pivot + bodyOffset;
		float bodyTop = bodyY * (body.pivot + body.top) + bodyOffset;
		transforms.add("body", transform(bodyX, bodyY, bodyX, bodyOffset));

		if (frame.armPivot != null) {
			float shoulder = bodyPivot + (frame.armPivot - body.pivot) * bodyY;
			float armOffset = shoulder - frame.armPivot * armY;
			transforms.add("right_arm", transform(armX, armY, armX, armOffset));
			transforms.add("left_arm", transform(armX, armY, armX, armOffset));
		}

		float top;
		if (frame.head != null) {
			Span h = frame.head;
			float headGap = (h.pivot + h.bottom) - (body.pivot + body.top);
			float headOffset = bodyTop + headGap * bodyY - head * (h.pivot + h.bottom);
			top = head * (h.pivot + h.top) + headOffset;
			transforms.add("head", transform(head, head, head, headOffset));
		} else {
			top = bodyPivot + frame.nestedTop * bodyY;
		}
		float tall = (frame.feet - top) / (frame.feet - frame.adultTop());
		return new Solved(transforms, 1F / tall);
	}

	private static float lerp(float newborn, float grown) {
		return newborn + (1F - newborn) * grown;
	}

	private static JsonObject transform(float x, float y, float z, float offsetY) {
		JsonObject transform = new JsonObject();
		transform.add("scale", vector(x, y, z));
		transform.add("offset", vector(0F, offsetY, 0F));
		return transform;
	}

	private static JsonArray vector(float x, float y, float z) {
		JsonArray array = new JsonArray();
		array.add(x);
		array.add(y);
		array.add(z);
		return array;
	}

	/** gold-golem's own body for its golem, as it registered it with Pandorical, where it is installed. */
	private static Optional<JsonObject> goldBody() {
		if (!FabricLoader.getInstance().isModLoaded("gold-golem-justfatlard")) return Optional.empty();
		Optional<byte[]> asset = PandoricalApi.content().asset(GOLD_BODY);
		if (asset.isEmpty()) {
			Main.LOGGER.warn("[{}] gold-golem's body was not found at {}: baby gold golems are drawn as grown ones, smaller",
				Main.MOD_ID, GOLD_BODY);
			return Optional.empty();
		}
		return Optional.of(JsonParser.parseString(new String(asset.get(), StandardCharsets.UTF_8)).getAsJsonObject());
	}

	/** Where a body's parts are, read from its own model: built at the game's usual origin, feet at 24. */
	static Frame frameOf(JsonObject body) {
		JsonObject parts = body.getAsJsonObject("parts");
		Span arm = span(parts.getAsJsonObject("right_arm"));
		return new Frame(24F, span(parts.getAsJsonObject("right_leg")), span(parts.getAsJsonObject("body")),
			arm.pivot, span(parts.getAsJsonObject("head")), 0F);
	}

	private static Span span(JsonObject part) {
		float pivot = part.getAsJsonArray("pivot").get(1).getAsFloat();
		float top = Float.MAX_VALUE, bottom = -Float.MAX_VALUE;
		for (JsonElement element : part.getAsJsonArray("cubes")) {
			JsonObject cube = element.getAsJsonObject();
			float from = cube.getAsJsonArray("origin").get(1).getAsFloat();
			top = Math.min(top, from);
			bottom = Math.max(bottom, from + cube.getAsJsonArray("size").get(1).getAsFloat());
		}
		return new Span(pivot, top, bottom);
	}
}
