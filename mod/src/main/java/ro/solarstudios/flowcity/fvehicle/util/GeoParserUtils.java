package ro.solarstudios.flowcity.fvehicle.util;

import ro.solarstudios.flowcity.fvehicle.client.EntityRayTracer;
import ro.solarstudios.flowcity.fvehicle.eVehicle;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.annotations.SerializedName;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

@OnlyIn(value=Dist.CLIENT)
public class GeoParserUtils {
    private static final float SCALE = 0.0625f;
    private static final Gson GSON = new GsonBuilder().setLenient().create();

    public static EntityRayTracer.RayTracePart getBodyPart() {
        return BodyPartHolder.INSTANCE;
    }

    public static Map<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList> parseGeoModel(ResourceLocation geoLoc, @Nullable Matrix4f baseMatrix) {
        List<EntityRayTracer.TriangleRayTrace> triangles = GeoParserUtils.generateTriangles(geoLoc, baseMatrix);
        HashMap<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList> map = new HashMap<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList>();
        map.put(GeoParserUtils.getBodyPart(), new EntityRayTracer.TriangleRayTraceList(triangles));
        return map;
    }

    public static Map<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList> parseGeoModel(InputStream stream, @Nullable Matrix4f baseMatrix) {
        List<EntityRayTracer.TriangleRayTrace> triangles = GeoParserUtils.generateTriangles(stream, baseMatrix);
        HashMap<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList> map = new HashMap<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList>();
        map.put(GeoParserUtils.getBodyPart(), new EntityRayTracer.TriangleRayTraceList(triangles));
        return map;
    }

    public static List<EntityRayTracer.TriangleRayTrace> generateTriangles(ResourceLocation geoLoc, @Nullable Matrix4f baseMatrix) {
        try {
            InputStream stream = null;
            Optional resource = Minecraft.getInstance().getResourceManager().getResource(geoLoc);
            if (resource.isPresent()) {
                stream = ((Resource)resource.get()).open();
            } else {
                String classPath = "/assets/" + geoLoc.getNamespace() + "/" + geoLoc.getPath();
                stream = GeoParserUtils.class.getResourceAsStream(classPath);
            }
            if (stream != null) {
                try (InputStream s = stream;){
                    List<EntityRayTracer.TriangleRayTrace> list = GeoParserUtils.generateTriangles(s, baseMatrix);
                    return list;
                }
            }
            eVehicle.LOGGER.warn("Geo model resource not found: {}", geoLoc);
        }
        catch (Exception e) {
            eVehicle.LOGGER.error("Failed to load geo model resource: {}", geoLoc, e);
        }
        return Collections.emptyList();
    }

    /*
     * Unable to fully structure code
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    public static List<EntityRayTracer.TriangleRayTrace> generateTriangles(InputStream stream, @Nullable Matrix4f baseMatrix) {
        triangles = new ArrayList<EntityRayTracer.TriangleRayTrace>();
        if (stream == null) {
            return triangles;
        }
        try {
            reader = new InputStreamReader(stream, StandardCharsets.UTF_8);
            try {
                model = (GeoModelDto)GeoParserUtils.GSON.fromJson((Reader)reader, GeoModelDto.class);
                if (model == null || model.geometry == null || model.geometry.isEmpty()) {
                    var5_7 = triangles;
                    return var5_7;
                }
                rootMatrix = baseMatrix != null ? new Matrix4f((Matrix4fc)baseMatrix) : new Matrix4f();
                var6_10 = model.geometry.iterator();
                block8: while (true) {
                    if (var6_10.hasNext() == false) return triangles;
                    geometry = var6_10.next();
                    if (geometry == null || geometry.bones == null || geometry.bones.isEmpty()) continue;
                    boneMap = new HashMap<String, BoneNode>();
                    rootBones = new ArrayList<BoneNode>();
                    for (BoneDto boneDto : geometry.bones) {
                        if (boneDto == null || boneDto.name == null) continue;
                        node = new BoneNode(boneDto);
                        boneMap.put(boneDto.name, node);
                    }
                    for (BoneDto boneDto : geometry.bones) {
                        if (boneDto == null) continue;
                        if (boneDto.name != null && boneMap.containsKey(boneDto.name)) {
                            node = (BoneNode)boneMap.get(boneDto.name);
                            if (boneDto.parent != null && !boneDto.parent.isEmpty() && boneMap.containsKey(boneDto.parent)) {
                                parentNode = (BoneNode)boneMap.get(boneDto.parent);
                                parentNode.children.add(node);
                                node.parent = parentNode;
                                continue;
                            }
                            rootBones.add(node);
                            continue;
                        }
                        rootBones.add(new BoneNode(boneDto));
                    }
                    visited = new HashSet<String>();
                    var11_15 = rootBones.iterator();
                    while (true) {
                        if (var11_15.hasNext()) ** break;
                        continue block8;
                        root = (BoneNode)var11_15.next();
                        GeoParserUtils.processBoneNode(root, rootMatrix, triangles, visited);
                    }
                    break;
                }
            }
            finally {
                reader.close();
            }
        }
        catch (Exception e) {
            eVehicle.LOGGER.error("Failed to parse geo JSON stream", (Throwable)e);
        }
        return triangles;
    }

    public static List<EntityRayTracer.TriangleRayTrace> generateTrianglesFromGeo(InputStream stream, @Nullable Matrix4f baseMatrix) {
        return GeoParserUtils.generateTriangles(stream, baseMatrix);
    }

    private static void processBoneNode(BoneNode node, Matrix4f parentWorldMatrix, List<EntityRayTracer.TriangleRayTrace> triangles, Set<String> visited) {
        Matrix4f worldBoneMatrix;
        boolean hasScale;
        String name;
        String string = name = node.dto != null ? node.dto.name : null;
        if (name != null) {
            if ("elements".equalsIgnoreCase(name)) {
                return;
            }
            if (visited.contains(name)) {
                eVehicle.LOGGER.warn("Cycle detected in bone hierarchy at bone: {}", name);
                return;
            }
            visited.add(name);
        }
        float[] bPivot = node.dto != null ? node.dto.pivot : null;
        Vector3f bonePivotMC = new Vector3f(bPivot != null && bPivot.length > 0 ? -bPivot[0] * 0.0625f : 0.0f, bPivot != null && bPivot.length > 1 ? bPivot[1] * 0.0625f : 0.0f, bPivot != null && bPivot.length > 2 ? bPivot[2] * 0.0625f : 0.0f);
        Matrix4f localBoneMatrix = new Matrix4f();
        float[] bRot = node.dto != null ? node.dto.rotation : null;
        float[] bScale = node.dto != null ? node.dto.scale : null;
        boolean hasRot = bRot != null && bRot.length >= 3 && (bRot[0] != 0.0f || bRot[1] != 0.0f || bRot[2] != 0.0f);
        boolean bl = hasScale = bScale != null && bScale.length >= 3 && (bScale[0] != 1.0f || bScale[1] != 1.0f || bScale[2] != 1.0f);
        if (hasRot || hasScale) {
            localBoneMatrix.translate((Vector3fc)bonePivotMC);
            if (hasRot) {
                float rx = (float)Math.toRadians(-bRot[0]);
                float ry = (float)Math.toRadians(-bRot[1]);
                float rz = (float)Math.toRadians(bRot[2]);
                localBoneMatrix.rotateZYX(rz, ry, rx);
            }
            if (hasScale) {
                localBoneMatrix.scale(bScale[0], bScale[1], bScale[2]);
            }
            localBoneMatrix.translate(-bonePivotMC.x, -bonePivotMC.y, -bonePivotMC.z);
        }
        node.worldMatrix = worldBoneMatrix = new Matrix4f((Matrix4fc)parentWorldMatrix).mul((Matrix4fc)localBoneMatrix);
        if (node.dto != null && !Boolean.TRUE.equals(node.dto.neverRender)) {
            if (node.dto.cubes != null) {
                for (CubeDto cube : node.dto.cubes) {
                    if (cube == null) continue;
                    GeoParserUtils.processCube(cube, worldBoneMatrix, bonePivotMC, triangles);
                }
            }
            if (node.dto.polyMesh != null) {
                GeoParserUtils.processPolyMesh(node.dto.polyMesh, worldBoneMatrix, triangles);
            }
        }
        for (BoneNode child : node.children) {
            GeoParserUtils.processBoneNode(child, worldBoneMatrix, triangles, visited);
        }
        if (name != null) {
            visited.remove(name);
        }
    }

    private static void processCube(CubeDto cube, Matrix4f worldBoneMatrix, Vector3f bonePivotMC, List<EntityRayTracer.TriangleRayTrace> triangles) {
        Matrix4f cubeTotalMatrix;
        if (cube.origin == null || cube.origin.length < 3 || cube.size == null || cube.size.length < 3) {
            return;
        }
        float inflate = cube.getInflate();
        float minX = -(cube.origin[0] + cube.size[0] + inflate) * 0.0625f;
        float minY = (cube.origin[1] - inflate) * 0.0625f;
        float minZ = (cube.origin[2] - inflate) * 0.0625f;
        float maxX = (-cube.origin[0] + inflate) * 0.0625f;
        float maxY = (cube.origin[1] + cube.size[1] + inflate) * 0.0625f;
        float maxZ = (cube.origin[2] + cube.size[2] + inflate) * 0.0625f;
        float[] cRot = cube.rotation;
        if (cRot != null && cRot.length >= 3 && (cRot[0] != 0.0f || cRot[1] != 0.0f || cRot[2] != 0.0f)) {
            float[] cPivot = cube.pivot;
            Vector3f cubePivotMC = cPivot != null && cPivot.length >= 3 ? new Vector3f(-cPivot[0] * 0.0625f, cPivot[1] * 0.0625f, cPivot[2] * 0.0625f) : bonePivotMC;
            float crx = (float)Math.toRadians(-cRot[0]);
            float cry = (float)Math.toRadians(-cRot[1]);
            float crz = (float)Math.toRadians(cRot[2]);
            Matrix4f localCubeMatrix = new Matrix4f().translate((Vector3fc)cubePivotMC).rotateZYX(crz, cry, crx).translate(-cubePivotMC.x, -cubePivotMC.y, -cubePivotMC.z);
            cubeTotalMatrix = new Matrix4f((Matrix4fc)worldBoneMatrix).mul((Matrix4fc)localCubeMatrix);
        } else {
            cubeTotalMatrix = worldBoneMatrix;
        }
        Vector3f v0 = GeoParserUtils.transformVertex(minX, minY, minZ, cubeTotalMatrix);
        Vector3f v1 = GeoParserUtils.transformVertex(maxX, minY, minZ, cubeTotalMatrix);
        Vector3f v2 = GeoParserUtils.transformVertex(maxX, maxY, minZ, cubeTotalMatrix);
        Vector3f v3 = GeoParserUtils.transformVertex(minX, maxY, minZ, cubeTotalMatrix);
        Vector3f v4 = GeoParserUtils.transformVertex(minX, minY, maxZ, cubeTotalMatrix);
        Vector3f v5 = GeoParserUtils.transformVertex(maxX, minY, maxZ, cubeTotalMatrix);
        Vector3f v6 = GeoParserUtils.transformVertex(maxX, maxY, maxZ, cubeTotalMatrix);
        Vector3f v7 = GeoParserUtils.transformVertex(minX, maxY, maxZ, cubeTotalMatrix);
        GeoParserUtils.addQuadTriangles(triangles, v3, v2, v1, v0);
        GeoParserUtils.addQuadTriangles(triangles, v2, v6, v5, v1);
        GeoParserUtils.addQuadTriangles(triangles, v6, v7, v4, v5);
        GeoParserUtils.addQuadTriangles(triangles, v7, v3, v0, v4);
        GeoParserUtils.addQuadTriangles(triangles, v7, v6, v2, v3);
        GeoParserUtils.addQuadTriangles(triangles, v5, v4, v0, v1);
    }

    private static Vector3f transformVertex(float x, float y, float z, Matrix4f matrix) {
        Vector3f dest = new Vector3f();
        matrix.transformPosition(x, y, z, dest);
        return dest;
    }

    private static void addQuadTriangles(List<EntityRayTracer.TriangleRayTrace> triangles, Vector3f c1, Vector3f c2, Vector3f c3, Vector3f c4) {
        triangles.add(new EntityRayTracer.TriangleRayTrace(new float[]{c1.x, c1.y, c1.z, c2.x, c2.y, c2.z, c4.x, c4.y, c4.z}));
        triangles.add(new EntityRayTracer.TriangleRayTrace(new float[]{c3.x, c3.y, c3.z, c4.x, c4.y, c4.z, c2.x, c2.y, c2.z}));
    }

    private static void processPolyMesh(PolyMeshDto polyMesh, Matrix4f worldBoneMatrix, List<EntityRayTracer.TriangleRayTrace> triangles) {
        if (polyMesh.positions == null || polyMesh.polys == null || !polyMesh.polys.isJsonArray()) {
            return;
        }
        float[] pos = polyMesh.positions;
        Iterator iterator = polyMesh.polys.getAsJsonArray().iterator();
        while (iterator.hasNext()) {
            JsonArray polyArr;
            JsonElement polyEl = (JsonElement)iterator.next();
            if (!polyEl.isJsonArray() || (polyArr = polyEl.getAsJsonArray()).size() < 3) continue;
            Vector3f[] verts = new Vector3f[Math.min(4, polyArr.size())];
            boolean ok = true;
            for (int i = 0; i < verts.length; ++i) {
                JsonElement refEl = polyArr.get(i);
                if (!refEl.isJsonArray() || refEl.getAsJsonArray().size() < 1) {
                    ok = false;
                    break;
                }
                int pIdx = refEl.getAsJsonArray().get(0).getAsInt() * 3;
                if (pIdx < 0 || pIdx + 2 >= pos.length) {
                    ok = false;
                    break;
                }
                verts[i] = GeoParserUtils.transformVertex(-pos[pIdx] * 0.0625f, pos[pIdx + 1] * 0.0625f, pos[pIdx + 2] * 0.0625f, worldBoneMatrix);
            }
            if (!ok) continue;
            triangles.add(new EntityRayTracer.TriangleRayTrace(new float[]{verts[0].x, verts[0].y, verts[0].z, verts[1].x, verts[1].y, verts[1].z, verts[2].x, verts[2].y, verts[2].z}));
            if (verts.length != 4 || !(verts[2].distanceSquared((Vector3fc)verts[3]) > 1.0E-8f)) continue;
            triangles.add(new EntityRayTracer.TriangleRayTrace(new float[]{verts[0].x, verts[0].y, verts[0].z, verts[2].x, verts[2].y, verts[2].z, verts[3].x, verts[3].y, verts[3].z}));
        }
        return;
    }

    private static class BodyPartHolder {
        private static final EntityRayTracer.RayTracePart INSTANCE = new EntityRayTracer.RayTracePart(ItemStack.EMPTY, null);

        private BodyPartHolder() {
        }
    }

    public static class GeoModelDto {
        @SerializedName(value="format_version")
        public String formatVersion;
        @SerializedName(value="minecraft:geometry")
        public List<GeometryDto> geometry;
    }

    public static class GeometryDto {
        @SerializedName(value="description")
        public DescriptionDto description;
        @SerializedName(value="bones")
        public List<BoneDto> bones;
    }

    public static class BoneDto {
        @SerializedName(value="name")
        public String name;
        @SerializedName(value="parent")
        public String parent;
        @SerializedName(value="pivot")
        public float[] pivot;
        @SerializedName(value="rotation")
        public float[] rotation;
        @SerializedName(value="scale")
        public float[] scale;
        @SerializedName(value="cubes")
        public List<CubeDto> cubes;
        @SerializedName(value="poly_mesh")
        public PolyMeshDto polyMesh;
        @SerializedName(value="neverRender")
        public Boolean neverRender;
        @SerializedName(value="reset")
        public Boolean reset;
    }

    private static class BoneNode {
        final BoneDto dto;
        BoneNode parent;
        final List<BoneNode> children = new ArrayList<BoneNode>();
        Matrix4f worldMatrix;

        BoneNode(BoneDto dto) {
            this.dto = dto;
        }
    }

    public static class CubeDto {
        @SerializedName(value="origin")
        public float[] origin;
        @SerializedName(value="size")
        public float[] size;
        @SerializedName(value="pivot")
        public float[] pivot;
        @SerializedName(value="rotation")
        public float[] rotation;
        @SerializedName(value="inflate")
        public Float inflate;
        @SerializedName(value="size_add")
        public Float sizeAdd;
        @SerializedName(value="mirror")
        public Boolean mirror;

        public float getInflate() {
            if (this.inflate != null) {
                return this.inflate.floatValue();
            }
            if (this.sizeAdd != null) {
                return this.sizeAdd.floatValue();
            }
            return 0.0f;
        }
    }

    public static class PolyMeshDto {
        @SerializedName(value="positions")
        public float[] positions;
        @SerializedName(value="polys")
        public JsonElement polys;
    }

    public static class DescriptionDto {
        @SerializedName(value="identifier")
        public String identifier;
        @SerializedName(value="texture_width")
        public float textureWidth = 16.0f;
        @SerializedName(value="texture_height")
        public float textureHeight = 16.0f;
    }
}
