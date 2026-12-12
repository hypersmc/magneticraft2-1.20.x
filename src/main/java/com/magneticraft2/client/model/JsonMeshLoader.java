package com.magneticraft2.client.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import net.minecraftforge.client.model.geometry.IGeometryLoader;

/**
 * Format 1: a corner-origin indexed triangle mesh, in blocks.
 * A vertex is [x,y,z,u,v,nx,ny,nz]; UVs use normalized top-left
 * sprite coordinates. Faces are [textureAlias,a,b,c] in outward winding.
 * Parsed only during model loading, with no external mesh dependencies.
 */
public final class JsonMeshLoader implements IGeometryLoader<JsonMeshGeometry> {
    private static final int MAX_VERTICES = 65536;
    private static final int MAX_TRIANGLES = 32768;

    @Override
    public JsonMeshGeometry read(JsonObject json, JsonDeserializationContext context)
            throws JsonParseException {
        try {
            if (integer(json.get("mesh_format"), "mesh_format") != 1)
                throw invalid("Unsupported mesh_format");
            if (!"blocks".equals(string(json.get("units"), "units")))
                throw invalid("Expected units=blocks");
            String space = string(json.get("space"), "space");
            if (!space.equals("block") && !space.equals("component"))
                throw invalid("Expected space=block or component");

            String lighting = json.has("lighting") ? string(json.get("lighting"), "lighting") : "normal";
            if (!lighting.equals("normal") && !lighting.equals("unlit"))
                throw invalid("Expected lighting=normal or unlit");

            JsonArray vertexArray = array(json.get("vertices"), "vertices", MAX_VERTICES);
            float[][] vertices = new float[vertexArray.size()][8];
            for (int i = 0; i < vertices.length; i++) {
                JsonArray row = vertexArray.get(i).getAsJsonArray();
                if (row.size() != 8) throw invalid("Vertex " + i + " must have eight fields");
                float[] v = vertices[i];
                for (int j = 0; j < v.length; j++) {
                    double value = number(row.get(j), "vertex " + i + " field " + j);
                    double low = j < 3 ? (space.equals("block") ? 0 : -64) : j < 5 ? 0 : -1;
                    double high = j < 3 ? (space.equals("block") ? 1 : 64) : 1;
                    if (value < low || value > high)
                        throw invalid("Vertex " + i + " field " + j + " out of range");
                    v[j] = (float) value;
                }
                double length = v[5]*v[5] + v[6]*v[6] + v[7]*v[7];
                if (Math.abs(length - 1) > 0.002)
                    throw invalid("Vertex " + i + " normal must be unit length");
            }

            JsonArray faceArray = array(json.get("triangles"), "triangles", MAX_TRIANGLES);
            JsonMeshGeometry.Triangle[] triangles = new JsonMeshGeometry.Triangle[faceArray.size()];
            for (int i = 0; i < triangles.length; i++) {
                JsonArray row = faceArray.get(i).getAsJsonArray();
                if (row.size() != 4) throw invalid("Triangle " + i + " must have four fields");
                String material = string(row.get(0), "triangle material");
                if (!material.matches("[a-z0-9_]+"))
                    throw invalid("Invalid texture alias " + material);
                int a = index(row.get(1), vertices.length);
                int b = index(row.get(2), vertices.length);
                int c = index(row.get(3), vertices.length);
                float[] p = vertices[a], q = vertices[b], r = vertices[c];
                double ux = q[0]-p[0], uy = q[1]-p[1], uz = q[2]-p[2];
                double vx = r[0]-p[0], vy = r[1]-p[1], vz = r[2]-p[2];
                double nx = uy*vz-uz*vy, ny = uz*vx-ux*vz, nz = ux*vy-uy*vx;
                if (nx*nx + ny*ny + nz*nz <= 1e-20)
                    throw invalid("Degenerate triangle " + i);
                // Reject inconsistent winding rather than silently flipping a mesh.
                for (float[] v : new float[][]{p,q,r}) {
                    if (nx*v[5]+ny*v[6]+nz*v[7] <= 0)
                        throw invalid("Normal disagrees with winding at triangle " + i);
                }
                triangles[i] = new JsonMeshGeometry.Triangle(material,a,b,c);
            }
            return new JsonMeshGeometry(vertices, triangles, space.equals("block"), lighting.equals("unlit"));
        } catch (JsonParseException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new JsonParseException("Invalid Magneticraft2 mesh: " + e.getMessage(), e);
        }
    }

    private static JsonParseException invalid(String message) {
        return new JsonParseException("Magneticraft2 mesh: " + message);
    }

    private static JsonArray array(JsonElement e, String name, int maximum) {
        if (e == null || !e.isJsonArray()) throw invalid("Missing/invalid " + name);
        JsonArray a = e.getAsJsonArray();
        if (a.size() == 0 || a.size() > maximum)
            throw invalid(name + " size must be 1.." + maximum);
        return a;
    }

    private static String string(JsonElement e, String name) {
        if (!(e instanceof JsonPrimitive p) || !p.isString())
            throw invalid(name + " must be a string");
        return p.getAsString();
    }

    private static double number(JsonElement e, String name) {
        if (!(e instanceof JsonPrimitive p) || !p.isNumber())
            throw invalid(name + " must be numeric");
        double n = p.getAsDouble();
        if (!Double.isFinite(n)) throw invalid(name + " must be finite");
        return n;
    }

    private static int integer(JsonElement e, String name) {
        double n = number(e, name);
        if (n != Math.rint(n) || n < Integer.MIN_VALUE || n > Integer.MAX_VALUE)
            throw invalid(name + " must be an integer");
        return (int)n;
    }

    private static int index(JsonElement e, int count) {
        int i = integer(e, "triangle index");
        if (i < 0 || i >= count) throw invalid("Triangle index out of range: " + i);
        return i;
    }
}
