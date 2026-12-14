package com.handicap.neoforge;

import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import com.handicap.WheelchairEntity;
import net.neoforged.neoforge.registries.RegisterEvent;

import com.handicap.HandicapContent;
import com.handicap.HandicapMod;
import com.handicap.client.ClientState;
import com.handicap.client.ClientEffects;
import com.handicap.client.HandicapSettingsScreen;
import com.handicap.client.HandicapHud;
import com.handicap.client.WheelchairModel;
import com.handicap.client.WheelchairRenderer;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.GameShuttingDownEvent;

// Only loaded on the physical client, so client classes are safe here.
@Mod(value = HandicapMod.MOD_ID, dist = Dist.CLIENT)
public class HandicapNeoForgeClient {
	public HandicapNeoForgeClient(IEventBus modBus, ModContainer container) {
		ClientState.sender = payload -> ClientPacketDistributor.sendToServer(payload);
		modBus.addListener(this::registerKeys);
		modBus.addListener(this::registerLayers);
		modBus.addListener(this::registerModelLayers);
		modBus.addListener(this::registerRenderers);

		container.registerExtensionPoint(IConfigScreenFactory.class, (modContainer, parent) -> new HandicapSettingsScreen(parent));

		NeoForge.EVENT_BUS.addListener(this::onClientTickPre);
		NeoForge.EVENT_BUS.addListener(this::onClientTickPost);
		NeoForge.EVENT_BUS.addListener(this::onLoggingOut);
		NeoForge.EVENT_BUS.addListener(this::onShuttingDown);
	}

	private void registerKeys(RegisterKeyMappingsEvent event) {
		KeyMapping.Category category = new KeyMapping.Category(HandicapMod.id("main"));
		event.registerCategory(category);
		event.register(HandicapHud.createKey(category));
	}

	private void registerLayers(RegisterHudLayersEvent event) {
		event.registerBelow(VanillaHudLayers.CHAT, HandicapMod.id("list"),
			HandicapHud::render);
	}

	private void registerModelLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
		event.registerLayerDefinition(WheelchairModel.LAYER, WheelchairModel::createBodyLayer);
	}

	private void registerRenderers(RegisterEvent event) {
		EntityRendererProvider<WheelchairEntity> provider = WheelchairRenderer::new;
		event.register(BuiltInClientRegistries.ENTITY_RENDERER.key(), helper -> helper.register(HandicapContent.WHEELCHAIR_ID, provider));
	}

	private void onClientTickPre(ClientTickEvent.Pre event) {
		ClientEffects.tick(Minecraft.getInstance());
	}

	private void onClientTickPost(ClientTickEvent.Post event) {
		HandicapHud.tick();
	}

	private void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
		ClientEffects.onShutdown(Minecraft.getInstance());
	}

	private void onShuttingDown(GameShuttingDownEvent event) {
		ClientEffects.onShutdown(Minecraft.getInstance());
	}
}
