package net.sevenstars.middleearth.features.generation.map;

import net.sevenstars.middleearth.utils.resources.FileUtils;
import net.sevenstars.middleearth.features.generation.biomes.surface.MapBasedBiomePool;
import net.sevenstars.middleearth.features.generation.biomes.surface.MapBasedCustomBiome;
import org.joml.Vector2i;

import java.awt.*;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.awt.image.ComponentSampleModel;
import java.awt.image.DataBufferByte;
import java.awt.image.DataBufferInt;
import java.awt.image.SinglePixelPackedSampleModel;
import java.awt.image.WritableRaster;

public final class MiddleEarthMapRegion {
    public final static int CALC_REGION_SIZE = MiddleEarthMapConfigs.REGION_SIZE * MiddleEarthMapConfigs.PIXEL_WEIGHT;
    public final Vector2i coordinate;
    // System.nanoTime of a recent lookup, for the runtime's least-recently-used eviction
    volatile long lastUse;
    int hits;
    private final BufferedImage biomeImage;
    private final BufferedImage heightImage;
    private final Pixels biomePixels;
    private final Pixels heightPixels;
    // the images baked to a mapped file (MapRegionStore); null keeps them decoded on the heap as before
    private final MapRegionStore store;

    public MiddleEarthMapRegion(Vector2i coordinate){
        this.coordinate = coordinate;
        String biomePath = MiddleEarthMapConfigs.BIOME_PATH.formatted(MiddleEarthMapConfigs.MAP_ITERATION) + MiddleEarthMapConfigs.IMAGE_NAME.formatted(coordinate.x,coordinate.y);
        String heightPath = MiddleEarthMapConfigs.HEIGHT_PATH + MiddleEarthMapConfigs.IMAGE_NAME.formatted(coordinate.x, coordinate.y);
        lastUse = System.nanoTime();
        store = MAPPED ? MapRegionStore.open(biomePath, heightPath, coordinate.x, coordinate.y) : null;
        if (MAPPED) MapRegionStore.touched(coordinate.x, coordinate.y);
        biomeImage = store != null ? null : FileUtils.getInstance().getRunImage(biomePath);
        heightImage = store != null ? null : FileUtils.getInstance().getRunImage(heightPath);
        biomePixels = biomeImage == null ? null : new Pixels(biomeImage);
        heightPixels = heightImage == null ? null : new Pixels(heightImage);
    }

    // -Dmiddleearth.mappedRegions=false keeps every region's images on the heap
    private static final boolean MAPPED = !"false".equals(System.getProperty("middleearth.mappedRegions"));


    public MapBasedCustomBiome getBiome(int imageX, int imageY){
        if (store != null) return store.hasBiomes() ? store.biome(imageX, imageY) : MapBasedBiomePool.defaultBiome;
        try {
            if(biomeImage != null){
                return MapBasedBiomePool.getBiomeByColor(biomePixels.rgb(imageX, imageY));
            }
        } catch (Exception exception){
            return MapBasedBiomePool.defaultBiome;
        }
        return MapBasedBiomePool.defaultBiome;
    }

    public int getHeightRgb(int imageX, int imageY) {
        if (store != null && store.hasHeights()) return store.heightRgb(imageX, imageY);
        if(heightImage != null){
            return heightPixels.rgb(imageX, imageY);
        }
        return new Color(Math.abs(MapBasedBiomePool.defaultBiome.getHeight()), 1, 0).getRGB();
    }

    /** backed by a mapped file: costs next to no heap, so it never needs purging */
    boolean mapped() {
        return store != null;
    }

    public boolean isInRange(Vector2i playerCoord) {
        int middleCoordinateX = CALC_REGION_SIZE * (coordinate.x + 1) - CALC_REGION_SIZE / 2;
        int middleCoordinateZ = CALC_REGION_SIZE * (coordinate.y + 1) - CALC_REGION_SIZE / 2;
        double distance = Point2D.distance(playerCoord.x, playerCoord.y, middleCoordinateX, middleCoordinateZ);
        return distance < (CALC_REGION_SIZE / 2) + MiddleEarthMapConfigs.BIOME_VALIDATION_DIST_CHECK;
    }

    // BufferedImage.getRGB allocates per pixel, so common layouts are read from their arrays with getRGB's exact value.
    private static final class Pixels {
        private static final int GENERIC = 0;
        private static final int BGR = 1;
        private static final int ABGR = 2;
        private static final int INT_RGB = 3;
        private static final int INT_ARGB = 4;

        private final BufferedImage image;
        private final int width;
        private final int height;
        private final int kind;
        private final byte[] bytes;
        private final int[] ints;

        Pixels(BufferedImage image) {
            this.image = image;
            this.width = image.getWidth();
            this.height = image.getHeight();
            int kind = GENERIC;
            byte[] bytes = null;
            int[] ints = null;
            WritableRaster raster = image.getRaster();
            int type = image.getType();
            if (raster.getSampleModelTranslateX() == 0 && raster.getSampleModelTranslateY() == 0 && raster.getMinX() == 0 && raster.getMinY() == 0) {
                if ((type == BufferedImage.TYPE_3BYTE_BGR || type == BufferedImage.TYPE_4BYTE_ABGR)
                        && raster.getDataBuffer() instanceof DataBufferByte buffer && raster.getSampleModel() instanceof ComponentSampleModel model) {
                    int stride = type == BufferedImage.TYPE_3BYTE_BGR ? 3 : 4;
                    if (model.getPixelStride() == stride && model.getScanlineStride() == stride * width && buffer.getNumBanks() == 1
                            && buffer.getOffset() == 0 && buffer.getSize() >= (long) stride * width * height) {
                        kind = stride == 3 ? BGR : ABGR;
                        bytes = buffer.getData();
                    }
                } else if ((type == BufferedImage.TYPE_INT_RGB || type == BufferedImage.TYPE_INT_ARGB)
                        && raster.getDataBuffer() instanceof DataBufferInt buffer && buffer.getNumBanks() == 1
                        && buffer.getOffset() == 0 && buffer.getSize() >= width * height
                        && raster.getSampleModel() instanceof SinglePixelPackedSampleModel model && model.getScanlineStride() == width) {
                    kind = type == BufferedImage.TYPE_INT_RGB ? INT_RGB : INT_ARGB;
                    ints = buffer.getData();
                }
            }
            this.kind = kind;
            this.bytes = bytes;
            this.ints = ints;
        }

        int rgb(int x, int y) {
            if (kind == GENERIC || x < 0 || y < 0 || x >= width || y >= height) return image.getRGB(x, y);
            int index = y * width + x;
            return switch (kind) {
                case BGR -> {
                    int i = index * 3;
                    yield 0xFF000000 | (bytes[i + 2] & 0xFF) << 16 | (bytes[i + 1] & 0xFF) << 8 | (bytes[i] & 0xFF);
                }
                case ABGR -> {
                    int i = index * 4;
                    yield (bytes[i] & 0xFF) << 24 | (bytes[i + 3] & 0xFF) << 16 | (bytes[i + 2] & 0xFF) << 8 | (bytes[i + 1] & 0xFF);
                }
                case INT_RGB -> (ints[index] & 0xFFFFFF) | 0xFF000000;
                default -> ints[index];
            };
        }
    }
}
