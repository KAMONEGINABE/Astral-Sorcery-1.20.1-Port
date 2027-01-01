package hellfirepvp.astralsorcery.test;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgressManager;
import hellfirepvp.astralsorcery.common.data.research.ProgressionTier;
import hellfirepvp.astralsorcery.common.data.research.ResearchManager;
import hellfirepvp.astralsorcery.common.data.world.RockCrystalBuffer;
import hellfirepvp.astralsorcery.common.entity.EntityIlluminationSpark;
import hellfirepvp.astralsorcery.common.entity.EntityNocturnalSpark;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import hellfirepvp.astralsorcery.common.lib.DataAS;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** Powders, liquid starlight, finding rock crystals, sharing knowledge, and data files. */
@GameTestHolder(AstralSorcery.MODID)
@PrefixGameTestTemplate(false)
public class PowderGameTests {

    private static final String PLATFORM = "astralgametests.platform";
    private static final BlockPos CENTER = new BlockPos(4, 2, 4);

    @GameTest(template = PLATFORM)
    public void testLiquidStarlightReactions(GameTestHelper helper) {
        helper.setBlock(CENTER, Blocks.LAVA);
        helper.setBlock(CENTER.east(), BlocksAS.FLUID_LIQUID_STARLIGHT.get());
        helper.assertTrue(helper.getBlockState(CENTER.east()).is(Blocks.SAND)
                || helper.getBlockState(CENTER.east()).is(BlocksAS.AQUAMARINE_ORE.get()), "Expected sand at lava");

        helper.setBlock(CENTER, BlocksAS.FLUID_LIQUID_STARLIGHT.get());
        helper.assertBlockPresent(BlocksAS.FLUID_LIQUID_STARLIGHT.get(), CENTER);
        helper.setBlock(CENTER.above(), Blocks.WATER);
        helper.assertBlockPresent(Blocks.PACKED_ICE, CENTER);

        helper.setBlock(CENTER.above(), Blocks.AIR);
        helper.setBlock(CENTER, BlocksAS.FLUID_LIQUID_STARLIGHT.get().defaultBlockState()
                .setValue(LiquidBlock.LEVEL, 3));
        helper.setBlock(CENTER.west(), BlocksAS.FLUID_LIQUID_STARLIGHT.get());
        helper.assertBlockPresent(BlocksAS.FLUID_LIQUID_STARLIGHT.get(), CENTER.west());
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testThrownIlluminationPowderPlacesLight(GameTestHelper helper) {
        CrystalGameTests.withPlayer(helper, new ItemStack(ItemsAS.ILLUMINATION_POWDER.get(), 2), player -> {
            player.getAbilities().instabuild = false;
            EntityIlluminationSpark spark = new EntityIlluminationSpark(helper.getLevel(),
                    Vec3.atCenterOf(helper.absolutePos(CENTER.above())));
            spark.setOwner(player);
            spark.setDeltaMovement(0, -0.9, 0);
            helper.getLevel().addFreshEntity(spark);
            for (int i = 0; i < 10 && spark.isAlive(); i++) {
                spark.tick();
            }
            helper.assertFalse(spark.isAlive(), "The spark has to end at the ground");
            helper.assertBlockPresent(BlocksAS.FLARE_LIGHT.get(), CENTER);

            player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            helper.assertTrue(player.getMainHandItem().getCount() == 1, "Throwing has to use one powder up");
        });
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testNocturnalPowderRemovesLight(GameTestHelper helper) {
        helper.setBlock(CENTER.east(2), Blocks.GLOWSTONE);
        helper.setBlock(CENTER.west(2), Blocks.STONE);
        EntityNocturnalSpark spark = new EntityNocturnalSpark(helper.getLevel(),
                Vec3.atCenterOf(helper.absolutePos(CENTER.above())));
        spark.setDeltaMovement(0, -0.9, 0);
        helper.getLevel().addFreshEntity(spark);
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(spark.isAlive() && spark.isSpawning(), "The spark has to stay where it landed");
            helper.assertBlockPresent(Blocks.AIR, CENTER.east(2));
            helper.assertBlockPresent(Blocks.STONE, CENTER.west(2));
            spark.discard();
            helper.killAllEntities();
            helper.succeed();
        });
    }

    @GameTest(template = PLATFORM)
    public void testWandForgetsMinedRockCrystals(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RockCrystalBuffer buffer = DataAS.DOMAIN_AS.getData(level, DataAS.KEY_ROCK_CRYSTAL_BUFFER);
        BlockPos ore = helper.absolutePos(CENTER);
        BlockPos mined = helper.absolutePos(CENTER.east());
        helper.setBlock(CENTER, BlocksAS.ROCK_CRYSTAL_ORE.get());
        buffer.addOre(ore);
        buffer.addOre(mined);
        CrystalGameTests.withPlayer(helper, new ItemStack(ItemsAS.WAND.get()), player -> {
            player.getMainHandItem().inventoryTick(level, player, 0, true);
            List<BlockPos> found = buffer.collectPositions(new ChunkPos(ore), 1);
            helper.assertTrue(found.contains(ore), "The ore has to be known");
            helper.assertFalse(found.contains(mined), "Ores that are gone have to be forgotten");
        });
        buffer.removeOre(ore);
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testKnowledgeCanBeShared(GameTestHelper helper) {
        ItemStack scroll = new ItemStack(ItemsAS.KNOWLEDGE_SHARE.get());
        CrystalGameTests.withPlayer(helper, scroll, teacher -> {
            ResearchManager.discoverConstellation(teacher, ConstellationsAS.AEVITAS.getRegistryName());
            ResearchManager.grantTier(teacher, ProgressionTier.ATTUNEMENT);
            scroll.use(helper.getLevel(), teacher, InteractionHand.MAIN_HAND);
        });
        CrystalGameTests.withPlayer(helper, scroll.copy(), student -> {
            student.setUUID(java.util.UUID.randomUUID());
            PlayerProgress progress = PlayerProgressManager.getProgress(student);
            ItemStack held = student.getMainHandItem();
            held.use(helper.getLevel(), student, InteractionHand.MAIN_HAND);
            helper.assertTrue(progress.hasDiscovered(ConstellationsAS.AEVITAS.getRegistryName()),
                    "Constellations have to be shared");
            helper.assertTrue(progress.getTierReached() == ProgressionTier.ATTUNEMENT, "The tier has to be shared");
            helper.assertFalse(held.isEmpty(), "The scroll isn't used up");
        });
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testAdvancementsAndWorldGenerationAreLoaded(GameTestHelper helper) {
        List<Advancement> advancements = helper.getLevel().getServer().getAdvancements().getAllAdvancements().stream()
                .filter(a -> a.getId().getNamespace().equals(AstralSorcery.MODID) && a.getDisplay() != null).toList();
        helper.assertTrue(advancements.size() == 15, "Expected 15 advancements, found " + advancements.size());
        for (Advancement advancement : advancements) {
            helper.assertFalse(advancement.getDisplay().getIcon().isEmpty(), "No icon: " + advancement.getId());
        }

        // Places every kind in any valid spot of a fresh box
        var features = helper.getLevel().registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
        PlacedFeature aquamarine = features.get(AstralSorcery.key("aquamarine_ore"));
        helper.assertTrue(aquamarine != null, "No aquamarine generation");
        helper.setBlock(CENTER, Blocks.SAND);
        helper.setBlock(CENTER.above(), Blocks.WATER);
        helper.assertTrue(aquamarine.feature().value().place(helper.getLevel(),
                helper.getLevel().getChunkSource().getGenerator(), helper.getLevel().getRandom(),
                helper.absolutePos(CENTER.above())), "Aquamarine has to generate in a riverbed");
        helper.assertBlockPresent(BlocksAS.AQUAMARINE_ORE.get(), CENTER);

        PlacedFeature crystal = features.get(AstralSorcery.key("rock_crystal_ore"));
        helper.setBlock(CENTER, Blocks.DEEPSLATE);
        helper.assertTrue(crystal != null && crystal.feature().value().place(helper.getLevel(),
                helper.getLevel().getChunkSource().getGenerator(), helper.getLevel().getRandom(),
                helper.absolutePos(CENTER)), "Rock crystals have to generate in deepslate");
        helper.succeed();
    }

    /** Dispensers throw both powders, whatever direction they face. */
    @GameTest(template = PLATFORM, batch = "powder_dispenser")
    public void testDispensedPowders(GameTestHelper helper) {
        StringBuilder failures = new StringBuilder();
        for (Item powder : List.of(ItemsAS.ILLUMINATION_POWDER.get(), ItemsAS.NOCTURNAL_POWDER.get())) {
            for (Direction face : Direction.values()) {
                BlockPos pos = CENTER.above(200);
                // The world above the platform keeps what earlier test runs placed
                BlockPos.betweenClosed(pos.offset(-5, -5, -5), pos.offset(5, 5, 5))
                        .forEach(at -> helper.setBlock(at, Blocks.AIR));
                helper.setBlock(pos, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, face));
                DispenserBlockEntity dispenser = (DispenserBlockEntity) helper.getBlockEntity(pos);
                dispenser.setItem(0, new ItemStack(powder, 2));
                helper.getBlockState(pos).tick(helper.getLevel(), helper.absolutePos(pos),
                        helper.getLevel().getRandom());
                List<ThrowableProjectile> sparks = helper.getLevel().getEntitiesOfClass(ThrowableProjectile.class,
                        new AABB(helper.absolutePos(pos)).inflate(2));
                helper.assertTrue(sparks.size() == 1 && dispenser.getItem(0).getCount() == 1,
                        powder + " must be thrown once to the " + face);
                ThrowableProjectile spark = sparks.get(0);
                for (int i = 0; i < 5; i++) {
                    spark.tick();
                }
                Vec3 flown = spark.position().subtract(Vec3.atCenterOf(helper.absolutePos(pos)));
                boolean flies = spark.isAlive() && flown.dot(Vec3.atLowerCornerOf(face.getNormal())) > 1;
                spark.discard();
                helper.setBlock(pos, Blocks.AIR);
                if (!flies) {
                    failures.append(powder).append(' ').append(face).append(' ').append(flown).append("; ");
                }
            }
        }
        helper.assertTrue(failures.isEmpty(), "Powders must fly away from the dispenser: " + failures);
        helper.succeed();
    }
}
