package pl.darkworld;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;

import java.util.List;
import java.util.Random;

/** Płaski teren: bedrock, kamień, ziemia, a na wierzchu blok trawy na y=63. */
public final class FlatGrassGenerator extends ChunkGenerator {

    public static final int GRASS_Y = 63;

    @Override
    public void generateSurface(WorldInfo info, Random random, int chunkX, int chunkZ, ChunkData data) {
        int minY = info.getMinHeight();
        data.setRegion(0, minY, 0, 16, minY + 1, 16, Material.BEDROCK);
        data.setRegion(0, minY + 1, 0, 16, GRASS_Y - 3, 16, Material.STONE);
        data.setRegion(0, GRASS_Y - 3, 0, 16, GRASS_Y, 16, Material.DIRT);
        data.setRegion(0, GRASS_Y, 0, 16, GRASS_Y + 1, 16, Material.GRASS_BLOCK);
    }

    @Override
    public Location getFixedSpawnLocation(World world, Random random) {
        return new Location(world, 0.5, GRASS_Y + 1, 0.5);
    }

    /** Jeden biom (równina), żeby kolor trawy był wszędzie taki sam. */
    public static final class PlainsOnly extends BiomeProvider {
        @Override
        public Biome getBiome(WorldInfo info, int x, int y, int z) {
            return Biome.PLAINS;
        }

        @Override
        public List<Biome> getBiomes(WorldInfo info) {
            return List.of(Biome.PLAINS);
        }
    }
}
