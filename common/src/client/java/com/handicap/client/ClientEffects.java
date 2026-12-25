package com.handicap.client;

import com.handicap.Episodes;
import com.handicap.client.mixin.GameRendererAccessor;
import com.handicap.Handicap;
import com.handicap.HandicapMod;


import net.minecraft.ChatFormatting;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import java.util.List;
import java.util.ArrayList;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

public final class ClientEffects {
	private static double savedVolume = -1.0;
	private static int vertigoTicks = 0;
	private static int wobbleTick = 0;
	private static Boolean savedSubtitles = null;
	private static ResourceLocation currentEffect = null;

	public static int stackedCount() {
		return currentEffect == null ? 0 : 1 + StackedEffects.count();
	}

	private static java.lang.reflect.Method optifineShadersCheck;
	private static boolean optifineChecked;

	private static boolean optifineShaders() {
		if (!optifineChecked) {
			optifineChecked = true;
			try {
				optifineShadersCheck = Class.forName("net.optifine.Config").getMethod("isShaders");
			} catch (ReflectiveOperationException | LinkageError e) {
				optifineShadersCheck = null;
			}
		}
		if (optifineShadersCheck == null) {
			return false;
		}
		try {
			return (Boolean) optifineShadersCheck.invoke(null);
		} catch (ReflectiveOperationException | RuntimeException e) {
			return false;
		}
	}

	public static boolean filterActive() {
		return currentEffect != null;
	}
	private static int effectTicks = 0;
	private static CameraType lastCameraType = null;
	private static int migraineTicks = 0;
	private static int migraineCooldown = 600;
	private static int flashTicks = 0;
	private static int jumpCurseCooldown = 80;
	private static int sleepwalkTicks = 0;
	private static int sneezeSlowTicks = 0;
	private static int magnetTicks = 0;
	private static boolean magnetLastGround = true;
	private static int stickyLock = 0;
	private static int lastSlot = -1;
	private static boolean postEffectWarned = false;
	private static boolean lastShort = false;
	private static boolean postEffectDumped = false;
	private static boolean textAltered = false;

	private static final ResourceLocation COLOR_BLIND_EFFECT = HandicapMod.id("colorblind");
	private static final ResourceLocation FLIP_EFFECT = HandicapMod.id("flip");
	private static final ResourceLocation MYOPIA_EFFECT = HandicapMod.id("myopia");
	private static final ResourceLocation HYPEROPIA_EFFECT = HandicapMod.id("hyperopia");
	private static final ResourceLocation TUNNEL_EFFECT = HandicapMod.id("tunnel");
	private static final ResourceLocation AGNOSIA_EFFECT = HandicapMod.id("agnosia");
	private static final ResourceLocation DOUBLE_VISION_EFFECT = HandicapMod.id("double_vision");
	private static final ResourceLocation MIGRAINE_EFFECT = HandicapMod.id("migraine");
	private static final ResourceLocation DEREALIZATION_EFFECT = HandicapMod.id("derealization");
	private static final ResourceLocation DRUNK_ID = HandicapMod.id("drunk_client");
	private static final ResourceLocation BLIND_EFFECT = HandicapMod.id("blind");
	private static final ResourceLocation GLOW_1_EFFECT = HandicapMod.id("glow1");
	private static final ResourceLocation GLOW_2_EFFECT = HandicapMod.id("glow2");
	private static final ResourceLocation GLOW_3_EFFECT = HandicapMod.id("glow3");
	private static final ResourceLocation SNEEZE_ID = HandicapMod.id("sneezing_client");
	private static final ResourceLocation MAGNET_ID = HandicapMod.id("magnet_feet_client");

	private static final ResourceLocation LEG_ID = HandicapMod.id("amputated_leg_client");

	private static final String[] FAKE_NAMES = {"Herobrine", "Steve_", "xX_Shadow_Xx", "Entity303"};

	private static Boolean episodePaused = null;

	private ClientEffects() {
	}

	public static boolean active(Handicap d) {
		return ClientState.has(d) && !(ClientState.episodesPaused() && Episodes.HANDICAPS.contains(d));
	}

	private static void tickEpisodes() {
		boolean easy = ClientState.easy() && Episodes.HANDICAPS.stream().anyMatch(ClientState::has);
		Boolean before = episodePaused;
		episodePaused = easy ? ClientState.episodesPaused() : null;
		if (before == null || episodePaused == null || before.equals(episodePaused)) {
			return;
		}
		if (episodePaused) {
			ActionBar.queue(Component.translatable("handicap.message.better").withStyle(ChatFormatting.GREEN), () -> Boolean.TRUE.equals(episodePaused));
		} else {
			ActionBar.queue(Component.translatable("handicap.message.episode"), () -> Boolean.FALSE.equals(episodePaused));
		}
	}

	private static int joinTicks;

	public static boolean serverHasMod() {
		Minecraft mc = Minecraft.getInstance();
		return mc.player == null || mc.hasSingleplayerServer() || ClientState.synced();
	}

	private static void checkServer(Minecraft mc, LocalPlayer p) {
		if (joinTicks < 0) {
			return;
		}
		if (serverHasMod()) {
			joinTicks = -1;
		} else if (++joinTicks >= 100) {
			joinTicks = -1;
			p.sendSystemMessage(Component.translatableWithFallback("handicap.message.no_server",
				"The Handicap mod is not installed on this server: handicaps can't be given here.").withStyle(ChatFormatting.YELLOW));
		}
	}

	public static void tick(Minecraft mc) {
		LocalPlayer p = mc.player;
		if (p == null || mc.level == null) {
			joinTicks = 0;
			refreshText(mc, false);
			restoreSound(mc);
			vertigoTicks = 0;
			currentEffect = null;
			StackedEffects.clear();
			effectTicks = 0;
			lastCameraType = null;
			flashTicks = 0;
			migraineTicks = 0;
			lastSlot = -1;
			episodePaused = null;
			ActionBar.clear();
			return;
		}
		checkServer(mc, p);
		CameraType cameraType = mc.options.getCameraType();
		boolean cameraChanged = lastCameraType != null && cameraType != lastCameraType;
		lastCameraType = cameraType;
		RandomSource rnd = p.getRandom();
		Prosopagnosia.tick(mc);
		refreshText(mc, ClientState.has(Handicap.DYSLEXIA) || Prosopagnosia.active());

		boolean deaf = ClientState.has(Handicap.DEAF);
		boolean partiallyDeaf = ClientState.has(Handicap.PARTIAL_DEAFNESS);
		if (deaf || partiallyDeaf) {
			if (savedVolume < 0) {
				savedVolume = mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).get();
			}
			double target = deaf ? 0.0 : savedVolume * 0.2;
			if (Math.abs(mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).get() - target) > 0.001) {
				mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(target);
			}
			if (deaf && savedSubtitles == null) {
				savedSubtitles = mc.options.showSubtitles().get();
				mc.options.showSubtitles().set(true);
			}
		} else {
			restoreSound(mc);
		}

		if (ClientState.has(Handicap.KLEPTOMANIA)) {
			boolean tried = false;
			while (mc.options.keyDrop.consumeClick()) {
				tried = true;
			}
			if (tried) {
				ActionBar.showIfFree(mc, p, Component.literal("You can't let go of this item!"));
			}
		}

		if (ClientState.has(Handicap.PHANTOM_LIGHT)) {
			if (flashTicks > 0) {
				flashTicks--;
			} else if (rnd.nextInt(900) == 0) {
				flashTicks = 90;
			}
		} else {
			flashTicks = 0;
		}

		if (ClientState.has(Handicap.MIGRAINE)) {
			if (migraineTicks > 0) {
				migraineTicks--;
			} else if (migraineCooldown > 0) {
				migraineCooldown--;
			} else {
				migraineTicks = 400;
				migraineCooldown = 800 + rnd.nextInt(800);
				ActionBar.queue(Component.literal("A migraine is starting..."), () -> migraineTicks > 0);
			}
		} else {
			migraineTicks = 0;
		}

		if (!mc.isPaused()) {
			tickEpisodes();
			ActionBar.tick(mc, p);
		}

		List<ResourceLocation> desired = new ArrayList<>();
		if (active(Handicap.INVERTED_VISION)) {
			desired.add(FLIP_EFFECT);
		}
		if (active(Handicap.DEREALIZATION)) {
			desired.add(DEREALIZATION_EFFECT);
		}
		if (ClientState.has(Handicap.COLOR_BLIND)) {
			desired.add(COLOR_BLIND_EFFECT);
		}
		if (active(Handicap.VISUAL_AGNOSIA)) {
			desired.add(AGNOSIA_EFFECT);
		}
		if (active(Handicap.DOUBLE_VISION)) {
			desired.add(DOUBLE_VISION_EFFECT);
		}
		if (active(Handicap.MYOPIA)) {
			desired.add(MYOPIA_EFFECT);
		}
		if (active(Handicap.HYPEROPIA)) {
			desired.add(HYPEROPIA_EFFECT);
		}
		if (active(Handicap.TUNNEL_VISION)) {
			desired.add(TUNNEL_EFFECT);
		}
		if (migraineTicks > 0) {
			desired.add(MIGRAINE_EFFECT);
		}
		if (flashTicks > 0) {
			desired.add(glowEffect(flashTicks));
		}
		if (active(Handicap.BLIND) && optifineShaders()) {
			desired.add(BLIND_EFFECT);
		}
		if (!desired.isEmpty()) {
			effectTicks++;
			ResourceLocation first = desired.get(0);
			if (!first.equals(currentEffect) || cameraChanged || effectTicks % 100 == 0) {
				setPostEffect(mc, first);
				currentEffect = first;
			}
			StackedEffects.set(desired.subList(1, desired.size()));
		} else if (currentEffect != null) {
			clearPostEffect(mc);
			currentEffect = null;
			StackedEffects.clear();
			effectTicks = 0;
		}

		if (ClientState.has(Handicap.PARAPLEGIA)) {
			p.setSprinting(false);
		}

		if (ClientState.has(Handicap.TINNITUS) && rnd.nextInt(200) == 0) {
			for (int i = 0; i < 3; i++) {
				mc.level.playLocalSound(p.getX(), p.getY(), p.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME,
					SoundSource.PLAYERS, 0.12f, 1.8f + 0.1f * i, false);
			}
		}

		if (ClientState.has(Handicap.HICCUPS) && rnd.nextInt(500) == 0) {
			p.setXRot(Mth.clamp(p.getXRot() - 6.0f, -90.0f, 90.0f));
			mc.level.playLocalSound(p.getX(), p.getY(), p.getZ(), SoundEvents.PLAYER_BURP,
				SoundSource.PLAYERS, 0.5f, 1.8f, false);
		}

		if (ClientState.has(Handicap.SNEEZING) && rnd.nextInt(900) == 0) {
			p.setXRot(Mth.clamp(p.getXRot() + 14.0f, -90.0f, 90.0f));
			sneezeSlowTicks = 10;
			mc.level.playLocalSound(p.getX(), p.getY(), p.getZ(), SoundEvents.PANDA_SNEEZE,
				SoundSource.PLAYERS, 0.8f, 1.0f, false);
		}
		if (sneezeSlowTicks > 0) {
			sneezeSlowTicks--;
		}
		setLocalModifier(p, Attributes.MOVEMENT_SPEED, SNEEZE_ID, -0.8, AttributeModifier.Operation.MULTIPLY_TOTAL,
			ClientState.has(Handicap.SNEEZING) && sneezeSlowTicks > 0);

		if (ClientState.has(Handicap.JUMP_CURSE)) {
			if (jumpCurseCooldown > 0) {
				jumpCurseCooldown--;
			} else if (p.onGround()) {
				Vec3 v = p.getDeltaMovement();
				p.setDeltaMovement(v.x, 0.42, v.z);
				jumpCurseCooldown = 100 + rnd.nextInt(200);
			}
		}

		boolean groundNow = p.onGround();
		if (groundNow && !magnetLastGround) {
			magnetTicks = 30;
		}
		magnetLastGround = groundNow;
		if (magnetTicks > 0) {
			magnetTicks--;
		}
		com.handicap.HandicapRules.clientJumpBlocked = ClientState.has(Handicap.MAGNET_FEET) && magnetTicks > 0;
		boolean shortNow = ClientState.has(Handicap.SHORT);
		if (shortNow != lastShort) {
			lastShort = shortNow;
			p.refreshDimensions();
		}

		if (ClientState.has(Handicap.SLEEPWALKING)) {
			if (sleepwalkTicks > 0) {
				sleepwalkTicks--;
				Vec3 look = p.getLookAngle();
				double len = Math.sqrt(look.x * look.x + look.z * look.z);
				if (len > 0.001) {
					Vec3 v = p.getDeltaMovement();
					p.setDeltaMovement(look.x / len * 0.15, v.y, look.z / len * 0.15);
				}
			} else if (rnd.nextInt(1800) == 0) {
				sleepwalkTicks = 60;
				ActionBar.queue(Component.literal("You are sleepwalking..."), () -> sleepwalkTicks > 0);
			}
		} else {
			sleepwalkTicks = 0;
		}

		int slot = p.getInventory().selected;
		if (lastSlot < 0) {
			lastSlot = slot;
		}
		if (ClientState.has(Handicap.STICKY_HAND)) {
			if (stickyLock > 0) {
				stickyLock--;
				if (slot != lastSlot) {
					p.getInventory().selected = lastSlot;
				}
			} else if (slot != lastSlot) {
				lastSlot = slot;
				stickyLock = 60;
			}
		} else {
			lastSlot = slot;
			stickyLock = 0;
		}

		boolean drunkSlide = false;
		if (ClientState.has(Handicap.DRUNK) && p.onGround()) {
			float friction = mc.level.getBlockState(net.minecraft.core.BlockPos.containing(p.getX(), p.getBoundingBox().minY - 0.5000001, p.getZ())).getBlock().getFriction();
			if (friction > 0.1f && friction < 0.9f) {
				Vec3 v = p.getDeltaMovement();
				float k = 1.04f / friction;
				double x = v.x * k;
				double z = v.z * k;
				double speed = Math.sqrt(x * x + z * z);
				if (speed > 0.6) {
					x = x / speed * 0.6;
					z = z / speed * 0.6;
				}
				p.setDeltaMovement(x, v.y, z);
				drunkSlide = true;
			}
		}
		setLocalModifier(p, Attributes.MOVEMENT_SPEED, DRUNK_ID, -0.77, AttributeModifier.Operation.MULTIPLY_TOTAL, drunkSlide);

		if (ClientState.has(Handicap.HAND_TREMORS) && mc.screen == null && mc.options.keyAttack.isDown() && rnd.nextInt(80) == 0) {
			mc.options.keyAttack.setDown(false);
		}

		setLegModifier(p, ClientState.has(Handicap.AMPUTATED_LEG) && p.onGround());

		if (active(Handicap.PARKINSONS)) {
			p.setYRot(p.getYRot() + (rnd.nextFloat() - 0.5f) * 1.2f);
			p.setXRot(Mth.clamp(p.getXRot() + (rnd.nextFloat() - 0.5f) * 1.2f, -90.0f, 90.0f));
		}

		if (ClientState.has(Handicap.TOURETTES) && rnd.nextInt(200) == 0) {
			float sign = rnd.nextBoolean() ? 1.0f : -1.0f;
			p.setYRot(p.getYRot() + sign * (30.0f + rnd.nextFloat() * 50.0f));
			p.setXRot(Mth.clamp(p.getXRot() + (rnd.nextFloat() - 0.5f) * 40.0f, -90.0f, 90.0f));
		}

		if (ClientState.has(Handicap.CEREBRAL_PALSY) && rnd.nextInt(100) == 0) {
			Vec3 v = p.getDeltaMovement();
			p.setDeltaMovement(v.x + (rnd.nextDouble() - 0.5) * 0.8, v.y, v.z + (rnd.nextDouble() - 0.5) * 0.8);
		}

		if (ClientState.has(Handicap.ADHD) && rnd.nextInt(160) == 0) {
			p.getInventory().selected = rnd.nextInt(9);
		}

		if (ClientState.has(Handicap.VERTIGO)) {
			if (vertigoTicks > 0) {
				vertigoTicks--;
				wobbleTick++;
				p.setYRot(p.getYRot() + 5.0f);
				p.setXRot(Mth.clamp(p.getXRot() + Mth.sin(wobbleTick * 0.2f) * 1.5f, -90.0f, 90.0f));
			} else if (rnd.nextInt(400) == 0) {
				vertigoTicks = 140;
				ActionBar.queue(Component.literal("Everything is spinning around you..."), () -> vertigoTicks > 0);
			}
		} else {
			vertigoTicks = 0;
		}

		if (ClientState.asleep()) {
			p.setXRot(p.getXRot() + (80.0f - p.getXRot()) * 0.15f);
		}

		if (ClientState.seizing()) {
			p.setYRot(p.getYRot() + (rnd.nextFloat() - 0.5f) * 30.0f);
			p.setXRot(Mth.clamp(p.getXRot() + (rnd.nextFloat() - 0.5f) * 20.0f, -90.0f, 90.0f));
		}

		Vec3 motion = p.getDeltaMovement();
		if (!Double.isFinite(motion.x) || !Double.isFinite(motion.y) || !Double.isFinite(motion.z)) {
			p.setDeltaMovement(Vec3.ZERO);
		}

		if (ClientState.has(Handicap.SCHIZOPHRENIA) && rnd.nextInt(600) == 0) {
			if (rnd.nextInt(3) != 0) {
				SoundEvent[] sounds = {
					SoundEvents.CREEPER_PRIMED, SoundEvents.GENERIC_EXPLODE, SoundEvents.ZOMBIE_AMBIENT,
					SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, SoundEvents.SKELETON_AMBIENT, SoundEvents.SKELETON_SHOOT,
					SoundEvents.ENDERMAN_STARE, SoundEvents.ENDERMAN_TELEPORT, SoundEvents.SPIDER_AMBIENT,
					SoundEvents.PIGLIN_ANGRY, SoundEvents.ZOMBIFIED_PIGLIN_ANGRY, SoundEvents.WITCH_AMBIENT,
					SoundEvents.PHANTOM_SWOOP
				};
				SoundEvent sound = sounds[rnd.nextInt(sounds.length)];
				double dx = (rnd.nextDouble() - 0.5) * 12.0;
				double dz = (rnd.nextDouble() - 0.5) * 12.0;
				mc.level.playLocalSound(p.getX() + dx, p.getY(), p.getZ() + dz, sound, SoundSource.HOSTILE, 1.0f, 1.0f, false);
			} else {
				String name = FAKE_NAMES[rnd.nextInt(FAKE_NAMES.length)];
				Component msg = rnd.nextBoolean()
					? Component.translatable("multiplayer.player.joined", name).withStyle(ChatFormatting.YELLOW)
					: Component.literal("<" + name + "> I can see you");
				p.sendSystemMessage(msg);
			}
		}
	}

	private static void refreshText(Minecraft mc, boolean altered) {
		if (altered != textAltered) {
			textAltered = altered;
			mc.getLanguageManager().onResourceManagerReload(mc.getResourceManager());
		}
	}

	private static void restoreSound(Minecraft mc) {
		if (savedSubtitles != null) {
			mc.options.showSubtitles().set(savedSubtitles);
			savedSubtitles = null;
		}
		if (savedVolume >= 0) {
			mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(savedVolume);
			savedVolume = -1.0;
		}
	}

	public static void onShutdown(Minecraft mc) {
		ClientLimbs.clear();
		restoreSound(mc);
		if (currentEffect != null) {
			clearPostEffect(mc);
			currentEffect = null;
			StackedEffects.clear();
			effectTicks = 0;
		}
		lastCameraType = null;
		flashTicks = 0;
		migraineTicks = 0;
		lastSlot = -1;
		ClientState.reset();
		joinTicks = 0;
		vertigoTicks = 0;
	}

	private static void setPostEffect(Minecraft mc, ResourceLocation id) {
		try {
			((GameRendererAccessor) mc.gameRenderer).handicap$loadEffect(id.withPath("shaders/post/" + id.getPath() + ".json"));
		} catch (Throwable t) {
			warnPostEffect(t);
		}
	}

	private static void clearPostEffect(Minecraft mc) {
		mc.gameRenderer.shutdownEffect();
	}

	private static void warnPostEffect(Throwable t) {
		if (!postEffectWarned) {
			postEffectWarned = true;
			HandicapMod.LOGGER.warn("Color Blind: could not change the post effect", t);
		}
	}

	private static ResourceLocation glowEffect(int ticksLeft) {
		int t = 90 - ticksLeft;
		if (t < 15 || t >= 75) {
			return GLOW_1_EFFECT;
		}
		if (t < 30 || t >= 60) {
			return GLOW_2_EFFECT;
		}
		return GLOW_3_EFFECT;
	}

	private static void setLocalModifier(LocalPlayer p, Attribute attribute, ResourceLocation id, double amount,
			AttributeModifier.Operation operation, boolean active) {
		AttributeInstance inst = p.getAttribute(attribute);
		if (inst == null) {
			return;
		}
		java.util.UUID uuid = com.handicap.HandicapRules.modifierId(id);
		boolean present = inst.getModifier(uuid) != null;
		if (active && !present) {
			inst.addPermanentModifier(new AttributeModifier(uuid, id.toString(), amount, operation));
		} else if (!active && present) {
			inst.removeModifier(uuid);
		}
	}

	private static void setLegModifier(LocalPlayer p, boolean active) {
		AttributeInstance inst = p.getAttribute(Attributes.MOVEMENT_SPEED);
		if (inst == null) {
			return;
		}
		java.util.UUID uuid = com.handicap.HandicapRules.modifierId(LEG_ID);
		boolean present = inst.getModifier(uuid) != null;
		if (active && !present) {
			inst.addPermanentModifier(
				new AttributeModifier(uuid, LEG_ID.toString(), -1.0, AttributeModifier.Operation.MULTIPLY_TOTAL));
		} else if (!active && present) {
			inst.removeModifier(uuid);
		}
	}
}
