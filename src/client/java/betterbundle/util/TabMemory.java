package betterbundle.util;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.recipebook.SearchRecipeBookCategory;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.item.crafting.ExtendedRecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Properties;

/** The tab last chosen in each type of recipe book, kept across restarts. */
public final class TabMemory {
    private static final Logger LOGGER = LoggerFactory.getLogger("better-bundle");
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("better-bundle.properties");
    private static final Properties TABS = new Properties();

    static {
        try (var reader = Files.newBufferedReader(FILE)) {
            TABS.load(reader);
        } catch (NoSuchFileException ignored) {
        } catch (IOException | IllegalArgumentException e) {
            LOGGER.warn("Failed to read {}", FILE, e);
        }
    }

    private TabMemory() {}

    public static boolean isLast(RecipeBookType book, ExtendedRecipeBookCategory tab) {
        return id(tab).equals(TABS.getProperty(book.name()));
    }

    public static void save(RecipeBookType book, ExtendedRecipeBookCategory tab) {
        if (isLast(book, tab)) return;
        TABS.setProperty(book.name(), id(tab));
        try (var writer = Files.newBufferedWriter(FILE)) {
            TABS.store(writer, null);
        } catch (IOException e) {
            LOGGER.warn("Failed to save {}", FILE, e);
        }
    }

    private static String id(ExtendedRecipeBookCategory tab) {
        if (tab instanceof RecipeBookCategory category) return BuiltInRegistries.RECIPE_BOOK_CATEGORY.getKey(category).toString();
        return tab instanceof SearchRecipeBookCategory ? "all" : "bundles";
    }
}
