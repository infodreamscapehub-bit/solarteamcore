package ro.solarstudios.flowcity.fvehicle.client.render;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.cache.object.GeoCube;
import software.bernie.geckolib.cache.object.GeoQuad;
import software.bernie.geckolib.cache.object.GeoVertex;
import software.bernie.geckolib.loading.json.raw.Bone;
import software.bernie.geckolib.loading.json.raw.Cube;
import software.bernie.geckolib.loading.json.raw.ModelProperties;
import software.bernie.geckolib.loading.json.raw.PolyMesh;
import software.bernie.geckolib.loading.json.raw.PolysUnion;
import software.bernie.geckolib.loading.object.BakedModelFactory;
import software.bernie.geckolib.loading.object.BoneStructure;
import software.bernie.geckolib.loading.object.GeometryTree;
import software.bernie.geckolib.util.RenderUtils;

@OnlyIn(value=Dist.CLIENT)
public final class VehiclePolyMeshModelFactory
implements BakedModelFactory {
    private static final BakedModelFactory BUILTIN = new BakedModelFactory.Builtin();
    private static final Vec3 NON_FLAT_CUBE_SIZE = new Vec3(1.0, 1.0, 1.0);
    private static final float PIXEL_TO_BLOCK = 0.0625f;
    private static final Set<String> REGISTERED_NAMESPACES = ConcurrentHashMap.newKeySet();

    public static void ensureRegistered() {
        VehiclePolyMeshModelFactory.ensureRegistered("fvehicle");
    }

    public static void ensureRegistered(String namespace) {
        if (namespace != null && REGISTERED_NAMESPACES.add(namespace)) {
            BakedModelFactory.register((String)namespace, (BakedModelFactory)new VehiclePolyMeshModelFactory());
        }
    }

    public BakedGeoModel constructGeoModel(GeometryTree geometryTree) {
        ObjectArrayList bones = new ObjectArrayList();
        Iterator iterator = geometryTree.topLevelBones().values().iterator();
        while (iterator.hasNext()) {
            BoneStructure boneStructure = (BoneStructure)iterator.next();
            bones.add(this.constructBone(boneStructure, geometryTree.properties(), null));
        }
        return new BakedGeoModel((List)bones, geometryTree.properties());
    }

    public GeoBone constructBone(BoneStructure boneStructure, ModelProperties properties, @Nullable GeoBone parent) {
        GeoCube weldedMesh;
        Bone rawBone = boneStructure.self();
        GeoBone newBone = new GeoBone(parent, rawBone.name(), rawBone.mirror(), rawBone.inflate(), rawBone.neverRender(), rawBone.reset());
        Vec3 rot = RenderUtils.arrayToVec((double[])rawBone.rotation());
        Vec3 pivot = RenderUtils.arrayToVec((double[])rawBone.pivot());
        newBone.updateRotation((float)Math.toRadians(-rot.x), (float)Math.toRadians(-rot.y), (float)Math.toRadians(rot.z));
        newBone.updatePivot((float)(-pivot.x), (float)pivot.y, (float)pivot.z);
        for (Cube cube : rawBone.cubes()) {
            newBone.getCubes().add(this.constructCube(cube, properties, newBone));
        }
        PolyMesh polyMesh = rawBone.polyMesh();
        if (polyMesh != null && (weldedMesh = VehiclePolyMeshModelFactory.constructPolyMeshCube(polyMesh, properties, Boolean.TRUE.equals(rawBone.mirror()))) != null) {
            newBone.getCubes().add(weldedMesh);
        }
        Iterator iterator = boneStructure.children().values().iterator();
        while (iterator.hasNext()) {
            BoneStructure child = (BoneStructure)iterator.next();
            newBone.getChildBones().add(this.constructBone(child, properties, newBone));
        }
        return newBone;
    }

    public GeoCube constructCube(Cube cube, ModelProperties properties, GeoBone bone) {
        return BUILTIN.constructCube(cube, properties, bone);
    }

    @Nullable
    public static GeoCube constructPolyMeshCube(PolyMesh polyMesh, ModelProperties properties, boolean mirror) {
        double[] positions = polyMesh.positions();
        double[] normals = polyMesh.normals();
        double[] uvs = polyMesh.uvs();
        PolysUnion polysUnion = polyMesh.polysUnion();
        if (positions == null || uvs == null || polysUnion == null || polysUnion.union() == null) {
            return null;
        }
        double[][][] polys = polysUnion.union();
        if (polys.length == 0) {
            return null;
        }
        boolean normalizedUVs = Boolean.TRUE.equals(polyMesh.normalizedUVs());
        float texW = Math.max(1.0f, (float)properties.textureWidth());
        float texH = Math.max(1.0f, (float)properties.textureHeight());
        ArrayList<GeoQuad> builtQuads = new ArrayList<GeoQuad>(polys.length);
        double[][][] dArray = polys;
        int n = dArray.length;
        int n2 = 0;
        while (true) {
            block12: {
                boolean valid;
                Vector3f avgNormal;
                GeoVertex[] verts;
                double[][] poly;
                block13: {
                    block11: {
                        if (n2 >= n) break block11;
                        poly = dArray[n2];
                        if (poly == null || poly.length < 3) break block12;
                        verts = new GeoVertex[4];
                        avgNormal = new Vector3f();
                        valid = true;
                        break block13;
                    }
                    if (builtQuads.isEmpty()) {
                        return null;
                    }
                    return new GeoCube(builtQuads.toArray(new GeoQuad[0]), Vec3.ZERO, Vec3.ZERO, NON_FLAT_CUBE_SIZE, 0.0, mirror);
                }
                for (int i = 0; i < 4; ++i) {
                    double[] ref = poly[Math.min(i, poly.length - 1)];
                    if (ref == null || ref.length < 3) {
                        valid = false;
                        break;
                    }
                    int pIdx = (int)Math.round(ref[0]) * 3;
                    int nIdx = (int)Math.round(ref[1]) * 3;
                    int uvIdx = (int)Math.round(ref[2]) * 2;
                    if (pIdx < 0 || pIdx + 2 >= positions.length || uvIdx < 0 || uvIdx + 1 >= uvs.length) {
                        valid = false;
                        break;
                    }
                    float vx = (float)(-positions[pIdx]) * 0.0625f;
                    float vy = (float)positions[pIdx + 1] * 0.0625f;
                    float vz = (float)positions[pIdx + 2] * 0.0625f;
                    float u = normalizedUVs ? (float)uvs[uvIdx] : (float)uvs[uvIdx] / texW;
                    float v = normalizedUVs ? (float)uvs[uvIdx + 1] : (float)uvs[uvIdx + 1] / texH;
                    verts[i] = new GeoVertex(new Vector3f(vx, vy, vz), u, v);
                    if (normals == null || nIdx < 0 || nIdx + 2 >= normals.length) continue;
                    avgNormal.add((float)(-normals[nIdx]), (float)normals[nIdx + 1], (float)normals[nIdx + 2]);
                }
                if (valid) {
                    Vector3f e01 = new Vector3f((Vector3fc)verts[1].position()).sub((Vector3fc)verts[0].position());
                    Vector3f e02 = new Vector3f((Vector3fc)verts[2].position()).sub((Vector3fc)verts[0].position());
                    Vector3f e03 = new Vector3f((Vector3fc)verts[3].position()).sub((Vector3fc)verts[0].position());
                    Vector3f winding = new Vector3f((Vector3fc)e01).cross((Vector3fc)e02).add((Vector3fc)new Vector3f((Vector3fc)e02).cross((Vector3fc)e03));
                    if (avgNormal.lengthSquared() < 1.0E-8f) {
                        avgNormal.set((Vector3fc)winding);
                    }
                    if (!(avgNormal.lengthSquared() < 1.0E-10f)) {
                        avgNormal.normalize();
                        if (winding.lengthSquared() > 1.0E-10f && winding.dot((Vector3fc)avgNormal) < 0.0f) {
                            boolean isDegenerateTri = verts[2].position().distanceSquared((Vector3fc)verts[3].position()) < 1.0E-10f;
                            verts = isDegenerateTri ? new GeoVertex[]{verts[0], verts[2], verts[1], verts[1]} : new GeoVertex[]{verts[0], verts[3], verts[2], verts[1]};
                        }
                        Direction dir = Direction.getNearest((float)avgNormal.x(), (float)avgNormal.y(), (float)avgNormal.z());
                        builtQuads.add(new GeoQuad(verts, avgNormal, dir));
                    }
                }
            }
            ++n2;
        }
    }
}
