package gcewing.prospecting.survey;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Resolves a placed block to canonical material names for survey storage.
 * Primary source is the NeoForge common block tags ({@code c:ores/<material>}); a registry-path fallback
 * ({@code *_ore}) keeps vanilla ores working in packs that do not tag them.
 */
public final class OreBlockResolver {

    private OreBlockResolver() {}

    public static Set<String> getCanonicalOreNames(BlockState state) {
        if (state == null || state.isAir()) return Collections.emptySet();
        Set<String> result = new LinkedHashSet<String>();
        for (TagKey<Block> tag : state.getTags().toList()) {
            String path = tag.location().getPath();
            if (path.startsWith("ores/")) {
                String material = path.substring("ores/".length());
                int slash = material.lastIndexOf('/');
                if (slash >= 0) material = material.substring(slash + 1);
                addMaterial(result, pascalCase(material));
            }
        }
        Block block = state.getBlock();
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        if (id != null) addFromRegistryPath(result, id.getPath());
        return result;
    }

    public static Set<String> getRegisteredCanonicalBlockOreNames() {
        Set<String> canonicalNames = new TreeSet<String>(String.CASE_INSENSITIVE_ORDER);
        for (Block block : BuiltInRegistries.BLOCK) {
            if (block == Blocks.AIR) continue;
            canonicalNames.addAll(getCanonicalOreNames(block.defaultBlockState()));
        }
        return Collections.unmodifiableSet(canonicalNames);
    }

    private static void addFromRegistryPath(Set<String> result, String path) {
        if ("ancient_debris".equals(path)) {
            addMaterial(result, "Debris");
            return;
        }
        String p = path;
        if (p.startsWith("deepslate_")) p = p.substring("deepslate_".length());
        if (!p.endsWith("_ore")) return;
        String material = p.substring(0, p.length() - "_ore".length());
        if (!material.isEmpty()) addMaterial(result, pascalCase(material));
    }

    private static void addMaterial(Set<String> result, String materialName) {
        String canonical = OreNameNormalizer.normalizeCanonicalName(materialName);
        if (canonical != null) result.add(canonical);
    }

    private static String pascalCase(String snake) {
        StringBuilder out = new StringBuilder();
        for (String part : snake.split("_")) {
            if (part.isEmpty()) continue;
            out.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) out.append(part.substring(1).toLowerCase(Locale.ROOT));
        }
        return out.toString();
    }
}
