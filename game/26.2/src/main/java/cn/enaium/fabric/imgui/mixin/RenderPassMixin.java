package cn.enaium.fabric.imgui.mixin;

import com.mojang.blaze3d.systems.RenderPass;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RenderPass.class)
public interface RenderPassMixin {
    @Accessor("renderArea")
    RenderPass.RenderArea imgui$getRenderArea();
}
