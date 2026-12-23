package com.handicap.client;

import com.mojang.blaze3d.platform.InputConstants;

import java.util.function.IntConsumer;
import java.util.function.IntFunction;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;

public class StepSlider extends AbstractSliderButton {
	private static final int REPLY_TICKS = 40;

	private final String name;
	private final int[] steps;
	private final IntFunction<String> text;
	private final IntConsumer send;
	private int index;
	private int current;
	private int waiting;
	private int keyStep;
	private boolean held;

	public StepSlider(int x, int y, String name, int[] steps, IntFunction<String> text, IntConsumer send) {
		super(x, y, 150, 20, Component.empty(), 0.0);
		this.name = name;
		this.steps = steps;
		this.text = text;
		this.send = send;
	}

	public void sync(int serverValue) {
		current = serverValue;
		if (held) {
			return;
		}
		if (waiting > 0 && steps[index] != serverValue) {
			waiting--;
			return;
		}
		waiting = 0;
		select(nearest(serverValue));
		updateMessage();
	}

	@Override
	protected void applyValue() {
		held = true;
		select(keyStep == 0 ? (int) Math.round(value * (steps.length - 1))
			: Math.max(0, Math.min(steps.length - 1, index + keyStep)));
	}

	@Override
	protected void updateMessage() {
		String shown = text.apply(held || waiting > 0 ? steps[index] : current);
		Component label = active ? Component.literal(shown).withStyle(style -> style.withColor(HandicapSettingsScreen.VALUE)) : Component.literal(shown);
		setMessage(Component.literal(name + ": ").append(label));
	}

	@Override
	public void onRelease(double mouseX, double mouseY) {
		super.onRelease(mouseX, mouseY);
		commit();
	}

	@Override
	public boolean keyPressed(int key, int scanCode, int modifiers) {
		keyStep = key == InputConstants.KEY_LEFT ? -1 : key == InputConstants.KEY_RIGHT ? 1 : 0;
		boolean handled = super.keyPressed(key, scanCode, modifiers);
		if (keyStep != 0) {
			keyStep = 0;
			commit();
		}
		return handled;
	}

	private void commit() {
		if (!held) {
			return;
		}
		held = false;
		if (steps[index] != current) {
			waiting = REPLY_TICKS;
			send.accept(steps[index]);
		}
		updateMessage();
	}

	private void select(int newIndex) {
		index = newIndex;
		value = (double) index / (steps.length - 1);
	}

	private int nearest(int wanted) {
		int best = 0;
		for (int i = 1; i < steps.length; i++) {
			if (Math.abs(steps[i] - wanted) < Math.abs(steps[best] - wanted)) {
				best = i;
			}
		}
		return best;
	}
}
