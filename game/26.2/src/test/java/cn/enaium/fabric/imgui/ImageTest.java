package cn.enaium.fabric.imgui;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.*;
import imgui.ImGui;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;

// Headless stand-ins for the device resources. No GLFW window or live GPU is needed.
public class ImageTest {
    private static class Texture extends GpuTexture {
        private boolean closed;
        Texture(int width, int height) {
            super(USAGE_TEXTURE_BINDING, "mob", GpuFormat.RGBA8_UNORM, width, height, 1, 1);
        }
        public void close() { closed = true; }
        public boolean isClosed() { return closed; }
    }

    private static class View extends GpuTextureView {
        private boolean closed;
        View(Texture texture) { super(texture, 0, 1); }
        public void close() { closed = true; }
        public boolean isClosed() { return closed; }
    }

    private static class Sampler extends GpuSampler {
        public AddressMode getAddressModeU() { return AddressMode.CLAMP_TO_EDGE; }
        public AddressMode getAddressModeV() { return AddressMode.CLAMP_TO_EDGE; }
        public FilterMode getMinFilter() { return FilterMode.NEAREST; }
        public FilterMode getMagFilter() { return FilterMode.NEAREST; }
        public int getMaxAnisotropy() { return 1; }
        public OptionalDouble getMaxLod() { return OptionalDouble.empty(); }
        public void close() {}
    }

    private static View decode(Path path) throws Exception {
        try (var stream = Files.newInputStream(path); var pixels = NativeImage.read(stream)) {
            int transparent = 0, visible = 0;
            for (int pixel : pixels.getPixels()) {
                if ((pixel >>> 24) == 0) transparent++;
                else visible++;
            }
            if (transparent == 0 || visible == 0) throw new AssertionError("Expected transparent and visible pixels");
            System.out.printf("%s: %d transparent, %d visible%n", path.getFileName(), transparent, visible);
            return new View(new Texture(pixels.getWidth(), pixels.getHeight()));
        }
    }

    public static void main(String[] args) throws Exception {
        RenderSystem.initRenderThread();
        var dir = Path.of(args[0]);
        var a = decode(dir.resolve("alligator.png"));
        var b = decode(dir.resolve("angry_archeologist.png"));
        var sampler = new Sampler();
        var registry = TextureBindings.INSTANCE;
        long first = registry.textureId(a, sampler);
        long second = registry.textureId(b, sampler);
        if (first < 2 || first == second || first != registry.textureId(a, sampler)
                || first == registry.textureId(a, new Sampler())) throw new AssertionError("Texture alias");
        ImGui.createContext();
        try {
            var io = ImGui.getIO();
            io.setIniFilename(null);
            io.setDisplaySize(640, 480);
            io.setDeltaTime(1f / 60);
            io.getFonts().addFontDefault();
            io.getFonts().build();
            io.getFonts().setTexID(1);
            ImGui.newFrame();
            var list = ImGui.getBackgroundDrawList();
            list.addText(0, 0, -1, "before");
            list.addImage(first, 0, 30, 64, 94);
            list.addImage(second, 64, 30, 128, 94);
            list.addImage(first, 128, 30, 192, 94, .25f, .25f, .75f, .75f);
            list.addText(0, 110, -1, "after");
            ImGui.render();
            var draws = ImGui.getDrawData();
            var ids = new ArrayList<Long>();
            for (int i = 0; i < draws.getCmdListsCount(); i++)
                for (int j = 0; j < draws.getCmdListCmdBufferSize(i); j++)
                    ids.add(draws.getCmdListCmdBufferTextureId(i, j));
            if (!ids.equals(List.of(1L, first, second, first, 1L))) throw new AssertionError(ids);
            System.out.println("Draw texture IDs " + ids);
        } finally {
            ImGui.destroyContext();
        }
        a.close();
        if (registry.getTexture(first) != null) throw new AssertionError("Closed view still usable");
        registry.clearStale();
        if (registry.getTexture(second).textureView() != b) throw new AssertionError("Live binding lost");
        b.texture().close();
        registry.clearStale();
        if (registry.getTexture(second) != null) throw new AssertionError("Closed texture still usable");
    }
}
