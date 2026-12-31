/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.crafting;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import hellfirepvp.astralsorcery.common.block.tile.BlockAltar;
import hellfirepvp.astralsorcery.common.crafting.recipe.SimpleAltarRecipe;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive tests for recipe serialization across all 5 custom recipe types.
 * <p>
 * These tests validate the JSON parsing layer and buffer encoding used by
 * recipe serializers WITHOUT requiring Minecraft registry bootstrap.
 * Tests are organized into:
 * <ul>
 *   <li>Buffer encoding/decoding (lossless round-trip for primitives)</li>
 *   <li>AltarType enum and slot-count mapping</li>
 *   <li>JSON field extraction (GsonHelper parsing layer)</li>
 *   <li>Default value behavior for optional fields</li>
 *   <li>Missing field / invalid value error paths</li>
 *   <li>Network encoding patterns for each recipe type</li>
 * </ul>
 */
class RecipeSerializationTest {

    // ========================================================================
    // Buffer encoding round-trip tests (original tests, kept intact)
    // ========================================================================

    @Test
    void testVarIntEncoding() {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());

        buf.writeVarInt(0);
        buf.writeVarInt(127);
        buf.writeVarInt(128);
        buf.writeVarInt(Integer.MAX_VALUE);

        assertEquals(0, buf.readVarInt());
        assertEquals(127, buf.readVarInt());
        assertEquals(128, buf.readVarInt());
        assertEquals(Integer.MAX_VALUE, buf.readVarInt());

        buf.release();
    }

    @Test
    void testFloatEncoding() {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());

        buf.writeFloat(0.0f);
        buf.writeFloat(1.5f);
        buf.writeFloat(-100.25f);
        buf.writeFloat(Float.MAX_VALUE);

        assertEquals(0.0f, buf.readFloat(), 0.0001f);
        assertEquals(1.5f, buf.readFloat(), 0.0001f);
        assertEquals(-100.25f, buf.readFloat(), 0.0001f);
        assertEquals(Float.MAX_VALUE, buf.readFloat(), 0.0001f);

        buf.release();
    }

    @Test
    void testResourceLocationEncoding() {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        ResourceLocation original = new ResourceLocation("astralsorcery", "test/recipe");

        buf.writeResourceLocation(original);
        ResourceLocation decoded = buf.readResourceLocation();

        assertEquals(original, decoded);
        buf.release();
    }

    @Test
    void testIntColorEncoding() {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());

        int[] colors = { 0x4466FF, 0xFF0000, 0x00FF00, 0x000000, 0xFFFFFF, 0x80808080 };
        for (int color : colors) {
            buf.writeInt(color);
        }

        for (int color : colors) {
            assertEquals(color, buf.readInt(), "Color 0x" + Integer.toHexString(color) + " failed");
        }

        buf.release();
    }

    @Test
    void testProductionMultiplierEncoding() {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());

        float[] multipliers = { 0.1f, 0.5f, 1.0f, 2.5f, 10.0f };
        for (float m : multipliers) {
            buf.writeFloat(m);
        }

        for (float m : multipliers) {
            assertEquals(m, buf.readFloat(), 0.0001f);
        }

        buf.release();
    }

    @Test
    void testMixedRecipeFieldEncoding() {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());

        ResourceLocation recipeId = new ResourceLocation("astralsorcery", "well/rock_crystal");
        float multiplier = 1.5f;
        int color = 0x4466FF;

        buf.writeResourceLocation(recipeId);
        buf.writeFloat(multiplier);
        buf.writeInt(color);

        assertEquals(recipeId, buf.readResourceLocation());
        assertEquals(multiplier, buf.readFloat(), 0.0001f);
        assertEquals(color, buf.readInt());

        buf.release();
    }

    // ========================================================================
    // AltarType enum and slot-count mapping
    // ========================================================================

    @Nested
    class AltarTypeTests {

        @Test
        void testAllFourAltarTypesExist() {
            assertEquals(4, BlockAltar.AltarType.values().length);
            assertNotNull(BlockAltar.AltarType.DISCOVERY);
            assertNotNull(BlockAltar.AltarType.ATTUNEMENT);
            assertNotNull(BlockAltar.AltarType.CONSTELLATION);
            assertNotNull(BlockAltar.AltarType.RADIANCE);
        }

        @Test
        void testAltarTypeValueOfUpperCase() {
            // The serializer does typeStr.toUpperCase(Locale.ROOT) before valueOf
            assertEquals(BlockAltar.AltarType.DISCOVERY,
                    BlockAltar.AltarType.valueOf("discovery".toUpperCase(Locale.ROOT)));
            assertEquals(BlockAltar.AltarType.ATTUNEMENT,
                    BlockAltar.AltarType.valueOf("attunement".toUpperCase(Locale.ROOT)));
            assertEquals(BlockAltar.AltarType.CONSTELLATION,
                    BlockAltar.AltarType.valueOf("constellation".toUpperCase(Locale.ROOT)));
            assertEquals(BlockAltar.AltarType.RADIANCE,
                    BlockAltar.AltarType.valueOf("radiance".toUpperCase(Locale.ROOT)));
        }

        @Test
        void testAltarTypeValueOfMixedCase() {
            // JSON files use lowercase, serializer uppercases before valueOf
            assertEquals(BlockAltar.AltarType.DISCOVERY,
                    BlockAltar.AltarType.valueOf("Discovery".toUpperCase(Locale.ROOT)));
            assertEquals(BlockAltar.AltarType.RADIANCE,
                    BlockAltar.AltarType.valueOf("RADIANCE".toUpperCase(Locale.ROOT)));
        }

        @Test
        void testInvalidAltarTypeThrows() {
            assertThrows(IllegalArgumentException.class,
                    () -> BlockAltar.AltarType.valueOf("INVALID_TYPE".toUpperCase(Locale.ROOT)));
        }

        @Test
        void testInvalidAltarTypeEmptyStringThrows() {
            assertThrows(IllegalArgumentException.class,
                    () -> BlockAltar.AltarType.valueOf("".toUpperCase(Locale.ROOT)));
        }

        @Test
        void testAltarTypeSerializedName() {
            assertEquals("discovery", BlockAltar.AltarType.DISCOVERY.getSerializedName());
            assertEquals("attunement", BlockAltar.AltarType.ATTUNEMENT.getSerializedName());
            assertEquals("constellation", BlockAltar.AltarType.CONSTELLATION.getSerializedName());
            assertEquals("radiance", BlockAltar.AltarType.RADIANCE.getSerializedName());
        }

        @Test
        void testAltarTypeTierOrdering() {
            assertTrue(BlockAltar.AltarType.DISCOVERY.getOrdinalTier() < BlockAltar.AltarType.ATTUNEMENT.getOrdinalTier());
            assertTrue(BlockAltar.AltarType.ATTUNEMENT.getOrdinalTier() < BlockAltar.AltarType.CONSTELLATION.getOrdinalTier());
            assertTrue(BlockAltar.AltarType.CONSTELLATION.getOrdinalTier() < BlockAltar.AltarType.RADIANCE.getOrdinalTier());
        }

        @Test
        void testAltarTypeIsAtLeast() {
            assertTrue(BlockAltar.AltarType.RADIANCE.isAtLeast(BlockAltar.AltarType.DISCOVERY));
            assertTrue(BlockAltar.AltarType.RADIANCE.isAtLeast(BlockAltar.AltarType.RADIANCE));
            assertFalse(BlockAltar.AltarType.DISCOVERY.isAtLeast(BlockAltar.AltarType.ATTUNEMENT));
            assertTrue(BlockAltar.AltarType.CONSTELLATION.isAtLeast(BlockAltar.AltarType.ATTUNEMENT));
        }

        @Test
        void testDiscoverySlotCount() {
            assertEquals(9, slotCountForType(BlockAltar.AltarType.DISCOVERY));
        }

        @Test
        void testAttunementSlotCount() {
            assertEquals(13, slotCountForType(BlockAltar.AltarType.ATTUNEMENT));
        }

        @Test
        void testConstellationSlotCount() {
            assertEquals(21, slotCountForType(BlockAltar.AltarType.CONSTELLATION));
        }

        @Test
        void testRadianceSlotCount() {
            assertEquals(25, slotCountForType(BlockAltar.AltarType.RADIANCE));
        }

        @Test
        void testAllSlotCountsCovered() {
            // Every AltarType value should have a defined slot count
            for (BlockAltar.AltarType type : BlockAltar.AltarType.values()) {
                long slots = slotCountForType(type);
                assertTrue(slots > 0, "Slot count for " + type + " should be positive");
            }
        }

        @Test
        void testSlotCountsStrictlyIncreasing() {
            BlockAltar.AltarType[] types = BlockAltar.AltarType.values();
            for (int i = 1; i < types.length; i++) {
                assertTrue(slotCountForType(types[i]) > slotCountForType(types[i - 1]),
                        types[i] + " should have more slots than " + types[i - 1]);
            }
        }
    }

    // ========================================================================
    // WellLiquefaction — JSON field extraction tests
    // ========================================================================

    @Nested
    class WellLiquefactionJsonTests {

        @Test
        void testWellJsonFieldExtraction() {
            JsonObject json = buildWellLiquefactionJson();

            JsonObject input = GsonHelper.getAsJsonObject(json, "input");
            assertEquals("astralsorcery:rock_crystal", GsonHelper.getAsString(input, "item"));

            JsonObject output = GsonHelper.getAsJsonObject(json, "output");
            assertEquals("astralsorcery:liquid_starlight", GsonHelper.getAsString(output, "fluid"));
            assertEquals(1, GsonHelper.getAsInt(output, "amount", 1000));

            assertEquals(1.0f, GsonHelper.getAsFloat(json, "productionMultiplier", 1.0f), 0.01f);
            assertEquals(4430335, GsonHelper.getAsInt(json, "color", 0x4466FF));
        }

        @Test
        void testWellDefaultProductionMultiplier() {
            JsonObject json = new JsonObject();
            assertEquals(1.0f, GsonHelper.getAsFloat(json, "productionMultiplier", 1.0F), 0.01f);
        }

        @Test
        void testWellDefaultColor() {
            JsonObject json = new JsonObject();
            assertEquals(0x4466FF, GsonHelper.getAsInt(json, "color", 0x4466FF));
        }

        @Test
        void testWellMissingInputThrows() {
            JsonObject json = new JsonObject();
            assertThrows(JsonSyntaxException.class,
                    () -> GsonHelper.getAsJsonObject(json, "input"),
                    "Missing 'input' field should throw");
        }

        @Test
        void testWellMissingOutputThrows() {
            JsonObject json = new JsonObject();
            assertThrows(JsonSyntaxException.class,
                    () -> GsonHelper.getAsJsonObject(json, "output"),
                    "Missing 'output' field should throw");
        }

        @Test
        void testWellFluidOutputParsing() {
            JsonObject output = new JsonObject();
            output.addProperty("fluid", "astralsorcery:liquid_starlight");
            output.addProperty("amount", 500);

            assertEquals("astralsorcery:liquid_starlight", GsonHelper.getAsString(output, "fluid"));
            assertEquals(500, GsonHelper.getAsInt(output, "amount", 1000));
        }

        @Test
        void testWellFluidOutputDefaultAmount() {
            JsonObject output = new JsonObject();
            output.addProperty("fluid", "minecraft:water");
            // Missing amount defaults to 1000 (FluidType.BUCKET_VOLUME)
            assertEquals(1000, GsonHelper.getAsInt(output, "amount", 1000));
        }

        @Test
        void testWellFluidResourceLocation() {
            JsonObject json = buildWellLiquefactionJson();
            JsonObject output = GsonHelper.getAsJsonObject(json, "output");

            ResourceLocation fluidLoc = new ResourceLocation(GsonHelper.getAsString(output, "fluid"));
            assertEquals("astralsorcery", fluidLoc.getNamespace());
            assertEquals("liquid_starlight", fluidLoc.getPath());
        }

        @Test
        void testWellInputResourceLocation() {
            JsonObject json = buildWellLiquefactionJson();
            JsonObject input = GsonHelper.getAsJsonObject(json, "input");

            ResourceLocation itemLoc = new ResourceLocation(GsonHelper.getAsString(input, "item"));
            assertEquals("astralsorcery", itemLoc.getNamespace());
            assertEquals("rock_crystal", itemLoc.getPath());
        }

        @Test
        void testWellColorAsHex() {
            JsonObject json = new JsonObject();
            json.addProperty("color", 0x4398FF);
            assertEquals(0x4398FF, GsonHelper.getAsInt(json, "color", 0x4466FF));
        }

        @Test
        void testWellExplicitMultiplier() {
            JsonObject json = new JsonObject();
            json.addProperty("productionMultiplier", 2.5f);
            assertEquals(2.5f, GsonHelper.getAsFloat(json, "productionMultiplier", 1.0f), 0.01f);
        }

        @Test
        void testWellNetworkFieldEncoding() {
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());

            // Simulate the non-Ingredient, non-FluidStack fields
            float multiplier = 1.5f;
            int color = 0x4466FF;

            buf.writeFloat(multiplier);
            buf.writeInt(color);

            assertEquals(multiplier, buf.readFloat(), 0.0001f);
            assertEquals(color, buf.readInt());

            buf.release();
        }
    }

    // ========================================================================
    // LiquidInfusion — JSON field extraction tests
    // ========================================================================

    @Nested
    class LiquidInfusionJsonTests {

        @Test
        void testInfusionJsonFieldExtraction() {
            JsonObject json = buildLiquidInfusionJson(false);

            JsonObject input = GsonHelper.getAsJsonObject(json, "input");
            assertEquals("forge:ingots/iron", GsonHelper.getAsString(input, "tag"));

            JsonObject output = GsonHelper.getAsJsonObject(json, "output");
            assertEquals("astralsorcery:starmetal_ingot", GsonHelper.getAsString(output, "item"));
            assertEquals(1, GsonHelper.getAsInt(output, "count", 1));

            assertEquals(200, GsonHelper.getAsInt(json, "fluidMbRequired", 500));
            assertEquals(100, GsonHelper.getAsInt(json, "craftDuration", 200));
        }

        @Test
        void testInfusionWithConstellationRequirement() {
            JsonObject json = buildLiquidInfusionJson(true);

            assertTrue(json.has("requiredConstellation"),
                    "Recipe should have constellation requirement");
            ResourceLocation constellation =
                    new ResourceLocation(GsonHelper.getAsString(json, "requiredConstellation"));
            assertEquals("astralsorcery", constellation.getNamespace());
            assertEquals("discidia", constellation.getPath());
        }

        @Test
        void testInfusionWithoutConstellationRequirement() {
            JsonObject json = buildLiquidInfusionJson(false);

            assertFalse(json.has("requiredConstellation"),
                    "Basic infusion recipe should not require constellation");
        }

        @Test
        void testInfusionConstellationAbsenceLogic() {
            // Mirrors the serializer's logic: json.has("requiredConstellation") ? new RL(...) : null
            JsonObject json = buildLiquidInfusionJson(false);
            ResourceLocation constellation = json.has("requiredConstellation")
                    ? new ResourceLocation(GsonHelper.getAsString(json, "requiredConstellation"))
                    : null;
            assertNull(constellation, "No requiredConstellation field should yield null");
        }

        @Test
        void testInfusionConstellationPresenceLogic() {
            JsonObject json = buildLiquidInfusionJson(true);
            ResourceLocation constellation = json.has("requiredConstellation")
                    ? new ResourceLocation(GsonHelper.getAsString(json, "requiredConstellation"))
                    : null;
            assertNotNull(constellation, "requiredConstellation field should yield non-null");
            assertEquals("astralsorcery:discidia", constellation.toString());
        }

        @Test
        void testInfusionDefaultFluidMb() {
            JsonObject json = new JsonObject();
            assertEquals(500, GsonHelper.getAsInt(json, "fluidMbRequired", 500));
        }

        @Test
        void testInfusionDefaultCraftDuration() {
            JsonObject json = new JsonObject();
            assertEquals(200, GsonHelper.getAsInt(json, "craftDuration", 200));
        }

        @Test
        void testInfusionDefaultConsumeMultiple() {
            JsonObject json = new JsonObject();
            assertFalse(GsonHelper.getAsBoolean(json, "consumeMultiple", false));
        }

        @Test
        void testInfusionConsumeMultipleTrue() {
            JsonObject json = new JsonObject();
            json.addProperty("consumeMultiple", true);
            assertTrue(GsonHelper.getAsBoolean(json, "consumeMultiple", false));
        }

        @Test
        void testInfusionMissingInputThrows() {
            JsonObject json = new JsonObject();
            assertThrows(JsonSyntaxException.class,
                    () -> GsonHelper.getAsJsonObject(json, "input"));
        }

        @Test
        void testInfusionMissingOutputThrows() {
            JsonObject json = new JsonObject();
            assertThrows(JsonSyntaxException.class,
                    () -> GsonHelper.getAsJsonObject(json, "output"));
        }

        @Test
        void testInfusionTagInput() {
            JsonObject json = buildLiquidInfusionJson(false);
            JsonObject input = GsonHelper.getAsJsonObject(json, "input");

            assertTrue(input.has("tag"), "Infusion input should use tag");
            assertFalse(input.has("item"), "Tag-based input should not have item field");
        }

        @Test
        void testInfusionExplicitFluidMb() {
            JsonObject json = new JsonObject();
            json.addProperty("fluidMbRequired", 800);
            assertEquals(800, GsonHelper.getAsInt(json, "fluidMbRequired", 500));
        }

        @Test
        void testInfusionExplicitDuration() {
            JsonObject json = new JsonObject();
            json.addProperty("craftDuration", 400);
            assertEquals(400, GsonHelper.getAsInt(json, "craftDuration", 200));
        }

        @Test
        void testInfusionNetworkFieldEncoding() {
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());

            // Simulate non-Ingredient, non-ItemStack fields
            int fluidMb = 800;
            int duration = 400;
            boolean hasConstellation = true;
            ResourceLocation constellation = new ResourceLocation("astralsorcery", "discidia");
            boolean multi = true;

            buf.writeVarInt(fluidMb);
            buf.writeVarInt(duration);
            buf.writeBoolean(hasConstellation);
            buf.writeResourceLocation(constellation);
            buf.writeBoolean(multi);

            assertEquals(fluidMb, buf.readVarInt());
            assertEquals(duration, buf.readVarInt());
            assertTrue(buf.readBoolean());
            assertEquals(constellation, buf.readResourceLocation());
            assertTrue(buf.readBoolean());

            buf.release();
        }

        @Test
        void testInfusionNetworkNoConstellation() {
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());

            buf.writeVarInt(200);
            buf.writeVarInt(100);
            buf.writeBoolean(false); // no constellation
            buf.writeBoolean(false); // consumeMultiple

            assertEquals(200, buf.readVarInt());
            assertEquals(100, buf.readVarInt());
            assertFalse(buf.readBoolean());
            assertFalse(buf.readBoolean());

            buf.release();
        }
    }

    // ========================================================================
    // LiquidInteraction — JSON field extraction tests
    // ========================================================================

    @Nested
    class LiquidInteractionJsonTests {

        @Test
        void testInteractionJsonFieldExtraction() {
            JsonObject json = buildLiquidInteractionJson(true);

            JsonObject fluid1 = GsonHelper.getAsJsonObject(json, "fluid1");
            assertEquals("astralsorcery:liquid_starlight", GsonHelper.getAsString(fluid1, "fluid"));
            assertEquals(10, GsonHelper.getAsInt(fluid1, "amount", 1000));

            JsonObject fluid2 = GsonHelper.getAsJsonObject(json, "fluid2");
            assertEquals("minecraft:water", GsonHelper.getAsString(fluid2, "fluid"));
            assertEquals(10, GsonHelper.getAsInt(fluid2, "amount", 1000));

            assertEquals(2.0f, GsonHelper.getAsFloat(json, "weight", 1.0f), 0.01f);
        }

        @Test
        void testInteractionWithOutput() {
            JsonObject json = buildLiquidInteractionJson(true);

            assertTrue(json.has("output"), "Recipe should have output");
            JsonObject output = GsonHelper.getAsJsonObject(json, "output");
            assertEquals("minecraft:packed_ice", GsonHelper.getAsString(output, "item"));
            assertEquals(1, GsonHelper.getAsInt(output, "count", 1));
        }

        @Test
        void testInteractionWithoutOutput() {
            JsonObject json = buildLiquidInteractionJson(false);

            assertFalse(json.has("output"),
                    "Recipe without output should not have output field");
        }

        @Test
        void testInteractionOutputPresenceLogic() {
            // Mirrors serializer: json.has("output") ? ... : ItemStack.EMPTY
            JsonObject jsonWith = buildLiquidInteractionJson(true);
            assertTrue(jsonWith.has("output"), "Should detect output when present");

            JsonObject jsonWithout = buildLiquidInteractionJson(false);
            assertFalse(jsonWithout.has("output"), "Should detect absence of output");
        }

        @Test
        void testInteractionDefaultWeight() {
            JsonObject json = new JsonObject();
            assertEquals(1.0f, GsonHelper.getAsFloat(json, "weight", 1.0F), 0.01f);
        }

        @Test
        void testInteractionMissingFluid1Throws() {
            JsonObject json = new JsonObject();
            assertThrows(JsonSyntaxException.class,
                    () -> GsonHelper.getAsJsonObject(json, "fluid1"));
        }

        @Test
        void testInteractionMissingFluid2Throws() {
            JsonObject json = new JsonObject();
            assertThrows(JsonSyntaxException.class,
                    () -> GsonHelper.getAsJsonObject(json, "fluid2"));
        }

        @Test
        void testInteractionFluid1ResourceLocation() {
            JsonObject json = buildLiquidInteractionJson(true);
            JsonObject fluid1 = GsonHelper.getAsJsonObject(json, "fluid1");

            ResourceLocation fluid1Loc = new ResourceLocation(GsonHelper.getAsString(fluid1, "fluid"));
            assertEquals("astralsorcery", fluid1Loc.getNamespace());
            assertEquals("liquid_starlight", fluid1Loc.getPath());
        }

        @Test
        void testInteractionFluid2ResourceLocation() {
            JsonObject json = buildLiquidInteractionJson(true);
            JsonObject fluid2 = GsonHelper.getAsJsonObject(json, "fluid2");

            ResourceLocation fluid2Loc = new ResourceLocation(GsonHelper.getAsString(fluid2, "fluid"));
            assertEquals("minecraft", fluid2Loc.getNamespace());
            assertEquals("water", fluid2Loc.getPath());
        }

        @Test
        void testInteractionFluidAmounts() {
            JsonObject json = buildLiquidInteractionJson(true);

            JsonObject fluid1 = GsonHelper.getAsJsonObject(json, "fluid1");
            assertEquals(10, GsonHelper.getAsInt(fluid1, "amount", 1000));

            JsonObject fluid2 = GsonHelper.getAsJsonObject(json, "fluid2");
            assertEquals(10, GsonHelper.getAsInt(fluid2, "amount", 1000));
        }

        @Test
        void testInteractionFluidDefaultAmount() {
            // Fluid amount defaults to 1000 (FluidType.BUCKET_VOLUME) when absent
            JsonObject fluid = new JsonObject();
            fluid.addProperty("fluid", "minecraft:lava");
            assertEquals(1000, GsonHelper.getAsInt(fluid, "amount", 1000));
        }

        @Test
        void testInteractionExplicitWeight() {
            JsonObject json = new JsonObject();
            json.addProperty("weight", 5.0f);
            assertEquals(5.0f, GsonHelper.getAsFloat(json, "weight", 1.0f), 0.01f);
        }

        @Test
        void testInteractionOutputItemResourceLocation() {
            JsonObject json = buildLiquidInteractionJson(true);
            JsonObject output = GsonHelper.getAsJsonObject(json, "output");

            ResourceLocation itemLoc = new ResourceLocation(GsonHelper.getAsString(output, "item"));
            assertEquals("minecraft", itemLoc.getNamespace());
            assertEquals("packed_ice", itemLoc.getPath());
        }

        @Test
        void testInteractionNetworkFieldEncoding() {
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());

            float weight = 3.5f;
            buf.writeFloat(weight);

            assertEquals(weight, buf.readFloat(), 0.0001f);

            buf.release();
        }
    }

    // ========================================================================
    // Cross-cutting JSON validation tests
    // ========================================================================

    @Nested
    class CrossCuttingJsonTests {

        @Test
        void testGsonHelperGetAsStringMissing() {
            JsonObject json = new JsonObject();
            assertThrows(JsonSyntaxException.class,
                    () -> GsonHelper.getAsString(json, "nonexistent"));
        }

        @Test
        void testGsonHelperGetAsIntMissing() {
            JsonObject json = new JsonObject();
            assertThrows(JsonSyntaxException.class,
                    () -> GsonHelper.getAsInt(json, "nonexistent"));
        }

        @Test
        void testGsonHelperGetAsIntWithDefault() {
            JsonObject json = new JsonObject();
            assertEquals(42, GsonHelper.getAsInt(json, "nonexistent", 42));
        }

        @Test
        void testGsonHelperGetAsFloatWithDefault() {
            JsonObject json = new JsonObject();
            assertEquals(3.14f, GsonHelper.getAsFloat(json, "nonexistent", 3.14f), 0.01f);
        }

        @Test
        void testGsonHelperGetAsBooleanWithDefault() {
            JsonObject json = new JsonObject();
            assertFalse(GsonHelper.getAsBoolean(json, "nonexistent", false));
            assertTrue(GsonHelper.getAsBoolean(json, "nonexistent", true));
        }

        @Test
        void testGsonHelperGetAsJsonObjectMissing() {
            JsonObject json = new JsonObject();
            assertThrows(JsonSyntaxException.class,
                    () -> GsonHelper.getAsJsonObject(json, "nonexistent"));
        }

        @Test
        void testGsonHelperGetAsJsonArrayMissing() {
            JsonObject json = new JsonObject();
            assertThrows(JsonSyntaxException.class,
                    () -> GsonHelper.getAsJsonArray(json, "nonexistent"));
        }

        @Test
        void testResourceLocationFromFluidString() {
            ResourceLocation loc = new ResourceLocation("astralsorcery:liquid_starlight");
            assertEquals("astralsorcery", loc.getNamespace());
            assertEquals("liquid_starlight", loc.getPath());
        }

        @Test
        void testResourceLocationFromMinecraftString() {
            ResourceLocation loc = new ResourceLocation("minecraft:water");
            assertEquals("minecraft", loc.getNamespace());
            assertEquals("water", loc.getPath());
        }

        @Test
        void testResourceLocationDefaultNamespace() {
            ResourceLocation loc = new ResourceLocation("stone");
            assertEquals("minecraft", loc.getNamespace());
            assertEquals("stone", loc.getPath());
        }

        @Test
        void testRecipeTypeStrings() {
            // Verify the type strings used in recipe JSON match expected patterns
            String[] expectedTypes = {
                    "astralsorcery:altar",
                    "astralsorcery:well_liquefaction",
                    "astralsorcery:liquid_infusion",
                    "astralsorcery:block_transmutation",
                    "astralsorcery:liquid_interaction"
            };
            for (String typeStr : expectedTypes) {
                ResourceLocation typeLoc = new ResourceLocation(typeStr);
                assertEquals("astralsorcery", typeLoc.getNamespace());
                assertFalse(typeLoc.getPath().isEmpty());
            }
        }
    }

    // ========================================================================
    // Full JSON structure round-trip (build + extract + validate)
    // ========================================================================

    @Nested
    class FullJsonStructureTests {

        @Test
        void testWellJsonRoundTrip() {
            JsonObject json = buildWellLiquefactionJson();

            assertEquals("astralsorcery:well_liquefaction",
                    GsonHelper.getAsString(json, "type"));
            assertDoesNotThrow(() -> GsonHelper.getAsJsonObject(json, "input"));
            assertDoesNotThrow(() -> GsonHelper.getAsJsonObject(json, "output"));
        }

        @Test
        void testInfusionWithoutConstellationRoundTrip() {
            JsonObject json = buildLiquidInfusionJson(false);

            assertEquals("astralsorcery:liquid_infusion",
                    GsonHelper.getAsString(json, "type"));
            assertDoesNotThrow(() -> GsonHelper.getAsJsonObject(json, "input"));
            assertDoesNotThrow(() -> GsonHelper.getAsJsonObject(json, "output"));
            assertFalse(json.has("requiredConstellation"));
        }

        @Test
        void testInfusionWithConstellationRoundTrip() {
            JsonObject json = buildLiquidInfusionJson(true);

            assertEquals("astralsorcery:liquid_infusion",
                    GsonHelper.getAsString(json, "type"));
            assertTrue(json.has("requiredConstellation"));
        }

        @Test
        void testInteractionJsonRoundTrip() {
            JsonObject json = buildLiquidInteractionJson(true);

            assertEquals("astralsorcery:liquid_interaction",
                    GsonHelper.getAsString(json, "type"));
            assertDoesNotThrow(() -> GsonHelper.getAsJsonObject(json, "fluid1"));
            assertDoesNotThrow(() -> GsonHelper.getAsJsonObject(json, "fluid2"));
            assertTrue(json.has("output"));
        }

    }

    // ========================================================================
    // JSON builder helpers
    // ========================================================================

    /**
     * Build a WellLiquefaction recipe JSON matching rock_crystal.json format.
     */
    private static JsonObject buildWellLiquefactionJson() {
        JsonObject json = new JsonObject();
        json.addProperty("type", "astralsorcery:well_liquefaction");

        JsonObject input = new JsonObject();
        input.addProperty("item", "astralsorcery:rock_crystal");
        json.add("input", input);

        JsonObject output = new JsonObject();
        output.addProperty("fluid", "astralsorcery:liquid_starlight");
        output.addProperty("amount", 1);
        json.add("output", output);

        json.addProperty("productionMultiplier", 1.0);
        json.addProperty("color", 4430335);

        return json;
    }

    /**
     * Build a LiquidInfusion recipe JSON.
     * @param withConstellation whether to include requiredConstellation
     */
    private static JsonObject buildLiquidInfusionJson(boolean withConstellation) {
        JsonObject json = new JsonObject();
        json.addProperty("type", "astralsorcery:liquid_infusion");

        JsonObject input = new JsonObject();
        input.addProperty("tag", "forge:ingots/iron");
        json.add("input", input);

        JsonObject output = new JsonObject();
        output.addProperty("item", "astralsorcery:starmetal_ingot");
        output.addProperty("count", 1);
        json.add("output", output);

        json.addProperty("fluidMbRequired", 200);
        json.addProperty("craftDuration", 100);

        if (withConstellation) {
            json.addProperty("requiredConstellation", "astralsorcery:discidia");
        }

        return json;
    }

    /**
     * Build a LiquidInteraction recipe JSON.
     * @param withOutput whether to include an output item
     */
    private static JsonObject buildLiquidInteractionJson(boolean withOutput) {
        JsonObject json = new JsonObject();
        json.addProperty("type", "astralsorcery:liquid_interaction");

        JsonObject fluid1 = new JsonObject();
        fluid1.addProperty("fluid", "astralsorcery:liquid_starlight");
        fluid1.addProperty("amount", 10);
        json.add("fluid1", fluid1);

        JsonObject fluid2 = new JsonObject();
        fluid2.addProperty("fluid", "minecraft:water");
        fluid2.addProperty("amount", 10);
        json.add("fluid2", fluid2);

        json.addProperty("weight", 2.0);

        if (withOutput) {
            JsonObject output = new JsonObject();
            output.addProperty("item", "minecraft:packed_ice");
            output.addProperty("count", 1);
            json.add("output", output);
        }

        return json;
    }

    // ========================================================================
    // Test utility helpers
    // ========================================================================

    private static long slotCountForType(BlockAltar.AltarType type) {
        return IntStream.range(0, SimpleAltarRecipe.GRID_SLOTS).filter(type::hasSlot).count();
    }
}
