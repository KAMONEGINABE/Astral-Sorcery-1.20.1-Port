package hellfirepvp.astralsorcery.test;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.crafting.nojson.FountainEffectRegistry;
import hellfirepvp.astralsorcery.common.crafting.nojson.fountain.FountainEffect.OperationSegment;
import hellfirepvp.astralsorcery.common.data.world.ChunkFluidEntry;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.lib.CapabilitiesAS;
import hellfirepvp.astralsorcery.common.lib.FluidsAS;
import hellfirepvp.astralsorcery.common.lib.StructuresAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityChalice;
import hellfirepvp.astralsorcery.common.tile.BlockEntityFountain;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The evershifting fountain and its primes. */
@GameTestHolder(AstralSorcery.MODID)
@PrefixGameTestTemplate(false)
public class FountainGameTests {

    private static final String PLATFORM = "astralgametests.platform";
    private static final BlockPos CENTER = new BlockPos(4, 14, 4);
    private static final int WARM_UP_TICKS = 261;

    private static BlockEntityFountain build(GameTestHelper helper, Block prime) {
        enclose(helper);
        StructuresAS.getFountain().placeInWorld(helper.getLevel(), helper.absolutePos(CENTER));
        helper.setBlock(CENTER.below(), prime);
        helper.setBlock(CENTER.above(), BlocksAS.CHALICE.get());
        if (helper.getBlockEntity(CENTER) instanceof BlockEntityFountain fountain) {
            return fountain;
        }
        throw new IllegalStateException("Expected a fountain");
    }

    private static BlockEntityChalice fillChalice(GameTestHelper helper) {
        if (helper.getBlockEntity(CENTER.above()) instanceof BlockEntityChalice chalice) {
            chalice.getTank().fill(new FluidStack(FluidsAS.LIQUID_STARLIGHT.get(), 1000),
                    IFluidHandler.FluidAction.EXECUTE);
            return chalice;
        }
        throw new IllegalStateException("Expected a chalice");
    }

    private static void tick(BlockEntityFountain fountain, int ticks) {
        for (int i = 0; i < ticks; i++) {
            fountain.tick();
        }
    }

    /** The tests run below the ground, water from around them must not flow into the fountain. */
    private static void enclose(GameTestHelper helper) {
        BlockPos center = helper.absolutePos(CENTER);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-5, -12, -5), center.offset(5, 4, 5))) {
            BlockPos offset = pos.subtract(center);
            boolean wall = Math.abs(offset.getX()) == 5 || Math.abs(offset.getZ()) == 5 || offset.getY() == 4;
            set(helper, pos, wall ? Blocks.BARRIER : Blocks.AIR);
        }
    }

    private static void clear(GameTestHelper helper) {
        BlockPos center = helper.absolutePos(CENTER);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-5, -12, -5), center.offset(5, 4, 5))) {
            set(helper, pos, Blocks.AIR);
        }
    }

    private static void set(GameTestHelper helper, BlockPos pos, Block block) {
        helper.getLevel().setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    /** The neromantic prime digs a hole and brings up what is hidden below the chunk. */
    @GameTest(template = PLATFORM, batch = "fountain_liquid")
    public static void testNeromanticPrime(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockEntityFountain fountain = build(helper, BlocksAS.FOUNTAIN_PRIME_LIQUID.get());
        ChunkFluidEntry below = level.getChunkAt(fountain.getBlockPos()).getCapability(CapabilitiesAS.CHUNK_FLUID())
                .orElseThrow(() -> new IllegalStateException("Chunks should have a liquid"));
        helper.assertTrue(below.isInitialized(), "The liquid should be decided when the chunk loads");
        below.setFluid(Fluids.LAVA, 300);
        ChunkFluidEntry loaded = new ChunkFluidEntry();
        loaded.readFromNBT(below.writeToNBT());
        helper.assertTrue(loaded.drain(500, IFluidHandler.FluidAction.SIMULATE).getAmount() == 300
                && loaded.isInitialized(), "The liquid should be saved");

        tick(fountain, 20);
        helper.assertTrue(fountain.getSegment() == OperationSegment.INACTIVE, "It needs liquid starlight");
        BlockEntityChalice chalice = fillChalice(helper);
        BlockPos buried = CENTER.below(8);
        helper.setBlock(buried, Blocks.STONE);
        tick(fountain, 200);
        helper.assertTrue(chalice.getTank().getFluidAmount() < 1000, "It should draw from the chalice");
        helper.assertTrue(fountain.getSegment() == OperationSegment.PREPARATION, "It should be warming up");
        helper.assertBlockPresent(Blocks.STONE, buried);
        tick(fountain, WARM_UP_TICKS);
        helper.assertTrue(fountain.getSegment() == OperationSegment.RUNNING, "It should be warmed up");
        helper.assertBlockPresent(Blocks.AIR, buried);
        helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(buried)).inflate(3))
                .isEmpty(), "What is dug out should be gone");
        helper.assertTrue(fountain.getTank().getFluid().getFluid() == Fluids.LAVA
                && fountain.getTank().getFluidAmount() == 300, "It should bring up all the lava");
        helper.assertTrue(below.isEmpty() && below.drain(100, IFluidHandler.FluidAction.EXECUTE).getFluid()
                == Fluids.WATER, "There should only be water left");

        level.setBlock(fountain.getBlockPos().below(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        tick(fountain, 1);
        helper.assertTrue(fountain.getCurrentEffect() == null, "It should stop without a prime");
        clear(helper);
        helper.succeed();
    }

    /** The ichosic prime pulls creatures in and holds them. */
    @GameTest(template = PLATFORM, batch = "fountain_vortex", timeoutTicks = 200)
    public static void testIchosicPrime(GameTestHelper helper) {
        BlockEntityFountain fountain = build(helper, BlocksAS.FOUNTAIN_PRIME_VORTEX.get());
        fillChalice(helper);
        tick(fountain, WARM_UP_TICKS);
        helper.assertTrue(fountain.getCurrentEffect() == FountainEffectRegistry.EFFECT_VORTEX
                && fountain.getSegment() == OperationSegment.RUNNING, "The vortex should be open");
        Pig pig = helper.spawn(EntityType.PIG, new BlockPos(4, 2, 4));
        Vec3 vortex = Vec3.atCenterOf(fountain.getBlockPos().below(4));
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(AABB.ofSize(vortex, 5.1, 5.1, 5.1).contains(pig.position()),
                    "The pig should be held in the vortex, but is at " + pig.position().subtract(vortex));
            Vec3 held = pig.position();
            helper.runAfterDelay(20, () -> {
                helper.assertTrue(pig.position().distanceTo(held) < 0.1, "The pig should not be able to move");
                pig.discard();
                clear(helper);
                helper.succeed();
            });
        });
    }
}
