package hellfirepvp.astralsorcery.test;

import net.minecraftforge.event.TickEvent;
import hellfirepvp.astralsorcery.common.perk.source.ModifierManager;
import hellfirepvp.astralsorcery.common.perk.node.key.KeyMantleFlight;
import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.auxiliary.TimeStopController;
import hellfirepvp.astralsorcery.common.auxiliary.charge.AlignmentChargeHandler;
import hellfirepvp.astralsorcery.common.capability.PlayerProgressHelper;
import hellfirepvp.astralsorcery.common.constellation.IWeakConstellation;
import hellfirepvp.astralsorcery.common.entity.EntityFlare;
import hellfirepvp.astralsorcery.common.entity.EntitySpectralTool;
import hellfirepvp.astralsorcery.common.item.armor.ItemMantle;
import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import hellfirepvp.astralsorcery.common.lib.EntityTypesAS;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.function.Consumer;
import java.util.stream.IntStream;

/** What the mantles of the constellations do for who wears them. */
@GameTestHolder("astralsorcery")
@PrefixGameTestTemplate(false)
public class MantleGameTests {

    private static final String PLATFORM = "astralgametests.platform";
    private static final BlockPos CENTER = new BlockPos(4, 2, 4);
    private static final BlockPos IN_THE_SKY = CENTER.above(250);
    /** Mines and fights more than one block away, and must not do that to other tests. */
    private static final BlockPos ALONE = CENTER.above(150);

    private static ItemStack createMantle(IWeakConstellation constellation) {
        return new ItemStack(ForgeRegistries.ITEMS.getValue(
                AstralSorcery.key("mantle_" + constellation.getRegistryName().getPath())));
    }

    /** Someone who wears a mantle, and is in the world while the action runs. */
    private static void withWearer(GameTestHelper helper, IWeakConstellation constellation, BlockPos at, Item held,
                                   Consumer<ServerPlayer> action) {
        CrystalGameTests.withPlayer(helper, new ItemStack(held), player -> {
            player.setGameMode(GameType.SURVIVAL);
            player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(at)));
            player.setItemSlot(EquipmentSlot.CHEST, createMantle(constellation));
            helper.getLevel().addNewPlayer(player);
            try {
                action.accept(player);
            } finally {
                helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
            }
        });
    }

    private static void clear(GameTestHelper helper, BlockPos center, int radius) {
        BlockPos at = helper.absolutePos(center);
        BlockPos.betweenClosedStream(at.offset(-radius, -radius, -radius), at.offset(radius, radius, radius))
                .forEach(pos -> helper.getLevel().setBlock(pos, Blocks.AIR.defaultBlockState(), 2));
        helper.getLevel().getEntitiesOfClass(Entity.class, new AABB(at).inflate(radius)).forEach(Entity::discard);
    }

    /** Mantles used to have diamond armor's values, and gave potion effects that the original doesn't have. */
    @GameTest(template = PLATFORM)
    public void testMantlesAreArmorWithoutPotionEffects(GameTestHelper helper) {
        for (IWeakConstellation constellation : List.of(ConstellationsAS.AEVITAS, ConstellationsAS.ARMARA,
                ConstellationsAS.DISCIDIA, ConstellationsAS.EVORSIO, ConstellationsAS.VICIO, ConstellationsAS.BOOTES,
                ConstellationsAS.FORNAX, ConstellationsAS.HOROLOGIUM, ConstellationsAS.LUCERNA,
                ConstellationsAS.MINERALIS, ConstellationsAS.OCTANS, ConstellationsAS.PELOTRIO)) {
            withWearer(helper, constellation, CENTER, Items.AIR, player -> {
                String name = constellation.getRegistryName().getPath();
                ItemStack mantle = player.getItemBySlot(EquipmentSlot.CHEST);
                helper.assertTrue(mantle.getMaxDamage() == 486 && mantle.getEnchantmentValue() == 24
                                && mantle.getItem() instanceof ItemMantle item && item.getDefense() == 7
                                && item.getToughness() == 1.5F
                                && item.isValidRepairItem(mantle, new ItemStack(ItemsAS.STARDUST.get())),
                        "Wrong armor values: " + name);
                helper.assertTrue(ItemMantle.getEffect(player, constellation) != null
                        && ItemMantle.getEffect(player, null) != null, "There must be an effect: " + name);
                for (int i = 0; i < 41; i++) {
                    player.doTick();
                }
                helper.assertTrue(player.getActiveEffects().isEmpty(), "No potion effects: " + name);
            });
        }
        helper.succeed();
    }

    /** Only who knows the constellation can walk on air. Sneaking leads down. */
    @GameTest(template = PLATFORM)
    public void testAevitasWalksOnAir(GameTestHelper helper) {
        clear(helper, IN_THE_SKY, 4);
        withWearer(helper, ConstellationsAS.AEVITAS, IN_THE_SKY, Items.AIR, player -> {
            double y = player.getY();
            player.move(MoverType.SELF, new Vec3(0, -0.5, 0));
            helper.assertTrue(player.getY() < y, "Aevitas isn't discovered yet");

            PlayerProgressHelper.getProgressOrThrow(player)
                    .discoverConstellation(ConstellationsAS.AEVITAS.getRegistryName());
            player.setPos(player.getX(), y, player.getZ());
            player.move(MoverType.SELF, new Vec3(0.3, -0.5, 0));
            helper.assertTrue(player.getY() == y && player.onGround(), "Should stand on air, moved "
                    + (player.getY() - y));
            float charge = AlignmentChargeHandler.INSTANCE.getCurrentCharge(player, LogicalSide.SERVER);
            ItemMantle.getEffect(player, null).onServerTick(player);
            helper.assertTrue(AlignmentChargeHandler.INSTANCE.getCurrentCharge(player, LogicalSide.SERVER) < charge,
                    "Standing on air needs charge");

            player.setPose(Pose.CROUCHING);
            player.move(MoverType.SELF, new Vec3(0, -0.5, 0));
            helper.assertTrue(player.getY() < y, "Sneaking must lead down");
        });
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testVicioIsElytraUntilPerkGrantsFlight(GameTestHelper helper) {
        withWearer(helper, ConstellationsAS.VICIO, CENTER, Items.AIR, player -> {
            ItemStack mantle = player.getItemBySlot(EquipmentSlot.CHEST);
            player.doTick();
            helper.assertTrue(mantle.canElytraFly(player) && !player.getAbilities().mayfly, "Must be an elytra");
            PerkGameTests.allocate(player, KeyMantleFlight.class);
            player.doTick();
            helper.assertTrue(!mantle.canElytraFly(player) && player.getAbilities().mayfly, "Must be able to fly");
        });
        withWearer(helper, ConstellationsAS.OCTANS, CENTER, Items.AIR, player -> helper.assertTrue(
                !player.getItemBySlot(EquipmentSlot.CHEST).canElytraFly(player), "Only Vicio is an elytra"));
        helper.succeed();
    }

    /** Flares follow the wearer, attack for them, and disappear without the mantle. */
    @GameTest(template = PLATFORM)
    public void testBootesFlaresFollowAndAttack(GameTestHelper helper) {
        clear(helper, IN_THE_SKY, 6);
        withWearer(helper, ConstellationsAS.BOOTES, IN_THE_SKY, Items.AIR, player -> {
            player.tickCount = 80;
            for (int i = 0; i < 200; i++) {
                AlignmentChargeHandler.INSTANCE.onPlayerLogout(
                        new net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent(player));
                ItemMantle.getEffect(player, null).onServerTick(player);
            }
            List<EntityFlare> flares = helper.getLevel().getEntitiesOfClass(EntityFlare.class,
                    player.getBoundingBox().inflate(8));
            helper.assertTrue(flares.size() == 3, "There should be 3 flares, but there are " + flares.size());
            EntityFlare flare = flares.get(0);
            Zombie zombie = EntityType.ZOMBIE.create(helper.getLevel());
            zombie.setPos(player.position().add(3, 0, 0));
            helper.getLevel().addFreshEntity(zombie);
            player.attack(zombie);
            helper.assertTrue(flare.getTarget() == zombie, "Flares should attack with the wearer");
            zombie.setNoGravity(true);
            float health = zombie.getHealth();
            for (int i = 0; i < 2000 && zombie.getHealth() >= health; i++) {
                zombie.invulnerableTime = 0;
                flare.tick();
            }
            helper.assertTrue(zombie.getHealth() < health, "The flare must hurt the zombie");
            zombie.discard();
            player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
            flares.forEach(each -> {
                each.setTarget(null);
                each.invulnerableTime = 0;
                each.tick();
            });
            helper.assertTrue(flares.stream().noneMatch(Entity::isAlive), "Flares need the mantle");
            flares.forEach(Entity::discard);
        });
        helper.succeed();
    }

    /** Time stands still for machines as well, and continues later. */
    @GameTest(template = PLATFORM, timeoutTicks = 200)
    public void testStoppedTimeStopsMachines(GameTestHelper helper) {
        BlockPos at = CENTER.above(400 - 250 + 30);
        clear(helper, at, 2);
        helper.setBlock(at, Blocks.FURNACE);
        FurnaceBlockEntity furnace = (FurnaceBlockEntity) helper.getBlockEntity(at);
        furnace.setItem(0, new ItemStack(Items.RAW_IRON));
        furnace.setItem(1, new ItemStack(Items.COAL));
        TimeStopController.INSTANCE.stopTime(helper.getLevel(), helper.absolutePos(at), 3F, 40, null);
        helper.runAfterDelay(30, () -> helper.assertTrue(isUnlit(furnace), "The furnace must not work"));
        helper.runAfterDelay(50, () -> {
            helper.assertTrue(!isUnlit(furnace), "The furnace must work again");
            helper.assertTrue(TimeStopController.INSTANCE.getZoneAt(helper.getLevel(), helper.absolutePos(at)) == null,
                    "The time has to continue");
            helper.succeed();
        });
    }

    private static boolean isUnlit(AbstractFurnaceBlockEntity furnace) {
        return !furnace.getItem(1).isEmpty();
    }

    /** Walls are mined 5 wide, from the feet of the player. What is harder than the mined block stays. */
    @GameTest(template = PLATFORM)
    public void testEvorsioMinesPlane(GameTestHelper helper) {
        clear(helper, ALONE, 7);
        BlockPos wall = ALONE.south(2);
        for (int x = -4; x <= 4; x++) {
            for (int y = -1; y <= 5; y++) {
                helper.setBlock(wall.offset(x, y, 0), Blocks.STONE);
                helper.setBlock(wall.offset(x, y, 1), Blocks.STONE);
            }
        }
        helper.setBlock(wall.offset(1, 1, 0), Blocks.OBSIDIAN);
        withWearer(helper, ConstellationsAS.EVORSIO, ALONE, Items.DIAMOND_PICKAXE, player -> {
            player.setYRot(0);
            player.setXRot(0);
            player.setOldPosAndRot();
            ModifierManager.INSTANCE.tick(TickEvent.Type.PLAYER, player, LogicalSide.SERVER);
            player.gameMode.destroyBlock(helper.absolutePos(wall.above()));
        });
        long mined = IntStream.rangeClosed(-4, 4).mapToLong(x -> IntStream.rangeClosed(-1, 5)
                .filter(y -> helper.getBlockState(wall.offset(x, y, 0)).isAir()).count()).sum();
        helper.assertTrue(mined == 24, "5x5 without the obsidian should be mined, but it was " + mined);
        helper.assertBlockPresent(Blocks.OBSIDIAN, wall.offset(1, 1, 0));
        helper.assertBlockPresent(Blocks.STONE, wall.offset(0, 1, 1));
        clear(helper, ALONE, 7);
        helper.succeed();
    }

    /** The pickaxe gives what it mines to the owner, and disappears when nothing is left. */
    @GameTest(template = PLATFORM, timeoutTicks = 400)
    public void testSpectralPickaxeMinesForOwner(GameTestHelper helper) {
        BlockPos at = CENTER.above(180);
        clear(helper, at, 9);
        helper.setBlock(at.east(2), Blocks.STONE);
        helper.setBlock(at.east(3), Blocks.DIAMOND_ORE);
        helper.setBlock(at.east(4), Blocks.CHEST);
        CrystalGameTests.withPlayer(helper, ItemStack.EMPTY, player -> {
            player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(at)));
            EntitySpectralTool tool = EntitySpectralTool.createPickaxe(player);
            helper.getLevel().addFreshEntity(tool);
            helper.assertTrue(!tool.shouldBeSaved(), "Spectral tools aren't saved");
            helper.succeedWhen(() -> {
                helper.assertTrue(player.getInventory().countItem(Items.COBBLESTONE) == 1
                        && player.getInventory().countItem(Items.DIAMOND) == 1, "The drops belong to the owner");
                helper.assertBlockPresent(Blocks.CHEST, at.east(4));
                helper.assertTrue(tool.isRemoved(), "The tool must disappear when it's idle");
            });
        });
    }

    @GameTest(template = PLATFORM, timeoutTicks = 400)
    public void testSpectralAxeFellsTreeAndSwordFights(GameTestHelper helper) {
        BlockPos at = CENTER.above(220);
        clear(helper, at, 10);
        for (int y = 0; y < 4; y++) {
            helper.setBlock(at.offset(2, y, 0), Blocks.OAK_LOG);
        }
        helper.setBlock(at.offset(-2, 0, 0), Blocks.STONE);
        Zombie zombie = EntityType.ZOMBIE.create(helper.getLevel());
        zombie.setNoAi(true);
        zombie.setNoGravity(true);
        zombie.setPos(Vec3.atBottomCenterOf(helper.absolutePos(at.north(3))));
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        helper.getLevel().addFreshEntity(zombie);
        CrystalGameTests.withPlayer(helper, ItemStack.EMPTY, player -> {
            player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(at)));
            helper.getLevel().addFreshEntity(EntitySpectralTool.createAxe(player));
            helper.getLevel().addFreshEntity(EntitySpectralTool.createSword(player));
            helper.succeedWhen(() -> {
                helper.assertTrue(player.getInventory().countItem(Items.OAK_LOG) == 4, "The tree must be felled");
                helper.assertBlockPresent(Blocks.STONE, at.offset(-2, 0, 0));
                helper.assertTrue(!zombie.isAlive() || zombie.getHealth() < zombie.getMaxHealth(),
                        "The sword must fight");
                zombie.discard();
            });
        });
    }

    /** Flares that appear on their own fly around, and kill bats. */
    @GameTest(template = PLATFORM)
    public void testAmbientFlareKillsBats(GameTestHelper helper) {
        BlockPos at = CENTER.above(280);
        clear(helper, at, 4);
        EntityFlare flare = EntityTypesAS.FLARE.get().create(helper.getLevel());
        flare.setAmbient(true);
        flare.setPos(Vec3.atCenterOf(helper.absolutePos(at)));
        helper.getLevel().addFreshEntity(flare);
        Bat bat = EntityType.BAT.create(helper.getLevel());
        bat.setNoAi(true);
        bat.setPos(flare.position().add(3, 0, 0));
        helper.getLevel().addFreshEntity(bat);
        for (int i = 0; i < 500 && bat.isAlive(); i++) {
            flare.tick();
        }
        helper.assertTrue(!bat.isAlive(), "The bat must be killed");
        helper.assertTrue(flare.isAlive(), "The flare stays");
        flare.hurt(helper.getLevel().damageSources().generic(), 0.5F);
        helper.assertTrue(!flare.isAlive(), "Any damage is deadly for flares");
        helper.succeed();
    }
}
