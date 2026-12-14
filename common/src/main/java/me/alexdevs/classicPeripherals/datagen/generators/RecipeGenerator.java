package me.alexdevs.classicPeripherals.datagen.generators;

import dan200.computercraft.api.ComputerCraftTags;
import dan200.computercraft.shared.ModRegistry;
import me.alexdevs.classicPeripherals.ClassicPeripherals;
import me.alexdevs.classicPeripherals.peripherals.nfc.item.NfcCardRecipe;
import me.alexdevs.classicPeripherals.peripherals.rfid.item.RfidBadgeRecipe;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.NonNull;

import java.util.concurrent.CompletableFuture;

public class RecipeGenerator extends RecipeProvider {

    public RecipeGenerator(PackOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
        super(output, registriesFuture);
    }

    @Override
    public void buildRecipes(@NonNull RecipeOutput output) {

        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, me.alexdevs.classicPeripherals.ModRegistry.Blocks.TOWER_BASE.get())
                .pattern("ici")
                .pattern("iai")
                .pattern("ImI")
                .define('i', Items.IRON_INGOT)
                .define('c', ModRegistry.Items.CABLE.get())
                .define('a', Items.AMETHYST_SHARD)
                .define('I', Items.IRON_BLOCK)
                .define('m', ComputerCraftTags.Items.WIRED_MODEM)
                .unlockedBy("has_modem", has(ComputerCraftTags.Items.WIRED_MODEM))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, me.alexdevs.classicPeripherals.ModRegistry.Blocks.TOWER_SEGMENT.get())
                .pattern("ici")
                .pattern("ici")
                .pattern("ici")
                .define('i', Items.IRON_BARS)
                .define('c', ModRegistry.Items.CABLE.get())
                .unlockedBy("has_tower_base", has(me.alexdevs.classicPeripherals.ModRegistry.Blocks.TOWER_BASE.get()))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, me.alexdevs.classicPeripherals.ModRegistry.Blocks.TOWER_HEAD.get())
                .pattern("cmc")
                .pattern("msm")
                .pattern("cmc")
                .define('s', me.alexdevs.classicPeripherals.ModRegistry.Blocks.TOWER_SEGMENT.get())
                .define('m', ModRegistry.Items.WIRELESS_MODEM_ADVANCED.get())
                .define('c', me.alexdevs.classicPeripherals.ModRegistry.Items.COPPER_COIL.get())
                .unlockedBy("has_tower_segment", has(me.alexdevs.classicPeripherals.ModRegistry.Blocks.TOWER_SEGMENT.get()))
                .unlockedBy("has_copper_coil", has(me.alexdevs.classicPeripherals.ModRegistry.Items.COPPER_COIL.get()))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, me.alexdevs.classicPeripherals.ModRegistry.Blocks.ANTENNA.get())
                .pattern(" m ")
                .pattern("mcm")
                .pattern(" M ")
                .define('m', ModRegistry.Items.WIRELESS_MODEM_NORMAL.get())
                .define('c', ModRegistry.Items.CABLE.get())
                .define('M', ComputerCraftTags.Items.WIRED_MODEM)
                .unlockedBy("has_modem", has(ComputerCraftTags.Items.WIRED_MODEM))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, me.alexdevs.classicPeripherals.ModRegistry.Items.COPPER_COIL.get(), 2)
                .pattern("ccc")
                .pattern("cwc")
                .pattern("ccc")
                .define('w', ItemTags.PLANKS)
                .define('c', Items.COPPER_INGOT)
                .unlockedBy("has_copper", has(Items.COPPER_INGOT))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, me.alexdevs.classicPeripherals.ModRegistry.Blocks.NFC_READER.get())
                .pattern("sss")
                .pattern("srs")
                .pattern("scs")
                .define('s', Items.STONE)
                .define('r', Items.REDSTONE)
                .define('c', me.alexdevs.classicPeripherals.ModRegistry.Items.COPPER_COIL.get())
                .unlockedBy("has_copper", has(Items.COPPER_INGOT))
                .save(output);

        ShapelessRecipeBuilder.shapeless(RecipeCategory.REDSTONE, me.alexdevs.classicPeripherals.ModRegistry.Items.NFC_CARD.get())
                .requires(Items.PAPER)
                .requires(Items.REDSTONE)
                .requires(Items.COPPER_INGOT)
                .unlockedBy("has_copper", has(Items.COPPER_INGOT))
                .save(output);

        SpecialRecipeBuilder.special(NfcCardRecipe::new)
                .save(output, "nfc_card_dye");

        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, me.alexdevs.classicPeripherals.ModRegistry.Items.RFID_BADGE.get())
                .pattern(" n ")
                .pattern("ncn")
                .pattern(" n ")
                .define('n', Items.IRON_NUGGET)
                .define('c', me.alexdevs.classicPeripherals.ModRegistry.Items.COPPER_COIL.get())
                .unlockedBy("has_copper", has(Items.COPPER_INGOT))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, me.alexdevs.classicPeripherals.ModRegistry.Blocks.RFID_SCANNER.get())
                .pattern("sss")
                .pattern("scs")
                .pattern("sss")
                .define('s', Items.STONE)
                .define('c', me.alexdevs.classicPeripherals.ModRegistry.Items.COPPER_COIL.get())
                .unlockedBy("has_copper", has(Items.COPPER_INGOT))
                .save(output);

        SpecialRecipeBuilder.special(RfidBadgeRecipe::new)
                .save(output, "rfid_badge_dye");

        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, me.alexdevs.classicPeripherals.ModRegistry.Blocks.CRYPTOGRAPHIC_ACCELERATOR.get())
                .pattern("ici")
                .pattern("cdc")
                .pattern("ici")
                .define('d', Items.DIAMOND)
                .define('i', Items.IRON_INGOT)
                .define('c', Items.COMPARATOR)
                .unlockedBy("has_diamond", has(Items.DIAMOND))
                .unlockedBy("has_comparator", has(Items.COMPARATOR))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, me.alexdevs.classicPeripherals.ModRegistry.Blocks.SCANNER.get())
                .pattern("sss")
                .pattern("sos")
                .pattern("srs")
                .define('s', Items.STONE)
                .define('o', Items.OBSERVER)
                .define('r', Items.REDSTONE)
                .unlockedBy("has_observer", has(Items.OBSERVER))
                .save(output);

        ShapelessRecipeBuilder.shapeless(RecipeCategory.REDSTONE, me.alexdevs.classicPeripherals.ModRegistry.Blocks.CRYPTOGRAPHIC_ACCELERATOR_SLIM.get())
                .requires(me.alexdevs.classicPeripherals.ModRegistry.Blocks.CRYPTOGRAPHIC_ACCELERATOR.get())
                .unlockedBy("has_crypto_accelerator", has(me.alexdevs.classicPeripherals.ModRegistry.Blocks.CRYPTOGRAPHIC_ACCELERATOR.get()))
                .save(output, id("crypto_accelerator_full_to_slim"));

        ShapelessRecipeBuilder.shapeless(RecipeCategory.REDSTONE, me.alexdevs.classicPeripherals.ModRegistry.Blocks.CRYPTOGRAPHIC_ACCELERATOR.get())
                .requires(me.alexdevs.classicPeripherals.ModRegistry.Blocks.CRYPTOGRAPHIC_ACCELERATOR_SLIM.get())
                .unlockedBy("has_crypto_accelerator_slim", has(me.alexdevs.classicPeripherals.ModRegistry.Blocks.CRYPTOGRAPHIC_ACCELERATOR.get()))
                .save(output, id("crypto_accelerator_slim_to_full"));

        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, me.alexdevs.classicPeripherals.ModRegistry.Blocks.PRESENCE_SENSOR.get())
                .pattern("sss")
                .pattern("ses")
                .pattern("sqs")
                .define('s', Items.STONE)
                .define('e', Items.ENDER_EYE)
                .define('q', Items.QUARTZ)
                .unlockedBy("has_ender_eye", has(Items.ENDER_EYE))
                .save(output);

        // SATELLITE STUFF

        ShapelessRecipeBuilder.shapeless(RecipeCategory.REDSTONE, me.alexdevs.classicPeripherals.ModRegistry.Blocks.SATELLITE_DISH.get())
                .requires(me.alexdevs.classicPeripherals.ModRegistry.Items.DISH.get())
                .requires(ModRegistry.Items.WIRED_MODEM.get())
                .unlockedBy("has_dish", has(me.alexdevs.classicPeripherals.ModRegistry.Items.DISH.get()))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, me.alexdevs.classicPeripherals.ModRegistry.Items.DISH.get())
                .pattern("ici")
                .pattern(" i ")
                .define('i', Items.IRON_INGOT)
                .define('c', me.alexdevs.classicPeripherals.ModRegistry.Items.COPPER_COIL.get())
                .unlockedBy("has_copper_coil", has(me.alexdevs.classicPeripherals.ModRegistry.Items.COPPER_COIL.get()))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, me.alexdevs.classicPeripherals.ModRegistry.Blocks.SATELLITE_LAUNCHER.get())
                .pattern("ioi")
                .pattern("srs")
                .pattern("srs")
                .define('s', Items.STONE)
                .define('i', Items.IRON_INGOT)
                .define('o', Items.OBSIDIAN)
                .define('r', Items.REDSTONE)
                .unlockedBy("has_obsidian", has(Items.OBSIDIAN))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, me.alexdevs.classicPeripherals.ModRegistry.Items.SATELLITE.get())
                .pattern("ggg")
                .pattern("pcp")
                .pattern("gdg")
                .define('g', Items.GOLD_INGOT)
                .define('c', ModRegistry.Blocks.COMPUTER_ADVANCED.get())
                .define('p', me.alexdevs.classicPeripherals.ModRegistry.Items.SATELLITE_SOLAR_PANEL.get())
                .define('d', me.alexdevs.classicPeripherals.ModRegistry.Items.DISH.get())
                .unlockedBy("has_dish", has(me.alexdevs.classicPeripherals.ModRegistry.Items.DISH.get()))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, me.alexdevs.classicPeripherals.ModRegistry.Items.SATELLITE_SOLAR_PANEL.get())
                .pattern("ici")
                .pattern("ddd")
                .pattern("ddd")
                .define('d', Items.DAYLIGHT_DETECTOR)
                .define('c', me.alexdevs.classicPeripherals.ModRegistry.Items.COPPER_COIL.get())
                .define('i', Items.IRON_INGOT)
                .unlockedBy("has_daylight_detector", has(Items.DAYLIGHT_DETECTOR))
                .save(output);

        ShapelessRecipeBuilder.shapeless(RecipeCategory.REDSTONE, me.alexdevs.classicPeripherals.ModRegistry.Items.RELAY_SATELLITE.get())
                .requires(me.alexdevs.classicPeripherals.ModRegistry.Items.SATELLITE.get())
                .requires(Items.REPEATER, 2)
                .unlockedBy("has_satellite", has(me.alexdevs.classicPeripherals.ModRegistry.Items.SATELLITE.get()))
                .save(output);

        ShapelessRecipeBuilder.shapeless(RecipeCategory.REDSTONE, me.alexdevs.classicPeripherals.ModRegistry.Items.GPS_SATELLITE.get())
                .requires(me.alexdevs.classicPeripherals.ModRegistry.Items.SATELLITE.get())
                .requires(Items.COMPASS, 2)
                .unlockedBy("has_satellite", has(me.alexdevs.classicPeripherals.ModRegistry.Items.SATELLITE.get()))
                .save(output);

        ShapelessRecipeBuilder.shapeless(RecipeCategory.REDSTONE, me.alexdevs.classicPeripherals.ModRegistry.Items.CPU_SATELLITE.get())
                .requires(me.alexdevs.classicPeripherals.ModRegistry.Items.SATELLITE.get())
                .requires(ModRegistry.Blocks.COMPUTER_NORMAL.get(), 1)
                .unlockedBy("has_satellite", has(me.alexdevs.classicPeripherals.ModRegistry.Items.SATELLITE.get()))
                .save(output);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ClassicPeripherals.MOD_ID, path);
    }
}
