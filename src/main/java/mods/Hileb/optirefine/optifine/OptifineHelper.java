package mods.Hileb.optirefine.optifine;



import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import optifine.OptiFineClassTransformer;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;


public class OptifineHelper {
    private static final byte[] MISSING_RESOURCE = new byte[0];
    private static final OptiFineClassTransformer optifineClassTransformer = new OptiFineClassTransformer();
    private static final ConcurrentMap<String, byte[]> RESOURCE_CACHE = new ConcurrentHashMap<>();

    public static InputStream getOptifineResource(String path) {
        byte[] data = getOptifineResourceBytes(path);
        return data == null ? null : new ByteArrayInputStream(data);
    }

    public static InputStream getOptifineResource(ResourceLocation location) {
        return getOptifineResource(getAssetPath(location));
    }

    public static boolean hasOptifineResource(ResourceLocation location) {
        return getOptifineResourceBytes(getAssetPath(location)) != null;
    }

    public static void clearResourceCache() {
        RESOURCE_CACHE.clear();
    }

    private static byte[] getOptifineResourceBytes(String path) {
        String normalized = path.startsWith("/") ? path.substring(1) : path;
        byte[] data = RESOURCE_CACHE.computeIfAbsent(normalized, key -> {
            byte[] loaded = optifineClassTransformer.getOptiFineResource(key);
            return loaded == null ? MISSING_RESOURCE : loaded;
        });
        return data == MISSING_RESOURCE ? null : data;
    }

    private static String getAssetPath(ResourceLocation location) {
        return "assets/" + location.getNamespace() + "/" + location.getPath();
    }

    @SuppressWarnings("unused")
    public static float getFaceBrightness(EnumFacing facing) {
        return switch (facing) {
            case DOWN -> 0.5F;
            case NORTH, SOUTH -> 0.8F;
            case WEST, EAST -> 0.6F;
            default -> 1.0F;
        };
    }
}
