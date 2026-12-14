package com.handicap.fabric.gametest;

import com.handicap.HandicapManager;

import com.mojang.authlib.GameProfile;

import java.util.UUID;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;

public class DeathTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			context.waitTicks(20);
			if (!world.getServer().computeOnServer(server -> HandicapManager.state().keepOnDeath())) {
				throw new AssertionError("keep on death is not on by default");
			}
			die(context, world, "insomnia");
			int kept = count(world);
			if (kept != 1) {
				throw new AssertionError("with keep on death on, the player has " + kept + " handicaps after dying instead of 1");
			}
			world.getServer().runCommand("handicap settings death false");
			context.waitTicks(5);
			boolean flag = context.computeOnClient(mc -> com.handicap.client.ClientState.keepOnDeath());
			if (flag) {
				throw new AssertionError("the client still sees keep on death as on");
			}
			die(context, world, "arthritis");
			context.takeScreenshot("death-own-message");
			int left = count(world);
			if (left != 0) {
				throw new AssertionError("with keep on death off, the player still has " + left + " handicaps after dying");
			}
			context.takeScreenshot("death-lost-handicaps");

			world.getServer().runOnServer(server -> HandicapManager.state().setSync(true));
			world.getServer().runOnServer(server -> {
				GameProfile profile = new GameProfile(UUID.randomUUID(), "TestBuddy");
				ServerPlayer buddy = new ServerPlayer(server, server.overworld(), profile, ClientInformation.createDefault());
				server.getPlayerList().placeNewPlayer(new ProsopagnosiaMultiplayerTest.FakeConnection(), buddy, CommonListenerCookie.createInitial(profile, false));
			});
			context.waitTicks(10);
			world.getServer().runCommand("handicap give @a insomnia");
			context.waitTicks(60);
			world.getServer().runCommand("kill TestBuddy");
			context.waitTicks(10);
			int synced = count(world);
			if (synced != 0) {
				throw new AssertionError("with sync on, the player still has " + synced + " handicaps after another player died");
			}
			context.takeScreenshot("death-sync-other-player");
		}
	}

	private static void die(ClientGameTestContext context, TestSingleplayerContext world, String handicap) {
		world.getServer().runCommand("handicap give @a " + handicap);
		context.waitTicks(5);
		world.getServer().runCommand("kill @a");
		context.waitTicks(20);
		context.runOnClient(mc -> mc.player.respawn());
		context.waitTicks(10);
	}

	private static int count(TestSingleplayerContext world) {
		return world.getServer().computeOnServer(server -> server.getPlayerList().getPlayers().stream()
			.filter(p -> !p.getGameProfile().name().equals("TestBuddy"))
			.mapToInt(p -> HandicapManager.state().get(p.getUUID()).size()).sum());
	}
}
