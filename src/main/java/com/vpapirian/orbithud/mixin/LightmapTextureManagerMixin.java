package com.vpapirian.orbithud.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.vpapirian.orbithud.Features;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.client.render.LightmapTextureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Fullbright: the lightmap reads a very high gamma while it's on. The real gamma option is
 * untouched, so nothing odd gets written to options.txt.
 */
@Mixin(LightmapTextureManager.class)
public class LightmapTextureManagerMixin {
	@WrapOperation(method = "update", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/option/SimpleOption;getValue()Ljava/lang/Object;"))
	private Object orbithud$fullbright(SimpleOption<?> option, Operation<Object> original) {
		Object value = original.call(option);
		if (Features.fullbright && option == MinecraftClient.getInstance().options.getGamma()) return 15.0;
		return value;
	}
}
