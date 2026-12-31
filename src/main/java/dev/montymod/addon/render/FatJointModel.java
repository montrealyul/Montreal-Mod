package dev.montymod.addon.render;

import meteordevelopment.meteorclient.renderer.MeshBuilder;
import meteordevelopment.meteorclient.utils.render.color.Color;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.phys.Vec3;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class FatJointModel {
    private static final ModelData MODEL = load();
    private static final float[] TRIANGLES = MODEL.vertices();
    private static final Color WHITE = new Color(255, 255, 255, 255);

    private FatJointModel() {
    }

    public static double axialHalfLength() {
        return MODEL.axialHalfLength();
    }

    public static void appendTo(MeshBuilder mesh, Vec3 origin, Vec3 right, Vec3 up, Vec3 forward, double scale) {
        for (int i = 0; i < TRIANGLES.length; i += 24) {
            mesh.ensureTriCapacity();
            int a = appendVertex(mesh, i, origin, right, up, forward, scale);
            int b = appendVertex(mesh, i + 8, origin, right, up, forward, scale);
            int c = appendVertex(mesh, i + 16, origin, right, up, forward, scale);
            mesh.triangle(a, b, c);
        }
    }

    private static int appendVertex(MeshBuilder mesh, int offset, Vec3 origin, Vec3 right, Vec3 up, Vec3 forward, double scale) {
        double x = TRIANGLES[offset] * scale;
        double y = -TRIANGLES[offset + 1] * scale;
        double z = TRIANGLES[offset + 2] * scale;
        Vec3 position = origin
            .add(right.scale(x))
            .add(forward.scale(y))
            .add(up.scale(z));

        return mesh.vec3(position.x, position.y, position.z)
            .vec2(TRIANGLES[offset + 3], TRIANGLES[offset + 4])
            .color(WHITE)
            .next();
    }

    public static void renderAttached(PoseStack.Pose pose, VertexConsumer vertices, int light, int overlay, double scale) {
        for (int i = 0; i < TRIANGLES.length; i += 24) {
            // entityCutout assembles quads; duplicate the last vertex to preserve each triangle.
            appendAttachedVertex(pose, vertices, light, overlay, scale, i);
            appendAttachedVertex(pose, vertices, light, overlay, scale, i + 8);
            appendAttachedVertex(pose, vertices, light, overlay, scale, i + 16);
            appendAttachedVertex(pose, vertices, light, overlay, scale, i + 16);
        }
    }

    private static void appendAttachedVertex(PoseStack.Pose pose, VertexConsumer vertices, int light, int overlay, double scale, int i) {
        float x = (float) (TRIANGLES[i] * scale);
        float y = (float) (-TRIANGLES[i + 2] * scale);
        float z = (float) (TRIANGLES[i + 1] * scale);
        float nx = TRIANGLES[i + 5];
        float ny = -TRIANGLES[i + 7];
        float nz = TRIANGLES[i + 6];

        vertices.addVertex(pose, x, y, z)
            .setColor(255, 255, 255, 255)
            .setUv(TRIANGLES[i + 3], TRIANGLES[i + 4])
            .setOverlay(overlay)
            .setLight(light)
            .setNormal(pose, nx, ny, nz);
    }

    private static ModelData load() {
        InputStream stream = FatJointModel.class.getResourceAsStream("/assets/monty-mod/models/fat_joint.obj");
        if (stream == null) throw new IllegalStateException("Missing bundled Fat Joint OBJ model.");

        List<float[]> positions = new ArrayList<>();
        List<float[]> textureCoordinates = new ArrayList<>();
        List<float[]> normals = new ArrayList<>();
        List<Float> triangles = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] fields = line.trim().split("\\s+");
                if (fields.length == 0) continue;

                switch (fields[0]) {
                    case "v" -> positions.add(new float[] {
                        Float.parseFloat(fields[1]), Float.parseFloat(fields[2]), Float.parseFloat(fields[3])
                    });
                    case "vt" -> textureCoordinates.add(new float[] {
                        Float.parseFloat(fields[1]), Float.parseFloat(fields[2])
                    });
                    case "vn" -> normals.add(new float[] {
                        Float.parseFloat(fields[1]), Float.parseFloat(fields[2]), Float.parseFloat(fields[3])
                    });
                    case "f" -> addFace(fields, positions, textureCoordinates, normals, triangles);
                    default -> {
                    }
                }
            }
        } catch (IOException | NumberFormatException | IndexOutOfBoundsException e) {
            throw new IllegalStateException("Failed to load bundled Fat Joint OBJ model.", e);
        }

        if (triangles.isEmpty() || triangles.size() % 24 != 0) {
            throw new IllegalStateException("Bundled Fat Joint OBJ has no valid triangle mesh.");
        }

        smoothSurfaceNormals(triangles);

        float minX = Float.POSITIVE_INFINITY;
        float minY = Float.POSITIVE_INFINITY;
        float minZ = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY;
        float maxY = Float.NEGATIVE_INFINITY;
        float maxZ = Float.NEGATIVE_INFINITY;
        for (float[] position : positions) {
            minX = Math.min(minX, position[0]);
            minY = Math.min(minY, position[1]);
            minZ = Math.min(minZ, position[2]);
            maxX = Math.max(maxX, position[0]);
            maxY = Math.max(maxY, position[1]);
            maxZ = Math.max(maxZ, position[2]);
        }

        float centerX = (minX + maxX) / 2;
        float centerY = (minY + maxY) / 2;
        float centerZ = (minZ + maxZ) / 2;
        float axialHalfLength = Math.max(Math.abs(minY - centerY), Math.abs(maxY - centerY));
        for (int i = 0; i < triangles.size(); i += 8) {
            triangles.set(i, triangles.get(i) - centerX);
            triangles.set(i + 1, triangles.get(i + 1) - centerY);
            triangles.set(i + 2, triangles.get(i + 2) - centerZ);
        }

        float[] result = new float[triangles.size()];
        for (int i = 0; i < result.length; i++) result[i] = triangles.get(i);
        return new ModelData(result, axialHalfLength);
    }

    private static void addFace(String[] fields, List<float[]> positions, List<float[]> textureCoordinates, List<float[]> normals, List<Float> triangles) {
        if (fields.length < 4) throw new IllegalStateException("Fat Joint OBJ contains a face with fewer than three vertices.");

        for (int i = 2; i < fields.length - 1; i++) {
            addFaceVertex(fields[1], positions, textureCoordinates, normals, triangles);
            addFaceVertex(fields[i], positions, textureCoordinates, normals, triangles);
            addFaceVertex(fields[i + 1], positions, textureCoordinates, normals, triangles);
        }
    }

    private static void addFaceVertex(String field, List<float[]> positions, List<float[]> textureCoordinates, List<float[]> normals, List<Float> triangles) {
        String[] indices = field.split("/", -1);
        int positionIndex = Integer.parseInt(indices[0]) - 1;
        int textureIndex = Integer.parseInt(indices[1]) - 1;
        int normalIndex = Integer.parseInt(indices[2]) - 1;
        float[] position = positions.get(positionIndex);
        float[] uv = textureCoordinates.get(textureIndex);
        float[] normal = normals.get(normalIndex);

        triangles.add(position[0]);
        triangles.add(position[1]);
        triangles.add(position[2]);
        triangles.add(uv[0]);
        triangles.add(uv[1]);
        triangles.add(normal[0]);
        triangles.add(normal[1]);
        triangles.add(normal[2]);
    }

    private static void smoothSurfaceNormals(List<Float> triangles) {
        int faceCount = triangles.size() / 24;
        FaceNormal[] faceNormals = new FaceNormal[faceCount];
        Map<PositionKey, List<FaceNormal>> adjacentFaces = new HashMap<>();

        for (int face = 0; face < faceCount; face++) {
            int offset = face * 24;
            float ax = triangles.get(offset);
            float ay = triangles.get(offset + 1);
            float az = triangles.get(offset + 2);
            float abx = triangles.get(offset + 8) - ax;
            float aby = triangles.get(offset + 9) - ay;
            float abz = triangles.get(offset + 10) - az;
            float acx = triangles.get(offset + 16) - ax;
            float acy = triangles.get(offset + 17) - ay;
            float acz = triangles.get(offset + 18) - az;

            double nx = aby * acz - abz * acy;
            double ny = abz * acx - abx * acz;
            double nz = abx * acy - aby * acx;
            double area = Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (area <= 1.0e-12) throw new IllegalStateException("Fat Joint OBJ contains a degenerate triangle.");

            FaceNormal normal = new FaceNormal(nx / area, ny / area, nz / area, area);
            faceNormals[face] = normal;
            for (int vertex = 0; vertex < 3; vertex++) {
                int vertexOffset = offset + vertex * 8;
                PositionKey key = PositionKey.of(
                    triangles.get(vertexOffset),
                    triangles.get(vertexOffset + 1),
                    triangles.get(vertexOffset + 2)
                );
                adjacentFaces.computeIfAbsent(key, ignored -> new ArrayList<>()).add(normal);
            }
        }

        for (int face = 0; face < faceCount; face++) {
            int offset = face * 24;
            FaceNormal faceNormal = faceNormals[face];
            for (int vertex = 0; vertex < 3; vertex++) {
                int vertexOffset = offset + vertex * 8;
                PositionKey key = PositionKey.of(
                    triangles.get(vertexOffset),
                    triangles.get(vertexOffset + 1),
                    triangles.get(vertexOffset + 2)
                );

                double nx = 0;
                double ny = 0;
                double nz = 0;
                for (FaceNormal adjacent : adjacentFaces.get(key)) {
                    if (faceNormal.dot(adjacent) < 0.5) continue;
                    nx += adjacent.x() * adjacent.area();
                    ny += adjacent.y() * adjacent.area();
                    nz += adjacent.z() * adjacent.area();
                }

                double length = Math.sqrt(nx * nx + ny * ny + nz * nz);
                triangles.set(vertexOffset + 5, (float) (nx / length));
                triangles.set(vertexOffset + 6, (float) (ny / length));
                triangles.set(vertexOffset + 7, (float) (nz / length));
            }
        }
    }

    private record FaceNormal(double x, double y, double z, double area) {
        private double dot(FaceNormal other) {
            return x * other.x() + y * other.y() + z * other.z();
        }
    }

    private record PositionKey(int x, int y, int z) {
        private static PositionKey of(float x, float y, float z) {
            return new PositionKey(bits(x), bits(y), bits(z));
        }

        private static int bits(float value) {
            return Float.floatToIntBits(value == 0 ? 0 : value);
        }
    }

    private record ModelData(float[] vertices, float axialHalfLength) {
    }
}
