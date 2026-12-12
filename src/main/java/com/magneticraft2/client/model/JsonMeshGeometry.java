package com.magneticraft2.client.model;

import com.google.gson.JsonParseException;
import com.mojang.math.Transformation;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.model.IModelBuilder;
import net.minecraftforge.client.model.geometry.IGeometryBakingContext;
import net.minecraftforge.client.model.geometry.SimpleUnbakedGeometry;
import net.minecraftforge.client.model.pipeline.QuadBakingVertexConsumer;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/** Reload-time baking into the same BakedModel path as vanilla and OBJ. */
public final class JsonMeshGeometry extends SimpleUnbakedGeometry<JsonMeshGeometry> {
    record Triangle(String material, int a, int b, int c) {}
    private final float[][] vertices;
    private final Triangle[] triangles;
    private final boolean blockLocal;
    private final boolean unlit;

    JsonMeshGeometry(float[][] vertices, Triangle[] triangles, boolean blockLocal, boolean unlit) {
        this.vertices = vertices;
        this.triangles = triangles;
        this.blockLocal = blockLocal;
        this.unlit = unlit;
    }

    @Override
    protected void addQuads(IGeometryBakingContext owner, IModelBuilder<?> builder,
                            ModelBaker baker, Function<Material, TextureAtlasSprite> sprites,
                            ModelState state, ResourceLocation location) {
        // Explicit mesh UVs are attached to the vertices. A vanilla cuboid
        // UV-lock request has no defined meaning for arbitrary polygons.
        if (state.isUvLocked())
            throw new JsonParseException("UV lock is unsupported for explicit mesh UVs: " + location);

        Transformation root = owner.getRootTransform();
        Transformation transform = state.getRotation();
        if (!root.isIdentity()) transform = transform.compose(root);
        transform = transform.blockCenterToCorner();

        Map<String, TextureAtlasSprite> materialSprites = new HashMap<>();
        for (Triangle face : triangles) {
            materialSprites.computeIfAbsent(face.material(), name -> {
                if (!owner.hasMaterial(name))
                    throw new JsonParseException("Missing mesh texture alias " + name + " in " + location);
                return sprites.apply(owner.getMaterial(name));
            });
        }

        // All of this is model baking, never a tick/render-time mesh traversal.
        // Transform each indexed vertex only once for this model variant.
        float[][] baked = new float[vertices.length][8];
        for (int i = 0; i < vertices.length; i++) {
            float[] v = vertices[i];
            Vector4f p = new Vector4f(v[0],v[1],v[2],1);
            Vector3f n = new Vector3f(v[5],v[6],v[7]);
            transform.transformPosition(p);
            transform.transformNormal(n);
            n.normalize();
            if (!Float.isFinite(p.x()) || !Float.isFinite(p.y()) || !Float.isFinite(p.z())
                    || !Float.isFinite(n.x()) || !Float.isFinite(n.y()) || !Float.isFinite(n.z()))
                throw new JsonParseException("Non-finite transformed mesh vertex in " + location);
            if (blockLocal && (p.x() < -0.00001F || p.x() > 1.00001F
                    || p.y() < -0.00001F || p.y() > 1.00001F
                    || p.z() < -0.00001F || p.z() > 1.00001F))
                throw new JsonParseException("Block-local mesh transform leaves its cell: " + location);
            baked[i] = new float[]{p.x(),p.y(),p.z(),v[3],v[4],n.x(),n.y(),n.z()};
        }
        QuadBakingVertexConsumer.Buffered consumer = new QuadBakingVertexConsumer.Buffered();
        consumer.setTintIndex(-1);
        // Unlit is explicit opt-in (e.g. the old OBJ preview's ambient
        // material). Ordinary authored meshes use world lighting.
        consumer.setShade(!unlit);
        // No vanilla face-based corner AO for oblique triangles; normal
        // lighting and packed light remain active.
        consumer.setHasAmbientOcclusion(false);
        for (Triangle face : triangles) {
            TextureAtlasSprite sprite = materialSprites.get(face.material());
            float[] a = baked[face.a()], b = baked[face.b()], c = baked[face.c()];
            float nx = (b[1]-a[1])*(c[2]-a[2])-(b[2]-a[2])*(c[1]-a[1]);
            float ny = (b[2]-a[2])*(c[0]-a[0])-(b[0]-a[0])*(c[2]-a[2]);
            float nz = (b[0]-a[0])*(c[1]-a[1])-(b[1]-a[1])*(c[0]-a[0]);
            if (nx*nx+ny*ny+nz*nz <= 1e-20F)
                throw new JsonParseException("Collapsed transformed mesh triangle in " + location);
            // Negative-determinant transforms must not reverse the front face.
            if (nx*a[5]+ny*a[6]+nz*a[7] < 0) {
                float[] swap = b; b = c; c = swap;
                nx = -nx; ny = -ny; nz = -nz;
            }
            consumer.setSprite(sprite);
            consumer.setDirection(Direction.getNearest(a[5],a[6],a[7]));
            vertex(consumer,sprite,a);
            vertex(consumer,sprite,b);
            vertex(consumer,sprite,c);
            // Minecraft's baked primitive has four vertices. Repeat the last
            // corner, giving one triangle and a zero-area second triangle.
            vertex(consumer,sprite,c);
            // A clipping plane or rotated surface is not necessarily a
            // full occluding block face. Keep all triangles unculled here.
            builder.addUnculledFace(consumer.getQuad());
        }
    }

    private void vertex(QuadBakingVertexConsumer consumer, TextureAtlasSprite sprite, float[] v) {
        consumer.vertex(v[0],v[1],v[2]);
        consumer.color(255,255,255,255);
        consumer.uv(sprite.getU(16.0*v[3]),sprite.getV(16.0*v[4]));
        consumer.uv2(unlit ? 240 : 0, unlit ? 240 : 0);
        consumer.normal(v[5],v[6],v[7]);
        consumer.endVertex();
    }
}
