package hellfirepvp.astralsorcery.test;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.entity.EntityCrystal;
import hellfirepvp.astralsorcery.common.entity.EntityGrapplingHook;
import hellfirepvp.astralsorcery.common.entity.EntityItemHighlighted;
import hellfirepvp.astralsorcery.common.entity.EntityShootingStar;
import hellfirepvp.astralsorcery.common.item.ItemConstellationPaper;
import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import hellfirepvp.astralsorcery.common.lib.EntityTypesAS;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.awt.Color;
import java.util.List;

/** Hooks of the grapple wand, and dropped items with an entity of their own. */
@GameTestHolder(AstralSorcery.MODID)
@PrefixGameTestTemplate(false)
public class ThrownAndDroppedGameTests {

    private static final String PLATFORM = "astralgametests.platform";
    private static final BlockPos CENTER = new BlockPos(2, 2, 2);

    /** The hook sticks to what it hits, pulls its thrower there and lets go. */
    @GameTest(template = PLATFORM, timeoutTicks = 120)
    public void testGrapplingHookPullsThrower(GameTestHelper helper) {
        BlockPos ceiling = CENTER.above(9);
        helper.setBlock(ceiling, Blocks.STONE);
        ArmorStand thrower = helper.spawn(EntityType.ARMOR_STAND, CENTER);
        double startY = thrower.getY();
        thrower.setXRot(-90F);
        EntityGrapplingHook hook = new EntityGrapplingHook(helper.getLevel(), thrower);
        helper.getLevel().addFreshEntity(hook);
        boolean[] pulled = new boolean[1];
        helper.onEachTick(() -> pulled[0] |= hook.isPulling() && thrower.getY() > startY + 3);
        helper.succeedWhen(() -> {
            helper.assertTrue(pulled[0], "Thrower should be pulled up");
            helper.assertTrue(hook.isRemoved(), "Hook should let go");
            helper.setBlock(ceiling, Blocks.AIR);
            thrower.discard();
        });
    }

    /** A hook that hits nothing disappears. */
    @GameTest(template = PLATFORM, timeoutTicks = 80)
    public void testGrapplingHookDisappears(GameTestHelper helper) {
        ArmorStand thrower = helper.spawn(EntityType.ARMOR_STAND, CENTER);
        EntityGrapplingHook hook = new EntityGrapplingHook(helper.getLevel(), thrower);
        hook.setNoGravity(true);
        hook.setDeltaMovement(Vec3.ZERO);
        helper.getLevel().addFreshEntity(hook);
        helper.succeedWhen(() -> {
            helper.assertTrue(hook.isRemoved() && !hook.isPulling(), "Hook should disappear");
            thrower.discard();
        });
    }

    /** The give command drops an item that nobody can pick up, next to the one in the inventory. */
    @GameTest(template = PLATFORM)
    public void testGivenCrystalIsNotDoubled(GameTestHelper helper) {
        ItemEntity dropped = drop(helper, new ItemStack(ItemsAS.ROCK_CRYSTAL.get()));
        dropped.makeFakeItem();
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(items(helper).isEmpty(), "The crystal must not stay, was " + items(helper));
            helper.succeed();
        });
    }

    @GameTest(template = PLATFORM)
    public void testDroppedCrystalStays(GameTestHelper helper) {
        drop(helper, new ItemStack(ItemsAS.ROCK_CRYSTAL.get()));
        helper.runAfterDelay(30, () -> {
            List<ItemEntity> items = items(helper);
            helper.assertTrue(items.size() == 1 && items.get(0) instanceof EntityCrystal crystal
                    && crystal.getHighlightColor() != null && !crystal.isCurrentlyGlowing()
                    && crystal.onGround() && crystal.getBbWidth() == 0.5F, "Expected a shining crystal, was " + items);
            items.forEach(Entity::discard);
            helper.succeed();
        });
    }

    @GameTest(template = PLATFORM)
    public void testDroppedPaperHasConstellationColor(GameTestHelper helper) {
        ItemStack paper = new ItemStack(ItemsAS.CONSTELLATION_PAPER.get());
        ItemConstellationPaper.setConstellation(paper, ConstellationsAS.AEVITAS.getRegistryName());
        drop(helper, paper);
        helper.runAfterDelay(10, () -> {
            List<ItemEntity> items = items(helper);
            Color color = ConstellationsAS.AEVITAS.getConstellationColor();
            helper.assertTrue(items.size() == 1 && items.get(0) instanceof EntityItemHighlighted item
                    && color.equals(item.getHighlightColor()), "Expected a shining paper, was " + items);
            items.forEach(Entity::discard);
            helper.succeed();
        });
    }

    @GameTest(template = PLATFORM)
    public void testShootingStarLeavesItems(GameTestHelper helper) {
        items(helper).forEach(Entity::discard);
        EntityShootingStar star = helper.spawn(EntityTypesAS.SHOOTING_STAR.get(), CENTER.above(5));
        helper.succeedWhen(() -> {
            List<ItemEntity> items = items(helper);
            helper.assertTrue(star.isRemoved() && !items.isEmpty(), "Star should leave items on the ground");
            items.forEach(Entity::discard);
        });
    }

    private static ItemEntity drop(GameTestHelper helper, ItemStack stack) {
        items(helper).forEach(Entity::discard);
        Vec3 pos = helper.absoluteVec(Vec3.atBottomCenterOf(CENTER));
        ItemEntity item = new ItemEntity(helper.getLevel(), pos.x, pos.y, pos.z, stack, 0, 0, 0);
        helper.getLevel().addFreshEntity(item);
        return item;
    }

    private static List<ItemEntity> items(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(CENTER)).inflate(3));
    }
}
