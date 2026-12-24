package net.ctd.ctdmod.client.forge.weapon;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Locale;
import net.ctd.ctdmod.CTDMod;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;

/** What tools/models3d/forge_sculpt.py sculpts in Blender. Front is +z, up is +y. */
enum Sculpture {
    SKULL, REAPER, DRAGON, DRAGON_BODY, METEOR, SKULL_SMALL, DRAGON_SMALL, METEOR_SMALL;

    /** The matters it is made of, as the sculpting tool and the shader number them. */
    static final int BONE = 0, DARK = 1, TOOTH = 2, EYE = 3, HORN = 4, HAIR = 5, HIDE = 8, TONGUE = 10;
    private static final int HEADER = 12;
    private static final int POINT = 12;

    /** Receives the corners of the triangles, three after three. */
    interface Corner {
        void add(Vector3f at, Vector3f normal, int light, int edge, int matter);
    }

    private ByteBuffer read() {
        ResourceLocation file = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "models/forge_spirit/" + name().toLowerCase(Locale.ROOT) + ".bin");
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(file)) {
            return ByteBuffer.wrap(in.readAllBytes()).order(ByteOrder.LITTLE_ENDIAN);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    void triangles(Corner out) {
        ByteBuffer data = read();
        float size = data.getFloat(0) / Short.MAX_VALUE;
        int points = data.getInt(4);
        int corners = 3 * data.getInt(8);
        for (int i = 0; i < corners; i++) {
            int p = HEADER + POINT * Short.toUnsignedInt(data.getShort(HEADER + POINT * points + 2 * i));
            // each triangle is made of the matter of its last corner
            int last = HEADER + POINT * Short.toUnsignedInt(data.getShort(HEADER + POINT * points + 2 * (i / 3 * 3 + 2)));
            out.add(new Vector3f(data.getShort(p) * size, data.getShort(p + 2) * size, data.getShort(p + 4) * size),
                    new Vector3f(data.get(p + 6), data.get(p + 7), data.get(p + 8)).normalize(), data.get(p + 9) & 255, data.get(p + 10) & 255, data.get(last + 11));
        }
    }

    Modele.Maille mesh() {
        ByteBufferBuilder memory = new ByteBufferBuilder(3 * read().getInt(8) * DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL.getVertexSize());
        BufferBuilder out = new BufferBuilder(memory, VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL);
        triangles((at, n, light, edge, matter) -> out.addVertex(at.x, at.y, at.z).setUv(0, 0).setColor(light, edge, matter, 255).setNormal(n.x, n.y, n.z));
        return new Modele.Maille(out.buildOrThrow(), memory, 0, 0);
    }
}
