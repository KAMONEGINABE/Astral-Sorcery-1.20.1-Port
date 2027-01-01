package hellfirepvp.astralsorcery.common.crafting.nojson.attunement.active;

import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.crafting.nojson.attunement.AttunePlayerRecipe;
import hellfirepvp.astralsorcery.common.crafting.nojson.attunement.AttunementRecipe;
import hellfirepvp.astralsorcery.common.data.research.ResearchManager;
import hellfirepvp.astralsorcery.common.event.helper.EventHelperInvulnerability;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAttunementAltar;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.LogicalSide;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.UUID;

public class ActivePlayerAttunementRecipe extends AttunementRecipe.Active<AttunePlayerRecipe> {

    public static final int DURATION = 800;
    /** How high the player hovers above the altar. */
    public static final double HOVER_HEIGHT = 1.2;

    private static final double ALTAR_HEIGHT = 6 / 16D;
    private static final int HOVER_DELAY = 20;

    private final UUID playerUUID;

    public ActivePlayerAttunementRecipe(@Nonnull AttunePlayerRecipe recipe, @Nonnull IConstellation constellation,
                                        @Nonnull UUID playerUUID) {
        super(recipe, constellation);
        this.playerUUID = playerUUID;
    }

    public ActivePlayerAttunementRecipe(@Nonnull AttunePlayerRecipe recipe, @Nonnull CompoundTag nbt) {
        super(recipe, nbt);
        this.playerUUID = nbt.getUUID("playerUUID");
    }

    @Nonnull
    public UUID getPlayerUUID() {
        return playerUUID;
    }

    @Override
    protected int getDuration() {
        return DURATION;
    }

    @Override
    public boolean matches(@Nonnull BlockEntityAttunementAltar altar) {
        return getPlayer(altar) != null && super.matches(altar);
    }

    /**
     * The player has to stand when their client stops telling where they are, as the server would kick them for flying
     * otherwise. They start to hover afterwards.
     */
    @Override
    public void startCrafting(@Nonnull BlockEntityAttunementAltar altar) {
        ServerPlayer player = getPlayer(altar);
        if (player != null) {
            Vec3 pos = Vec3.atBottomCenterOf(altar.getBlockPos());
            player.connection.teleport(pos.x, pos.y + ALTAR_HEIGHT, pos.z, 0F, 0F);
        }
    }

    @Override
    protected void doTick(@Nonnull LogicalSide side, @Nonnull BlockEntityAttunementAltar altar) {
        ServerPlayer player = side.isServer() ? getPlayer(altar) : null;
        if (player == null) return;
        EventHelperInvulnerability.makeInvulnerable(player);
        if (getTick() >= HOVER_DELAY) {
            player.setPos(Vec3.atBottomCenterOf(altar.getBlockPos()).add(0, HOVER_HEIGHT, 0));
            player.resetFallDistance();
        }
    }

    @Override
    public void finishRecipe(@Nonnull BlockEntityAttunementAltar altar) {
        ServerPlayer player = getPlayer(altar);
        if (player != null) {
            ResearchManager.attuneTo(player, getConstellation().getRegistryName());
        }
    }

    @Nullable
    private ServerPlayer getPlayer(@Nonnull BlockEntityAttunementAltar altar) {
        Level level = altar.getLevel();
        return level != null && level.getPlayerByUUID(playerUUID) instanceof ServerPlayer player && player.isAlive()
                ? player : null;
    }

    @Override
    public void writeToNBT(@Nonnull CompoundTag nbt) {
        super.writeToNBT(nbt);
        nbt.putUUID("playerUUID", playerUUID);
    }
}
