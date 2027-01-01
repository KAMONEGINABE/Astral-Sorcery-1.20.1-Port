package hellfirepvp.astralsorcery.common.crafting.nojson.attunement;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.capability.PlayerProgressHelper;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.constellation.IMajorConstellation;
import hellfirepvp.astralsorcery.common.constellation.world.DayTimeHelper;
import hellfirepvp.astralsorcery.common.crafting.nojson.attunement.active.ActivePlayerAttunementRecipe;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgress;
import hellfirepvp.astralsorcery.common.data.research.ProgressionTier;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAttunementAltar;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.util.FakePlayer;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Objects;

/** Attunes a player who stands on the altar to a bright constellation they know. */
public class AttunePlayerRecipe extends AttunementRecipe<ActivePlayerAttunementRecipe> {

    public AttunePlayerRecipe() {
        super(AstralSorcery.key("attune_player"));
    }

    @Override
    public boolean canStartCrafting(@Nonnull BlockEntityAttunementAltar altar) {
        Level level = altar.getLevel();
        return level != null && DayTimeHelper.isNight(level) && findEligiblePlayer(altar) != null;
    }

    @Nonnull
    @Override
    public ActivePlayerAttunementRecipe createRecipe(@Nonnull BlockEntityAttunementAltar altar) {
        return new ActivePlayerAttunementRecipe(this, Objects.requireNonNull(altar.getActiveConstellation()),
                Objects.requireNonNull(findEligiblePlayer(altar)).getUUID());
    }

    @Nonnull
    @Override
    public ActivePlayerAttunementRecipe deserialize(@Nonnull CompoundTag nbt) {
        return new ActivePlayerAttunementRecipe(this, nbt);
    }

    @Nullable
    private static ServerPlayer findEligiblePlayer(@Nonnull BlockEntityAttunementAltar altar) {
        ServerPlayer player = altar.getActiveConstellation() instanceof IMajorConstellation
                ? findClosest(altar, ServerPlayer.class) : null;
        return player != null && isEligiblePlayer(player, altar.getActiveConstellation()) ? player : null;
    }

    public static boolean isEligiblePlayer(@Nonnull ServerPlayer player, @Nullable IConstellation constellation) {
        if (!player.isAlive() || player instanceof FakePlayer || player.isShiftKeyDown()) return false;
        PlayerProgress progress = PlayerProgressHelper.getProgress(player);
        return progress != null && constellation instanceof IMajorConstellation
                && progress.getAttunedConstellation() == null
                && progress.isAtLeast(ProgressionTier.ATTUNEMENT)
                && progress.hasDiscovered(constellation.getRegistryName());
    }
}
