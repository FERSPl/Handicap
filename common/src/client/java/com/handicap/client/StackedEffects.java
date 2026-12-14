package com.handicap.client;

import com.handicap.HandicapMod;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;

public final class StackedEffects {
	private static final Map<ResourceLocation, PostChain> CHAINS = new HashMap<>();
	private static final Set<ResourceLocation> BROKEN = new HashSet<>();
	private static List<ResourceLocation> extras = List.of();
	private static int width;
	private static int height;
	private static int count;

	private StackedEffects() {
	}

	public static void set(List<ResourceLocation> ids) {
		extras = List.copyOf(ids);
		CHAINS.entrySet().removeIf(e -> {
			if (extras.contains(e.getKey())) {
				return false;
			}
			e.getValue().close();
			return true;
		});
	}

	public static void clear() {
		extras = List.of();
		reset();
	}

	public static void reset() {
		for (PostChain chain : CHAINS.values()) {
			chain.close();
		}
		CHAINS.clear();
		BROKEN.clear();
		count = 0;
	}

	public static int count() {
		return count;
	}

	public static void process(float partialTick) {
		if (extras.isEmpty()) {
			count = 0;
			return;
		}
		Minecraft mc = Minecraft.getInstance();
		RenderTarget main = mc.getMainRenderTarget();
		if (main.width != width || main.height != height) {
			width = main.width;
			height = main.height;
			for (PostChain chain : CHAINS.values()) {
				chain.resize(width, height);
			}
		}
		int done = 0;
		for (ResourceLocation id : extras) {
			PostChain chain = CHAINS.get(id);
			if (chain == null) {
				if (BROKEN.contains(id)) {
					continue;
				}
				try {
					chain = new PostChain(mc.getTextureManager(), mc.getResourceManager(), main,
						id.withPath("shaders/post/" + id.getPath() + ".json"));
					chain.resize(width, height);
				} catch (Exception e) {
					BROKEN.add(id);
					HandicapMod.LOGGER.warn("Could not load the {} filter", id, e);
					continue;
				}
				CHAINS.put(id, chain);
			}
			RenderSystem.disableBlend();
			RenderSystem.disableDepthTest();
			RenderSystem.resetTextureMatrix();
			chain.process(partialTick);
			done++;
		}
		count = done;
	}
}
