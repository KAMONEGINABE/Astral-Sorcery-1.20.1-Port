package hellfirepvp.astralsorcery.test;

import com.mojang.authlib.GameProfile;
import hellfirepvp.astralsorcery.common.auxiliary.TileAcceleration;
import hellfirepvp.astralsorcery.common.auxiliary.TimeStopController;
import hellfirepvp.astralsorcery.common.constellation.IWeakConstellation;
import hellfirepvp.astralsorcery.common.constellation.effect.CEffectAevitas;
import hellfirepvp.astralsorcery.common.constellation.effect.CEffectArmara;
import hellfirepvp.astralsorcery.common.constellation.effect.CEffectBootes;
import hellfirepvp.astralsorcery.common.constellation.effect.CEffectDiscidia;
import hellfirepvp.astralsorcery.common.constellation.effect.CEffectEvorsio;
import hellfirepvp.astralsorcery.common.constellation.effect.CEffectFornax;
import hellfirepvp.astralsorcery.common.constellation.effect.CEffectHorologium;
import hellfirepvp.astralsorcery.common.constellation.effect.CEffectLucerna;
import hellfirepvp.astralsorcery.common.constellation.effect.CEffectMineralis;
import hellfirepvp.astralsorcery.common.constellation.effect.CEffectOctans;
import hellfirepvp.astralsorcery.common.constellation.effect.CEffectPelotrio;
import hellfirepvp.astralsorcery.common.constellation.effect.CEffectVicio;
import hellfirepvp.astralsorcery.common.constellation.effect.ConstellationEffect;
import hellfirepvp.astralsorcery.common.constellation.effect.ConstellationEffectProperties;
import hellfirepvp.astralsorcery.common.data.config.registry.EntityTransmutationRegistry;
import hellfirepvp.astralsorcery.common.data.config.registry.sets.EntityTransmutationEntry;
import hellfirepvp.astralsorcery.common.event.helper.EventHelperSpawnDeny;
import hellfirepvp.astralsorcery.common.item.crystal.ItemAttunedRockCrystal;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.lib.ConstellationsAS;
import hellfirepvp.astralsorcery.common.lib.CrystalPropertiesAS;
import hellfirepvp.astralsorcery.common.lib.EffectsAS;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import hellfirepvp.astralsorcery.common.lib.StructuresAS;
import hellfirepvp.astralsorcery.common.starlight.WorldNetworkHandler;
import hellfirepvp.astralsorcery.common.tile.BlockEntityRitualLink;
import hellfirepvp.astralsorcery.common.tile.BlockEntityRitualPedestal;
import hellfirepvp.astralsorcery.common.util.block.WorldBlockPos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

/** The ritual pedestal, and what the rituals of the constellations do. */
@GameTestHolder("astralsorcery")
@PrefixGameTestTemplate(false)
public class RitualGameTests {

    private static final String PLATFORM = "astralgametests.platform";

    private static final BlockPos CENTER = new BlockPos(4, 2, 4);
    /** High above the platform, which may be underground, for what needs open sky or space below. */
    private static final BlockPos IN_THE_SKY = CENTER.above(300);
    /** Where a ritual can't destroy what other tests place. */
    private static final BlockPos ALONE = CENTER.above(200);
    private static final double SIZE = 3;

    // =========================================================================
    // Pedestal
    // =========================================================================

    /** Only attuned crystals fit, one at a time, and come out again. */
    @GameTest(template = PLATFORM)
    public void testPedestalHoldsAttunedCrystal(GameTestHelper helper) {
        helper.setBlock(CENTER, BlocksAS.RITUAL_PEDESTAL.get());
        BlockEntityRitualPedestal pedestal = (BlockEntityRitualPedestal) helper.getBlockEntity(CENTER);
        ItemStack plain = new ItemStack(ItemsAS.ROCK_CRYSTAL.get());
        helper.assertTrue(pedestal.tryPlaceCrystal(plain) == plain, "Crystals have to be attuned");

        Player player = helper.makeMockPlayer();
        ItemStack crystal = createCrystal(ConstellationsAS.AEVITAS);
        player.setItemInHand(InteractionHand.MAIN_HAND, crystal.copy());
        helper.useBlock(CENTER, player);
        helper.assertTrue(player.getMainHandItem().isEmpty()
                && ItemStack.matches(pedestal.getCurrentCrystal(), crystal), "Crystal must be on the pedestal");
        helper.assertTrue(pedestal.tryPlaceCrystal(crystal) == crystal, "Only one crystal fits");

        player.setShiftKeyDown(true);
        helper.useBlock(CENTER, player);
        helper.assertTrue(ItemStack.matches(player.getMainHandItem(), crystal)
                && pedestal.getCurrentCrystal().isEmpty(), "Sneaking must take out the crystal");

        IItemHandler fromBelow = pedestal.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.DOWN)
                .orElseThrow(IllegalStateException::new);
        helper.assertTrue(!fromBelow.insertItem(0, plain, false).isEmpty(), "Only attuned crystals from below");
        helper.assertTrue(fromBelow.insertItem(0, crystal.copy(), false).isEmpty(), "Crystal from below");
        helper.assertFalse(pedestal.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).isPresent(),
                "No automation from above");

        helper.setBlock(CENTER.above(), Blocks.STONE);
        helper.assertTrue(pedestal.getCurrentCrystal().isEmpty(), "A block above must push off the crystal");
        // Crystals have their own item entity
        helper.succeedWhen(() -> helper.assertTrue(getItems(helper, CENTER)
                .anyMatch(item -> item.is(ItemsAS.ATTUNED_ROCK_CRYSTAL.get())), "The crystal must drop"));
    }

    /** Matching starlight has marks appear. A lens that stands at one and is linked to the pedestal counts. */
    @GameTest(template = PLATFORM, timeoutTicks = 200)
    public void testLensesEnhanceRitual(GameTestHelper helper) {
        BlockEntityRitualPedestal pedestal = placeRitual(helper, IN_THE_SKY, ConstellationsAS.VICIO);
        helper.runAtTickTime(25, () -> {
            helper.assertTrue(pedestal.isWorking(), "Ritual must work");
            pedestal.receiveStarlight(1, ConstellationsAS.AEVITAS.getRegistryName());
            helper.assertTrue(pedestal.getMirrors().isEmpty(), "Starlight of other constellations doesn't count");
            for (int i = 0; i < 20; i++) {
                pedestal.receiveStarlight(1, ConstellationsAS.VICIO.getRegistryName());
            }
            Set<BlockPos> marks = pedestal.getMirrors().keySet();
            helper.assertTrue(marks.size() == BlockEntityRitualPedestal.MAX_MIRROR_COUNT,
                    "Expected all marks, got " + marks);
            helper.assertTrue(pedestal.getMirrorCount() == 0, "There are no lenses yet");

            BlockPos lens = IN_THE_SKY.offset(marks.iterator().next());
            helper.setBlock(lens, BlocksAS.LENS.get());
            BlockPos at = helper.absolutePos(lens);
            WorldNetworkHandler.getOrCreate(helper.getLevel()).addLink(at, pedestal.getBlockPos());
        });
        helper.runAtTickTime(60, () -> {
            helper.assertTrue(pedestal.getMirrorCount() == 1, "The lens must enhance the ritual");
            float enhanced = pedestal.getRadius();
            CompoundTag saved = pedestal.saveWithoutMetadata();
            BlockEntityRitualPedestal loaded = new BlockEntityRitualPedestal(pedestal.getBlockPos(),
                    pedestal.getBlockState());
            loaded.load(saved);
            helper.assertTrue(loaded.getMirrors().equals(pedestal.getMirrors()) && loaded.getRadius() == enhanced,
                    "Lenses must be remembered");

            pedestal.tryPlaceCrystal(ItemStack.EMPTY);
        });
        helper.runAtTickTime(65, () -> {
            helper.assertFalse(pedestal.isWorking() || !pedestal.getMirrors().isEmpty(),
                    "Ritual must end without a crystal");
            helper.succeed();
        });
    }

    /** A ritual anchor above the pedestal moves the ritual to the anchor it is linked to. */
    @GameTest(template = PLATFORM, timeoutTicks = 200)
    public void testRitualAtLinkedAnchor(GameTestHelper helper) {
        BlockEntityRitualPedestal pedestal = placeRitual(helper, IN_THE_SKY, ConstellationsAS.AEVITAS);
        BlockPos anchor = IN_THE_SKY.offset(BlockEntityRitualPedestal.RITUAL_ANCHOR_OFFSET);
        BlockPos far = IN_THE_SKY.above(60);
        helper.setBlock(anchor, BlocksAS.RITUAL_LINK.get());
        helper.setBlock(far, BlocksAS.RITUAL_LINK.get());
        ((BlockEntityRitualLink) helper.getBlockEntity(anchor))
                .onBlockLinkCreate(helper.makeMockPlayer(), helper.absolutePos(far));
        Pig near = spawn(helper, EntityType.PIG, IN_THE_SKY.offset(1, 1, 1));
        Pig linked = spawn(helper, EntityType.PIG, far.offset(1, 1, 1));
        near.setHealth(1);
        linked.setHealth(1);
        helper.runAtTickTime(190, () -> {
            helper.assertTrue(helper.absolutePos(far).equals(pedestal.getRitualLinkTo()), "Pedestal must be linked");
            helper.assertTrue(linked.getHealth() > 1, "Ritual must take place at the anchor");
            helper.assertTrue(near.getHealth() == 1, "Ritual mustn't take place at the pedestal");
            helper.succeed();
        });
    }

    // =========================================================================
    // Rituals
    // =========================================================================

    @GameTest(template = PLATFORM)
    public void testAevitas(GameTestHelper helper) {
        helper.setBlock(CENTER.east().below(), Blocks.FARMLAND);
        helper.setBlock(CENTER.east(), Blocks.WHEAT);
        Cow cow = spawn(helper, EntityType.COW, CENTER.west());
        run(helper, new CEffectAevitas(), CENTER, false, 4000);
        helper.assertBlockProperty(CENTER.east(), CropBlock.AGE, CropBlock.MAX_AGE);
        helper.assertTrue(cow.hasEffect(MobEffects.REGENERATION), "Living beings must regenerate");

        run(helper, new CEffectAevitas(), CENTER, true, 4000);
        helper.assertTrue(cow.hasEffect(EffectsAS.EFFECT_BLEED.get()) && cow.hasEffect(MobEffects.HUNGER),
                "The corrupted ritual must harm living beings");
        helper.assertBlockPresent(Blocks.WHEAT, CENTER.east());
        helper.assertBlockProperty(CENTER.east(), CropBlock.AGE, 0);
        helper.assertItemEntityPresent(Items.WHEAT, CENTER, 2);
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testArmara(GameTestHelper helper) {
        Arrow arrow = spawn(helper, EntityType.ARROW, CENTER.east(2));
        arrow.setDeltaMovement(-0.5, 0, 0);
        Zombie zombie = spawn(helper, EntityType.ZOMBIE, CENTER.west(2));
        run(helper, new CEffectArmara(), CENTER, false, 10);
        helper.assertTrue(arrow.getDeltaMovement().x > 0, "Projectiles must be pushed away");
        helper.assertTrue(zombie.getDeltaMovement().x < 0, "Mobs must be pushed away");
        helper.assertTrue(isSpawnDenied(helper, CENTER), "Mobs mustn't spawn");

        run(helper, new CEffectArmara(), CENTER, true, 1);
        helper.assertTrue(zombie.hasEffect(MobEffects.DAMAGE_BOOST), "The corrupted ritual must strengthen mobs");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testBootes(GameTestHelper helper) {
        Cow cow = spawn(helper, EntityType.COW, CENTER.east());
        run(helper, new CEffectBootes(), CENTER, false, 20_000);
        helper.assertTrue(cow.getHealth() == cow.getMaxHealth(), "Animals mustn't be harmed");
        helper.assertItemEntityPresent(Items.LEATHER, CENTER, 4);

        run(helper, new CEffectBootes(), CENTER, true, 1);
        helper.assertTrue(cow.isDeadOrDying(), "The corrupted ritual must kill animals");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testDiscidia(GameTestHelper helper) {
        Zombie zombie = spawn(helper, EntityType.ZOMBIE, CENTER.east());
        zombie.setHealth(1);
        run(helper, new CEffectDiscidia(), CENTER, true, 60);
        helper.assertTrue(zombie.getHealth() > 1, "The corrupted ritual must heal monsters");
        run(helper, new CEffectDiscidia(), CENTER, false, 200);
        helper.assertTrue(zombie.isDeadOrDying(), "Ritual must do damage");
        helper.succeed();
    }

    /** Breaks what is around it except for the structure, and blocks like those that stand close to it. */
    @GameTest(template = PLATFORM, batch = "ritual_evorsio", timeoutTicks = 200)
    public void testEvorsio(GameTestHelper helper) {
        placeRitual(helper, ALONE, ConstellationsAS.EVORSIO);
        BlockPos broken = ALONE.offset(2, 4, 2);
        BlockPos spared = ALONE.offset(-2, 4, 2);
        BlockPos unbreakable = ALONE.offset(2, 4, -2);
        helper.setBlock(broken, Blocks.DIRT);
        helper.setBlock(spared, Blocks.GOLD_BLOCK);
        helper.setBlock(unbreakable, Blocks.BEDROCK);
        helper.setBlock(ALONE.offset(4, 0, 0), Blocks.GOLD_BLOCK);
        helper.runAtTickTime(40, () -> {
            run(helper, new CEffectEvorsio(), ALONE, false, 4000, 5);
            helper.assertBlockPresent(Blocks.AIR, broken);
            helper.assertBlockPresent(Blocks.GOLD_BLOCK, spared);
            helper.assertBlockPresent(Blocks.BEDROCK, unbreakable);
            helper.assertTrue(StructuresAS.getRitualPedestal().matches(helper.getLevel(),
                    helper.absolutePos(ALONE)), "Structure must stay");
            helper.assertItemEntityPresent(Items.DIRT, ALONE.above(), 1.5);

            run(helper, new CEffectEvorsio(), ALONE, true, 4000, 5);
            helper.assertBlockPresent(Blocks.STONE, ALONE.below(2));
            helper.assertBlockPresent(Blocks.AIR, broken);
            helper.succeed();
        });
    }

    @GameTest(template = PLATFORM)
    public void testFornax(GameTestHelper helper) {
        BlockPos below = IN_THE_SKY.below(2);
        helper.setBlock(below, Blocks.ICE);
        helper.setBlock(IN_THE_SKY.east(), Blocks.ICE);
        run(helper, new CEffectFornax(), IN_THE_SKY, false, 2000);
        helper.assertBlockNotPresent(Blocks.ICE, below);
        helper.assertBlockPresent(Blocks.ICE, IN_THE_SKY.east());

        helper.setBlock(below, Blocks.WATER);
        run(helper, new CEffectFornax(), IN_THE_SKY, true, 2000);
        helper.assertBlockNotPresent(Blocks.WATER, below);
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testHorologium(GameTestHelper helper) {
        helper.setBlock(CENTER.east(), Blocks.FURNACE);
        helper.setBlock(CENTER.west(), Blocks.CHEST);
        helper.setBlock(CENTER.north(), BlocksAS.RITUAL_PEDESTAL.get());
        FurnaceBlockEntity furnace = (FurnaceBlockEntity) helper.getBlockEntity(CENTER.east());
        furnace.setItem(0, new ItemStack(Items.IRON_ORE));
        furnace.setItem(1, new ItemStack(Items.COAL));
        helper.assertFalse(TileAcceleration.canAccelerate(helper.getLevel(), helper.absolutePos(CENTER.west()))
                || TileAcceleration.canAccelerate(helper.getLevel(), helper.absolutePos(CENTER.north())),
                "Chests and pedestals mustn't be accelerated");
        run(helper, new CEffectHorologium(), CENTER, false, 5000);
        helper.assertTrue(furnace.getItem(2).is(Items.IRON_INGOT), "Furnace must have been accelerated");

        Pig pig = spawn(helper, EntityType.PIG, CENTER.south());
        run(helper, new CEffectHorologium(), CENTER, true, 1);
        helper.assertTrue(TimeStopController.INSTANCE.isStopped(pig), "The corrupted ritual must stop time");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testLucerna(GameTestHelper helper) {
        new CEffectLucerna().runStatusEffect(helper.getLevel(), helper.absolutePos(CENTER),
                new ConstellationEffectProperties(SIZE));
        helper.assertTrue(isSpawnDenied(helper, CENTER), "Mobs mustn't spawn");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testMineralis(GameTestHelper helper) {
        BlockPos replaced = IN_THE_SKY.offset(2, -1, 1);
        helper.setBlock(replaced, Blocks.STONE);
        helper.setBlock(replaced.south(), Blocks.DIRT);
        run(helper, new CEffectMineralis(), IN_THE_SKY, false, 4000);
        BlockState ore = helper.getBlockState(replaced);
        helper.assertTrue(ore.is(Tags.Blocks.ORES) && !ore.is(Tags.Blocks.ORES_IN_GROUND_DEEPSLATE),
                "Stone must turn into ore, got " + ore);
        helper.assertBlockPresent(Blocks.DIRT, replaced.south());
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testOctans(GameTestHelper helper) {
        // Far enough from the ritual that it isn't above or below its structure
        BlockPos ritual = IN_THE_SKY.west(6);
        for (BlockPos pos : BlockPos.betweenClosed(IN_THE_SKY.offset(-1, 0, -1), IN_THE_SKY.offset(1, 0, 1))) {
            helper.setBlock(pos, Blocks.WATER);
        }
        run(helper, new CEffectOctans(), ritual, false, 20_000, 7);
        helper.assertTrue(getItems(helper, IN_THE_SKY).findAny().isPresent(), "Something must have been caught");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testPelotrio(GameTestHelper helper) {
        BlockPos at = helper.absolutePos(CENTER);
        AABB column = new AABB(at).inflate(5, 400, 5);
        int before = helper.getLevel().getEntitiesOfClass(Mob.class, column).size();
        // At day nothing could appear in oceans
        long time = helper.getLevel().getDayTime();
        helper.getLevel().setDayTime(18000);
        run(helper, new CEffectPelotrio(), CENTER, false, 4000);
        helper.getLevel().setDayTime(time);
        List<Mob> mobs = helper.getLevel().getEntitiesOfClass(Mob.class, column);
        helper.assertTrue(mobs.size() > before, "Mobs must appear");
        mobs.forEach(Entity::discard);
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public void testVicio(GameTestHelper helper) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "ritual_test"));
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(Vec3.atCenterOf(helper.absolutePos(CENTER)));
        helper.getLevel().addNewPlayer(player);
        CEffectVicio vicio = new CEffectVicio();
        vicio.runStatusEffect(helper.getLevel(), helper.absolutePos(CENTER), new ConstellationEffectProperties(SIZE));
        boolean flies = player.getAbilities().mayfly;
        vicio.runStatusEffect(helper.getLevel(), helper.absolutePos(CENTER),
                new ConstellationEffectProperties(SIZE).setCorrupted(true));
        boolean grounded = !player.getAbilities().mayfly && player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN);
        helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
        helper.assertTrue(flies, "Players must be able to fly");
        helper.assertTrue(grounded, "The corrupted ritual must keep players on the ground");
        helper.succeed();
    }

    // =========================================================================
    // Corrupted rituals
    // =========================================================================

    /** Time runs backwards about half as fast as it passes, but only at night. */
    @GameTest(template = PLATFORM)
    public void testCorruptedLucerna(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = level.getDayTime();
        boolean daylight = level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT);
        level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(true, null);
        level.setDayTime(18000);
        runLucerna(helper);
        long night = level.getDayTime();
        level.setDayTime(6000);
        runLucerna(helper);
        long day = level.getDayTime();
        level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, null);
        level.setDayTime(18000);
        runLucerna(helper);
        long stopped = level.getDayTime();
        level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(daylight, null);
        level.setDayTime(before);
        helper.assertTrue(night > 18000 - 700 && night < 18000 - 300, "Nights must be longer, but it is " + night);
        helper.assertTrue(day == 6000, "Days must not change");
        helper.assertTrue(stopped == 18000, "Must not change a time that is fixed");
        helper.assertFalse(isSpawnDenied(helper, CENTER), "Must not keep mobs away");
        helper.succeed();
    }

    private static void runLucerna(GameTestHelper helper) {
        CEffectLucerna lucerna = new CEffectLucerna();
        ConstellationEffectProperties properties = new ConstellationEffectProperties(SIZE).setCorrupted(true);
        for (int i = 0; i < 1000; i++) {
            lucerna.runStatusEffect(helper.getLevel(), helper.absolutePos(CENTER), properties);
        }
    }

    /** Fills the air with stone and a few ores, and leaves everything else alone. */
    @GameTest(template = PLATFORM)
    public void testCorruptedMineralis(GameTestHelper helper) {
        int radius = 7;
        BlockPos wood = ALONE.offset(6, 0, 0);
        helper.setBlock(wood, Blocks.OAK_PLANKS);
        run(helper, new CEffectMineralis(), ALONE, true, 4000, radius);
        int stone = 0;
        int ores = 0;
        int others = 0;
        for (BlockPos pos : getArea(ALONE, radius)) {
            BlockState state = helper.getBlockState(pos);
            if (state.is(Blocks.STONE)) {
                stone++;
            } else if (state.is(Tags.Blocks.ORES)) {
                ores++;
            } else if (!state.isAir()) {
                others++;
            }
        }
        boolean keptWood = helper.getBlockState(wood).is(Blocks.OAK_PLANKS);
        boolean keptPedestal = helper.getBlockState(ALONE).isAir();
        clear(helper, ALONE, radius + 1);
        helper.assertTrue(stone > 30 && ores > 0 && ores < stone, stone + " stone and " + ores + " ores");
        helper.assertTrue(keptWood && others == 1, "Must not replace other blocks");
        helper.assertTrue(keptPedestal, "Must leave space for the ritual");
        helper.succeed();
    }

    /** Floods everything but the ritual itself, and fish come with the water. */
    @GameTest(template = PLATFORM)
    public void testCorruptedOctans(GameTestHelper helper) {
        int radius = 7;
        run(helper, new CEffectOctans(), ALONE, true, 1500, radius);
        int flooded = 0;
        boolean dry = true;
        for (BlockPos pos : getArea(ALONE, radius)) {
            if (!helper.getBlockState(pos).is(Blocks.WATER)) continue;
            flooded++;
            BlockPos offset = pos.subtract(ALONE);
            dry &= offset.getY() < 0 || Math.abs(offset.getX()) > 5 || Math.abs(offset.getZ()) > 5;
        }
        AABB area = new AABB(helper.absolutePos(ALONE)).inflate(radius + 1);
        List<ItemEntity> loot = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area);
        boolean fish = loot.stream().anyMatch(item -> item.getItem().is(ItemTags.FISHES));
        loot.forEach(Entity::discard);
        clear(helper, ALONE, radius + 1);
        helper.assertTrue(flooded > 50, "Must flood the area, but only did " + flooded);
        helper.assertTrue(dry, "The ritual itself must stay dry");
        helper.assertTrue(fish, "There must be fish");
        helper.succeed();
    }

    /** Creatures turn into what the registry says, and stay who they were. */
    @GameTest(template = PLATFORM)
    public void testCorruptedPelotrio(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AABB area = new AABB(helper.absolutePos(ALONE)).inflate(3);
        for (EntityTransmutationEntry entry : EntityTransmutationRegistry.INSTANCE.getEntries()) {
            Entity before = spawn(helper, entry.getFromEntity(), ALONE);
            before.setCustomName(Component.literal("transmuted"));
            run(helper, new CEffectPelotrio(), ALONE, true, 6000);
            List<LivingEntity> after = level.getEntitiesOfClass(LivingEntity.class, area, Entity::isAlive);
            boolean transmuted = after.size() == 1 && after.get(0).getType() == entry.getToEntity()
                    && after.get(0).hasCustomName() && after.get(0).position().equals(before.position())
                    && after.get(0).hasEffect(EffectsAS.EFFECT_DROP_MODIFIER.get());
            after.forEach(Entity::discard);
            helper.assertTrue(transmuted && before.isRemoved(),
                    entry.getFromEntity() + " must turn into " + entry.getToEntity() + ", but there is " + after);
        }
        helper.succeed();
    }

    private static Iterable<BlockPos> getArea(BlockPos center, int radius) {
        return BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius));
    }

    private static void clear(GameTestHelper helper, BlockPos center, int radius) {
        for (BlockPos pos : getArea(helper.absolutePos(center), radius)) {
            helper.getLevel().setBlock(pos, Blocks.AIR.defaultBlockState(),
                    Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    private static ItemStack createCrystal(IWeakConstellation constellation) {
        ItemStack crystal = new ItemStack(ItemsAS.ATTUNED_ROCK_CRYSTAL.get());
        ItemAttunedRockCrystal item = (ItemAttunedRockCrystal) crystal.getItem();
        item.setAttunedConstellation(crystal, constellation);
        item.setAttributes(crystal, CrystalPropertiesAS.CREATIVE_COLLECTOR_ATTRIBUTES);
        return crystal;
    }

    private static BlockEntityRitualPedestal placeRitual(GameTestHelper helper, BlockPos pos,
                                                         IWeakConstellation constellation) {
        // The world above the platform keeps what earlier test runs placed
        helper.setBlock(pos, Blocks.AIR);
        helper.setBlock(pos, BlocksAS.RITUAL_PEDESTAL.get());
        StructuresAS.getRitualPedestal().placeInWorld(helper.getLevel(), helper.absolutePos(pos));
        BlockEntityRitualPedestal pedestal = (BlockEntityRitualPedestal) helper.getBlockEntity(pos);
        pedestal.tryPlaceCrystal(createCrystal(constellation));
        return pedestal;
    }

    private static <T extends Entity> T spawn(GameTestHelper helper, EntityType<T> type, BlockPos pos) {
        T entity = helper.spawn(type, pos);
        entity.setNoGravity(true);
        if (entity instanceof Mob mob) {
            mob.setNoAi(true);
        }
        return entity;
    }

    private static Stream<ItemStack> getItems(GameTestHelper helper, BlockPos pos) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                new AABB(helper.absolutePos(pos)).inflate(3)).stream().map(ItemEntity::getItem);
    }

    private static void run(GameTestHelper helper, ConstellationEffect effect, BlockPos pos, boolean corrupted,
                            int times) {
        run(helper, effect, pos, corrupted, times, SIZE);
    }

    private static void run(GameTestHelper helper, ConstellationEffect effect, BlockPos pos, boolean corrupted,
                            int times, double size) {
        ConstellationEffectProperties properties = new ConstellationEffectProperties(size).setCorrupted(corrupted);
        for (int i = 0; i < times; i++) {
            effect.playEffect(helper.getLevel(), helper.absolutePos(pos), properties);
        }
    }

    /** Also ends the region again. */
    private static boolean isSpawnDenied(GameTestHelper helper, BlockPos pos) {
        return EventHelperSpawnDeny.spawnDenyRegions.remove(
                WorldBlockPos.wrapServer(helper.getLevel(), helper.absolutePos(pos))) != null;
    }
}
