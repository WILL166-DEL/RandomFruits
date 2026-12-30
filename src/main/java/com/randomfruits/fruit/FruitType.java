package com.randomfruits.fruit;

import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;

import com.randomfruits.ability.FruitAbilities;

/** Every fruit: its rarity, passive effects and abilities. To add one, add an entry, a texture and translations. */
public enum FruitType {
	FLAME(FruitTier.UNCOMMON, ChatFormatting.GOLD, List.of(passive(MobEffects.FIRE_RESISTANCE, 0)), ParticleTypes.FLAME, false,
			ability(2.0, FruitAbilities::fireBullet), ability(20.0, FruitAbilities::flameFlight), ability(6.0, FruitAbilities::fireBeam)),
	DARK(FruitTier.MYTHICAL, ChatFormatting.DARK_PURPLE, List.of(passive(MobEffects.RESISTANCE, 0)), null, false,
			ability(12.0, FruitAbilities::darkHole), ability(3.0, FruitAbilities::shadowStep), ability(8.0, FruitAbilities::blackSpiral)),
	LIGHT(FruitTier.LEGENDARY, ChatFormatting.YELLOW, List.of(passive(MobEffects.SPEED, 1)), ParticleTypes.END_ROD, false,
			ability(2.5, FruitAbilities::lightRay), ability(10.0, FruitAbilities::lightFlight)),

	TIDE(FruitTier.UNCOMMON, ChatFormatting.BLUE, List.of(passive(MobEffects.WATER_BREATHING, 0)), null, false,
			ability(3.0, FruitAbilities::waterLance), ability(7.0, FruitAbilities::crestRide), ability(9.0, FruitAbilities::undertow)),
	STONE(FruitTier.UNCOMMON, ChatFormatting.GRAY, List.of(passive(MobEffects.RESISTANCE, 0)), null, false,
			ability(4.0, FruitAbilities::boulderToss), ability(18.0, FruitAbilities::bedrockSkin), ability(9.0, FruitAbilities::groundBreaker)),
	GALE(FruitTier.UNCOMMON, ChatFormatting.WHITE, List.of(passive(MobEffects.SPEED, 0)), null, true,
			ability(3.0, FruitAbilities::airBlade), ability(6.0, FruitAbilities::updraft), ability(12.0, FruitAbilities::whirlwind)),
	SPORE(FruitTier.UNCOMMON, ChatFormatting.DARK_GREEN, List.of(passive(MobEffects.LUCK, 0)), null, false,
			ability(5.0, FruitAbilities::sporePod), ability(8.0, FruitAbilities::mushroomHop), ability(14.0, FruitAbilities::rotGarden)),
	HONEY(FruitTier.UNCOMMON, ChatFormatting.GOLD, List.of(passive(MobEffects.REGENERATION, 0)), null, false,
			ability(4.0, FruitAbilities::stickyGlob), ability(20.0, FruitAbilities::sugarRush), ability(14.0, FruitAbilities::angrySwarm)),
	GILDED(FruitTier.UNCOMMON, ChatFormatting.YELLOW, List.of(passive(MobEffects.LUCK, 1), passive(MobEffects.HASTE, 0)), null, false,
			ability(2.5, FruitAbilities::coinToss), ability(22.0, FruitAbilities::goldenGuard), ability(12.0, FruitAbilities::payday)),
	BOUNCE(FruitTier.UNCOMMON, ChatFormatting.GREEN, List.of(passive(MobEffects.JUMP_BOOST, 1)), null, true,
			ability(3.0, FruitAbilities::rubberShot), ability(5.0, FruitAbilities::superJump), ability(9.0, FruitAbilities::bellyFlop)),

	FROST(FruitTier.RARE, ChatFormatting.AQUA, List.of(passive(MobEffects.SPEED, 0)), null, false,
			ability(3.0, FruitAbilities::icicleFan), ability(6.0, FruitAbilities::blackIceSlide), ability(13.0, FruitAbilities::deepWinter)),
	BLOOM(FruitTier.RARE, ChatFormatting.LIGHT_PURPLE, List.of(passive(MobEffects.REGENERATION, 0)), null, false,
			ability(3.0, FruitAbilities::thornFan), ability(16.0, FruitAbilities::petalMend), ability(12.0, FruitAbilities::rootSnare)),
	CALDERA(FruitTier.RARE, ChatFormatting.RED, List.of(passive(MobEffects.FIRE_RESISTANCE, 0)), null, false,
			ability(4.0, FruitAbilities::slagLob), ability(8.0, FruitAbilities::ventLeap), ability(14.0, FruitAbilities::ashfall)),
	ECHO(FruitTier.RARE, ChatFormatting.DARK_AQUA, List.of(passive(MobEffects.HASTE, 0)), null, false,
			ability(3.0, FruitAbilities::doubleNote), ability(18.0, FruitAbilities::tempo), ability(12.0, FruitAbilities::encore)),
	MIRROR(FruitTier.RARE, ChatFormatting.WHITE, List.of(passive(MobEffects.SPEED, 0)), null, false,
			ability(3.0, FruitAbilities::shardSpray), ability(9.0, FruitAbilities::tradePlaces), ability(22.0, FruitAbilities::silverShell)),
	HOWL(FruitTier.RARE, ChatFormatting.DARK_RED, List.of(passive(MobEffects.STRENGTH, 0)), null, false,
			ability(5.0, FruitAbilities::pounce), ability(20.0, FruitAbilities::warHowl), ability(8.0, FruitAbilities::tripleRend)),
	MAGNET(FruitTier.RARE, ChatFormatting.DARK_AQUA, List.of(passive(MobEffects.RESISTANCE, 0)), null, false,
			ability(4.0, FruitAbilities::railSpike), ability(5.0, FruitAbilities::grapple), ability(12.0, FruitAbilities::polarity)),
	DICE(FruitTier.RARE, ChatFormatting.RED, List.of(passive(MobEffects.LUCK, 2)), null, false,
			ability(2.5, FruitAbilities::loadedShot), ability(15.0, FruitAbilities::houseRules), ability(10.0, FruitAbilities::allIn)),

	STORM(FruitTier.LEGENDARY, ChatFormatting.BLUE, List.of(passive(MobEffects.SPEED, 1)), null, false,
			ability(5.0, FruitAbilities::forkedBolt), ability(5.0, FruitAbilities::sparkJump), ability(14.0, FruitAbilities::thunderhead)),
	COMET(FruitTier.LEGENDARY, ChatFormatting.GOLD, List.of(passive(MobEffects.FIRE_RESISTANCE, 0)), ParticleTypes.FIREWORK, true,
			ability(12.0, FruitAbilities::starShower), ability(12.0, FruitAbilities::cometRide), ability(16.0, FruitAbilities::lastLight)),
	WRAITH(FruitTier.LEGENDARY, ChatFormatting.DARK_AQUA, List.of(passive(MobEffects.SPEED, 0)), null, false,
			ability(4.0, FruitAbilities::soulSip), ability(20.0, FruitAbilities::fade), ability(14.0, FruitAbilities::dread)),
	AURORA(FruitTier.LEGENDARY, ChatFormatting.GREEN, List.of(passive(MobEffects.REGENERATION, 0)), ParticleTypes.GLOW, false,
			ability(3.0, FruitAbilities::ribbon), ability(20.0, FruitAbilities::skyWalk), ability(16.0, FruitAbilities::dawn)),

	ORBIT(FruitTier.MYTHICAL, ChatFormatting.DARK_BLUE, List.of(passive(MobEffects.JUMP_BOOST, 1)), ParticleTypes.REVERSE_PORTAL, true,
			ability(6.0, FruitAbilities::pressDown), ability(20.0, FruitAbilities::weightless), ability(18.0, FruitAbilities::moonfall)),
	CLOCKWORK(FruitTier.MYTHICAL, ChatFormatting.GOLD, List.of(passive(MobEffects.HASTE, 1), passive(MobEffects.SPEED, 0)), null, false,
			ability(5.0, FruitAbilities::lostSecond), ability(15.0, FruitAbilities::rewind), ability(18.0, FruitAbilities::stoppedClock)),
	RIFT(FruitTier.MYTHICAL, ChatFormatting.DARK_PURPLE, List.of(passive(MobEffects.RESISTANCE, 0)), null, true,
			ability(5.0, FruitAbilities::riftLance), ability(6.0, FruitAbilities::farStep), ability(16.0, FruitAbilities::scatter)),

	LANTERN(FruitTier.UNCOMMON, ChatFormatting.GOLD, List.of(passive(MobEffects.HASTE, 0)), null, false,
			ability(4.0, FruitAbilities::lampThrow), ability(18.0, FruitAbilities::safeLight), ability(12.0, FruitAbilities::flashburst)),
	NEEDLE(FruitTier.UNCOMMON, ChatFormatting.GRAY, List.of(passive(MobEffects.SPEED, 0)), null, false,
			ability(4.0, FruitAbilities::needleRain), ability(16.0, FruitAbilities::pinCushion), ability(8.0, FruitAbilities::longStitch)),
	INK(FruitTier.UNCOMMON, ChatFormatting.DARK_BLUE, List.of(passive(MobEffects.WATER_BREATHING, 0)), null, false,
			ability(3.0, FruitAbilities::inkBlot), ability(10.0, FruitAbilities::slipAway), ability(13.0, FruitAbilities::spilledSea)),
	PEPPER(FruitTier.UNCOMMON, ChatFormatting.RED, List.of(passive(MobEffects.FIRE_RESISTANCE, 0)), null, false,
			ability(3.0, FruitAbilities::hotBreath), ability(18.0, FruitAbilities::spiceRush), ability(11.0, FruitAbilities::fever)),
	ANCHOR(FruitTier.RARE, ChatFormatting.DARK_AQUA, List.of(passive(MobEffects.RESISTANCE, 0)), null, false,
			ability(5.0, FruitAbilities::chainHaul), ability(16.0, FruitAbilities::moored), ability(11.0, FruitAbilities::shipwreck)),
	MOTH(FruitTier.RARE, ChatFormatting.GRAY, List.of(passive(MobEffects.JUMP_BOOST, 0)), ParticleTypes.WHITE_ASH, true,
			ability(7.0, FruitAbilities::dustCloud), ability(20.0, FruitAbilities::nightFlight), ability(9.0, FruitAbilities::drawnToFlame)),
	BELL(FruitTier.RARE, ChatFormatting.YELLOW, List.of(passive(MobEffects.RESISTANCE, 0)), null, false,
			ability(4.0, FruitAbilities::toll), ability(16.0, FruitAbilities::clearTone), ability(14.0, FruitAbilities::greatSilence)),
	FEAST(FruitTier.RARE, ChatFormatting.GOLD, List.of(passive(MobEffects.SATURATION, 0)), null, false,
			ability(3.0, FruitAbilities::pieToss), ability(20.0, FruitAbilities::secondHelping), ability(12.0, FruitAbilities::foodFight)),
	LEECH(FruitTier.RARE, ChatFormatting.DARK_RED, List.of(passive(MobEffects.REGENERATION, 0)), null, false,
			ability(4.0, FruitAbilities::drain), ability(20.0, FruitAbilities::bloodPact), ability(13.0, FruitAbilities::badHarvest)),
	PUPPET(FruitTier.LEGENDARY, ChatFormatting.LIGHT_PURPLE, List.of(passive(MobEffects.SPEED, 0)), null, false,
			ability(6.0, FruitAbilities::strings), ability(12.0, FruitAbilities::understudy), ability(15.0, FruitAbilities::puppetShow)),
	ECLIPSE(FruitTier.LEGENDARY, ChatFormatting.DARK_PURPLE, List.of(passive(MobEffects.STRENGTH, 0)), null, false,
			ability(5.0, FruitAbilities::crescent), ability(9.0, FruitAbilities::umbraWalk), ability(17.0, FruitAbilities::totality)),
	TOTEM(FruitTier.LEGENDARY, ChatFormatting.GREEN, List.of(passive(MobEffects.RESISTANCE, 0), passive(MobEffects.REGENERATION, 0)), null, false,
			ability(6.0, FruitAbilities::carvedCharge), ability(24.0, FruitAbilities::spiritWard), ability(16.0, FruitAbilities::ancestors)),
	PARADOX(FruitTier.MYTHICAL, ChatFormatting.AQUA, List.of(passive(MobEffects.SPEED, 1), passive(MobEffects.LUCK, 1)), null, true,
			ability(6.0, FruitAbilities::causeAndEffect), ability(7.0, FruitAbilities::elsewhere), ability(18.0, FruitAbilities::unmake)),
	TITAN(FruitTier.MYTHICAL, ChatFormatting.DARK_RED, List.of(passive(MobEffects.STRENGTH, 1), passive(MobEffects.RESISTANCE, 0)), null, true,
			ability(7.0, FruitAbilities::giantStep), ability(11.0, FruitAbilities::mountainLeap), ability(18.0, FruitAbilities::earthshaker)),

	/** Hidden in one block per world; never part of the random drops. */
	GOD(FruitTier.DIVINE, ChatFormatting.YELLOW, List.of(passive(MobEffects.STRENGTH, 4), passive(MobEffects.SPEED, 2),
			passive(MobEffects.REGENERATION, 2), passive(MobEffects.HASTE, 2), passive(MobEffects.SATURATION, 0)), null, true,
			ability(1.0, FruitAbilities::smite), ability(1.0, FruitAbilities::omnipresence), ability(8.0, FruitAbilities::judgement));

	public static final int SLOT_COUNT = 3;
	public static final String[] KEY_NAMES = {"Z", "X", "C"};

	public record Passive(Holder<MobEffect> effect, int amplifier) {
	}

	/** The action returns true when it happened and the cooldown should start. */
	public record Ability(int cooldownTicks, Predicate<ServerPlayer> action) {
	}

	private final String id = name().toLowerCase(Locale.ROOT);
	private final FruitTier tier;
	private final ChatFormatting color;
	private final List<Passive> passives;
	private final @Nullable ParticleOptions flightTrail;
	private final boolean fallProof;
	private final List<Ability> abilities;

	FruitType(FruitTier tier, ChatFormatting color, List<Passive> passives,
			@Nullable ParticleOptions flightTrail, boolean fallProof, Ability... abilities) {
		this.tier = tier;
		this.color = color;
		this.passives = passives;
		this.flightTrail = flightTrail;
		this.fallProof = fallProof;
		this.abilities = List.of(abilities);
	}

	private static Passive passive(Holder<MobEffect> effect, int amplifier) {
		return new Passive(effect, amplifier);
	}

	private static Ability ability(double cooldownSeconds, Predicate<ServerPlayer> action) {
		return new Ability((int) Math.round(cooldownSeconds * 20.0), action);
	}

	public String id() {
		return id;
	}

	public FruitTier tier() {
		return tier;
	}

	public ChatFormatting color() {
		return color;
	}

	public List<Passive> passives() {
		return passives;
	}

	public @Nullable ParticleOptions flightTrail() {
		return flightTrail;
	}

	public boolean fallProof() {
		return fallProof;
	}

	/** Light and Comet fly forward by themselves; the others hover freely. */
	public boolean fliesForward() {
		return this == LIGHT || this == COMET;
	}

	public boolean hasAbility(int slot) {
		return slot >= 0 && slot < abilities.size();
	}

	public Ability ability(int slot) {
		return abilities.get(slot);
	}

	public int cooldown(int slot) {
		return abilities.get(slot).cooldownTicks();
	}

	public Component displayName() {
		return Component.translatable("item.randomfruits." + id + "_fruit").withStyle(color);
	}

	public Component abilityName(int slot) {
		return Component.translatable("ability.randomfruits." + id + "." + KEY_NAMES[slot].toLowerCase(Locale.ROOT));
	}

	public static @Nullable FruitType byId(String id) {
		for (FruitType type : values()) {
			if (type.id.equals(id)) {
				return type;
			}
		}

		return null;
	}
}
