/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 *
 * All rights reserved.
 * The source code is available on github: https://github.com/HellFirePvP/AstralSorcery
 * For further details, see the License file there.
 ******************************************************************************/
package hellfirepvp.astralsorcery.client;

import hellfirepvp.astralsorcery.client.constellation.ConstellationRenderInfos;
import hellfirepvp.astralsorcery.client.effect.TimeStopEffects;
import hellfirepvp.astralsorcery.client.event.ClientRenderEventHandler;
import hellfirepvp.astralsorcery.client.event.EventHandlerClientMantleTick;
import hellfirepvp.astralsorcery.client.event.ItemHeldEffectRenderer;
import hellfirepvp.astralsorcery.client.event.effect.LightbeamRenderHelper;
import hellfirepvp.astralsorcery.client.gateway.GatewayUIHandler;
import hellfirepvp.astralsorcery.client.input.KeyBindingsAS;
import hellfirepvp.astralsorcery.client.lib.ShadersAS;
import hellfirepvp.astralsorcery.client.lib.TexturesAS;
import hellfirepvp.astralsorcery.client.model.builtin.ModelAttunementAltar;
import hellfirepvp.astralsorcery.client.model.builtin.ModelLens;
import hellfirepvp.astralsorcery.client.model.builtin.ModelLensColored;
import hellfirepvp.astralsorcery.client.model.builtin.ModelObservatory;
import hellfirepvp.astralsorcery.client.model.builtin.ModelRefractionTable;
import hellfirepvp.astralsorcery.client.model.builtin.ModelTelescope;
import hellfirepvp.astralsorcery.client.render.entity.RenderEntityCelestialCrystal;
import hellfirepvp.astralsorcery.client.render.entity.RenderEntityFlare;
import hellfirepvp.astralsorcery.client.render.entity.RenderEntityGrapplingHook;
import hellfirepvp.astralsorcery.client.render.entity.RenderEntityItemHighlighted;
import hellfirepvp.astralsorcery.client.render.entity.RenderEntityLiquidSpark;
import hellfirepvp.astralsorcery.client.render.entity.RenderEntityObservatoryHelper;
import hellfirepvp.astralsorcery.client.render.entity.RenderEntitySpectralTool;
import hellfirepvp.astralsorcery.client.render.entity.RenderEntityStarling;
import hellfirepvp.astralsorcery.client.render.overlay.OverlayAlignmentCharge;
import hellfirepvp.astralsorcery.client.render.overlay.OverlayItemEffects;
import hellfirepvp.astralsorcery.client.render.overlay.OverlayPerkExperience;
import hellfirepvp.astralsorcery.client.render.tile.RenderAltar;
import hellfirepvp.astralsorcery.client.render.tile.RenderAttunementAltar;
import hellfirepvp.astralsorcery.client.render.tile.RenderChalice;
import hellfirepvp.astralsorcery.client.render.tile.RenderCollectorCrystal;
import hellfirepvp.astralsorcery.client.render.tile.RenderInfuser;
import hellfirepvp.astralsorcery.client.render.tile.RenderLens;
import hellfirepvp.astralsorcery.client.render.tile.RenderObservatory;
import hellfirepvp.astralsorcery.client.render.tile.RenderRefractionTable;
import hellfirepvp.astralsorcery.client.render.tile.RenderRitualPedestal;
import hellfirepvp.astralsorcery.client.render.tile.RenderSpectralRelay;
import hellfirepvp.astralsorcery.client.render.tile.RenderTelescope;
import hellfirepvp.astralsorcery.client.render.tile.RenderTileFakedState;
import hellfirepvp.astralsorcery.client.render.tile.RenderWell;
import hellfirepvp.astralsorcery.client.resource.AssetLibrary;
import hellfirepvp.astralsorcery.client.screen.ScreenAltarAttunement;
import hellfirepvp.astralsorcery.client.screen.ScreenAltarConstellation;
import hellfirepvp.astralsorcery.client.screen.ScreenAltarDiscovery;
import hellfirepvp.astralsorcery.client.screen.ScreenAltarRadiance;
import hellfirepvp.astralsorcery.client.screen.ScreenObservatory;
import hellfirepvp.astralsorcery.client.screen.ScreenTome;
import hellfirepvp.astralsorcery.client.screen.journal.ScreenJournal;
import hellfirepvp.astralsorcery.client.screen.journal.ScreenJournalConstellationOverview;
import hellfirepvp.astralsorcery.client.screen.journal.ScreenJournalPerkTree;
import hellfirepvp.astralsorcery.client.screen.journal.ScreenJournalProgression;
import hellfirepvp.astralsorcery.client.screen.journal.bookmark.BookmarkProvider;
import hellfirepvp.astralsorcery.client.sky.AstralSkyRenderer;
import hellfirepvp.astralsorcery.client.structure.AreaOfInfluencePreview;
import hellfirepvp.astralsorcery.client.structure.StructurePreview;
import hellfirepvp.astralsorcery.common.CommonProxy;
import hellfirepvp.astralsorcery.common.block.tile.BlockPrism;
import hellfirepvp.astralsorcery.common.data.research.PlayerProgressManager;
import hellfirepvp.astralsorcery.common.data.research.ProgressionTier;
import hellfirepvp.astralsorcery.common.item.ItemInfusedGlass;
import hellfirepvp.astralsorcery.common.item.ItemResonator;
import hellfirepvp.astralsorcery.common.item.block.ItemBlockCrystalCluster;
import hellfirepvp.astralsorcery.common.lib.BlockEntityTypesAS;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.lib.EntityTypesAS;
import hellfirepvp.astralsorcery.common.lib.ItemsAS;
import hellfirepvp.astralsorcery.common.lib.MenuTypesAS;
import hellfirepvp.astralsorcery.common.perk.PerkCooldownHelper;
import hellfirepvp.astralsorcery.common.perk.PerkTree;
import hellfirepvp.astralsorcery.common.tile.BlockEntityPrism;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import javax.annotation.Nonnull;
import java.awt.Color;
import java.util.List;

/**
 * This class is part of the Astral Sorcery Mod
 * Class: ClientProxy
 * Created by HellFirePvP
 * Ported to 1.20.1 by Rob & Corwin
 *
 * Client-only proxy. All rendering registration, particle systems, keybinds,
 * screen registration, and client event handlers live here.
 *
 * IMPORTANT: Never reference client-only classes from CommonProxy.
 * DistExecutor keeps this class from loading on the server.
 */
@OnlyIn(Dist.CLIENT)
public class ClientProxy extends CommonProxy {

    @Override
    public void initialize() {
        super.initialize();
    }

    @Override
    public void attachLifecycle(@Nonnull IEventBus modBus) {
        super.attachLifecycle(modBus);

        // Block entity renderer registration (mod bus event)
        modBus.addListener(this::onRegisterRenderers);

        // Model layer definitions for BER java models
        modBus.addListener(this::onRegisterLayerDefinitions);

        // Player layer registration

        modBus.addListener(ShadersAS::register);

        // Keybind registration
        modBus.addListener(KeyBindingsAS::register);

        // HUD overlay registration
        modBus.addListener(this::onRegisterOverlays);

        // Client setup (menu screens, etc.)
        modBus.addListener(this::onClientSetup);

        // Block and item tint colors (constellation-dependent crystal coloring)
        modBus.addListener(ItemColorsAS::register);
        modBus.addListener(this::onRegisterBlockColors);

        // Texture reload listener — invalidates AssetLibrary on resource pack reload
        modBus.addListener(this::onRegisterReloadListeners);
    }

    @Override
    public void attachEventHandlers(@Nonnull IEventBus forgeBus) {
        super.attachEventHandlers(forgeBus);

        // Effect tick + render, world unload cleanup
        forgeBus.register(new ClientRenderEventHandler());
        PerkCooldownHelper.attachClientTickListeners(ClientRenderEventHandler.CLIENT_TICK_MANAGER::register);

        // Custom sky renderer (constellation overlay)
        forgeBus.register(new AstralSkyRenderer());

        // Client-side mantle effect ticks (VFX, highlighting)
        forgeBus.register(new EventHandlerClientMantleTick());

        // Starlight beam effects between network nodes
        forgeBus.register(new LightbeamRenderHelper());

        // World-space effects for held items implementing ItemHeldRender
        forgeBus.register(ItemHeldEffectRenderer.INSTANCE);

        // Structures shown by the resonating wand
        forgeBus.register(StructurePreview.INSTANCE);
        forgeBus.register(AreaOfInfluencePreview.INSTANCE);
        forgeBus.register(TimeStopEffects.INSTANCE);
        forgeBus.register(GatewayUIHandler.INSTANCE);

        // Attunement camera orbit effect
        forgeBus.register(hellfirepvp.astralsorcery.client.effect.AttunementCameraEffect.INSTANCE);
    }

    // =========================================================================
    // Mod bus event handlers
    // =========================================================================

    /**
     * Register block entity renderers.
     * Fired on the mod event bus during client setup.
     */
    private void onRegisterRenderers(@Nonnull EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(BlockEntityTypesAS.ALTAR.get(), RenderAltar::new);
        event.registerBlockEntityRenderer(BlockEntityTypesAS.ATTUNEMENT_ALTAR.get(), RenderAttunementAltar::new);
        event.registerBlockEntityRenderer(BlockEntityTypesAS.COLLECTOR_CRYSTAL.get(), RenderCollectorCrystal::new);
        event.registerBlockEntityRenderer(BlockEntityTypesAS.WELL.get(), RenderWell::new);
        event.registerBlockEntityRenderer(BlockEntityTypesAS.INFUSER.get(), RenderInfuser::new);
        event.registerBlockEntityRenderer(BlockEntityTypesAS.LENS.get(), RenderLens::new);
        event.registerBlockEntityRenderer(BlockEntityTypesAS.RITUAL_PEDESTAL.get(), RenderRitualPedestal::new);
        event.registerBlockEntityRenderer(BlockEntityTypesAS.CHALICE.get(), RenderChalice::new);
        event.registerBlockEntityRenderer(BlockEntityTypesAS.TELESCOPE.get(), RenderTelescope::new);
        event.registerBlockEntityRenderer(BlockEntityTypesAS.OBSERVATORY.get(), RenderObservatory::new);
        event.registerBlockEntityRenderer(BlockEntityTypesAS.TREE_BEACON_COMPONENT.get(), RenderTileFakedState::new);
        event.registerBlockEntityRenderer(BlockEntityTypesAS.SPECTRAL_RELAY.get(), RenderSpectralRelay::new);
        event.registerBlockEntityRenderer(BlockEntityTypesAS.REFRACTION_TABLE.get(), RenderRefractionTable::new);
        event.registerBlockEntityRenderer(BlockEntityTypesAS.TRANSLUCENT_BLOCK.get(), RenderTileFakedState::new);

        // Entity renderers
        event.registerEntityRenderer(EntityTypesAS.SPECTRAL_TOOL.get(), RenderEntitySpectralTool::new);
        event.registerEntityRenderer(EntityTypesAS.CELESTIAL_CRYSTAL.get(), RenderEntityCelestialCrystal::new);
        event.registerEntityRenderer(EntityTypesAS.OBSERVATORY_HELPER.get(), RenderEntityObservatoryHelper::new);
        event.registerEntityRenderer(EntityTypesAS.STARLING.get(), RenderEntityStarling::new);
        event.registerEntityRenderer(EntityTypesAS.SHOOTING_STAR.get(), NoopRenderer::new);
        event.registerEntityRenderer(EntityTypesAS.FLARE.get(), RenderEntityFlare::new);
        event.registerEntityRenderer(EntityTypesAS.ILLUMINATION_SPARK.get(), NoopRenderer::new);
        event.registerEntityRenderer(EntityTypesAS.NOCTURNAL_SPARK.get(), NoopRenderer::new);
        event.registerEntityRenderer(EntityTypesAS.LIQUID_SPARK.get(), RenderEntityLiquidSpark::new);
        event.registerEntityRenderer(EntityTypesAS.GRAPPLING_HOOK.get(), RenderEntityGrapplingHook::new);
        event.registerEntityRenderer(EntityTypesAS.ITEM_HIGHLIGHTED.get(), RenderEntityItemHighlighted::new);
        event.registerEntityRenderer(EntityTypesAS.ITEM_EXPLOSION_RESISTANT.get(), RenderEntityItemHighlighted::new);
        event.registerEntityRenderer(EntityTypesAS.ITEM_CRYSTAL.get(), RenderEntityItemHighlighted::new);
        event.registerEntityRenderer(EntityTypesAS.ITEM_DAZZLING_GEM.get(), RenderEntityItemHighlighted::new);
        event.registerEntityRenderer(EntityTypesAS.ITEM_STARMETAL_INGOT.get(), RenderEntityItemHighlighted::new);
    }

    /**
     * Register model layer definitions for BER Java models (attunement altar, observatory).
     */
    private void onRegisterLayerDefinitions(@Nonnull EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(ModelRefractionTable.LAYER, ModelRefractionTable::createLayerDefinition);
        event.registerLayerDefinition(ModelAttunementAltar.LAYER, ModelAttunementAltar::createLayerDefinition);
        event.registerLayerDefinition(ModelObservatory.LAYER, ModelObservatory::createLayerDefinition);
        event.registerLayerDefinition(ModelTelescope.LAYER, ModelTelescope::createLayerDefinition);
        event.registerLayerDefinition(ModelLens.LAYER, ModelLens::createLayerDefinition);
        event.registerLayerDefinition(ModelLensColored.LAYER, ModelLensColored::createLayerDefinition);
        event.registerLayerDefinition(hellfirepvp.astralsorcery.client.model.armor.ModelArmorMantle.LAYER,
                hellfirepvp.astralsorcery.client.model.armor.ModelArmorMantle::createBodyLayer);
    }

    private void onRegisterOverlays(@Nonnull RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("alignment_charge", OverlayAlignmentCharge.INSTANCE);
        event.registerAboveAll("perk_experience", OverlayPerkExperience.INSTANCE);
        event.registerAboveAll("item_effects", OverlayItemEffects.INSTANCE);
    }

    /**
     * Client setup: register menu screens, keybinds, etc.
     * Fired on the mod event bus after registry events.
     */
    private void onClientSetup(@Nonnull FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            TexturesAS.init();
            ConstellationRenderInfos.init();
            hellfirepvp.astralsorcery.client.registry.RegistrySprites.loadSprites();
            hellfirepvp.astralsorcery.client.util.word.RandomWordGenerator.init();

            // Journal bookmarks: progression (10), constellations (20), perks (30)
            ScreenJournal.addBookmark(new BookmarkProvider(
                    "screen.astralsorcery.tome.progression", 10,
                    ScreenJournalProgression::getJournalInstance,
                    () -> true));
            ScreenJournal.addBookmark(new BookmarkProvider(
                    "screen.astralsorcery.tome.constellations", 20,
                    ScreenJournalConstellationOverview::getConstellationScreen,
                    () -> PlayerProgressManager.getClientProgress().isAtLeast(ProgressionTier.DISCOVERY)));
            ScreenJournal.addBookmark(new BookmarkProvider(
                    "screen.astralsorcery.tome.perks", 30,
                    ScreenJournalPerkTree::new,
                    () -> PlayerProgressManager.getClientProgress().isAtLeast(ProgressionTier.ATTUNEMENT)));

            // Register menu screens — all 4 altar tiers
            MenuScreens.register(MenuTypesAS.ALTAR_DISCOVERY.get(), ScreenAltarDiscovery::new);
            MenuScreens.register(MenuTypesAS.ALTAR_ATTUNEMENT.get(), ScreenAltarAttunement::new);
            MenuScreens.register(MenuTypesAS.ALTAR_CONSTELLATION.get(), ScreenAltarConstellation::new);
            MenuScreens.register(MenuTypesAS.ALTAR_RADIANCE.get(), ScreenAltarRadiance::new);
            MenuScreens.register(MenuTypesAS.TOME.get(), ScreenTome::new);
            MenuScreens.register(MenuTypesAS.OBSERVATORY.get(), ScreenObservatory::new);

            // Resonator model override: selects starlight/liquid/structure model based on active upgrade
            ItemProperties.register(ItemsAS.RESONATOR.get(),
                    hellfirepvp.astralsorcery.AstralSorcery.key("upgrade"),
                    (stack, level, entity, seed) -> {
                        if (!(entity instanceof Player player)) return 0f;
                        return ItemResonator.getActiveUpgrade(player, stack).ordinal()
                                / (float) ItemResonator.ResonatorUpgrade.values().length;
                    });
            ItemProperties.register(ItemsAS.INFUSED_GLASS.get(), new ResourceLocation("engraved"),
                    (stack, level, entity, seed) -> ItemInfusedGlass.getEngraving(stack) != null ? 1F : 0F);
            for (ItemBlockCrystalCluster cluster : List.of(ItemsAS.CELESTIAL_CRYSTAL_CLUSTER_ITEM.get(),
                    ItemsAS.GEM_CRYSTAL_CLUSTER_ITEM.get())) {
                ItemProperties.register(cluster, new ResourceLocation("stage"),
                        (stack, level, entity, seed) -> cluster.getStageProgress(stack));
            }
        });
    }

    /**
     * Register item color providers for constellation-tinted crystal items.
     * Reads the attuned constellation from the item's NBT (set when the crystal was placed
     * or picked from a block entity via getCloneItemStack).
     */
    /** Tint the glass around a prism with the color of its inserted lens. */
    private void onRegisterBlockColors(@Nonnull RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tintIndex) -> {
            if (tintIndex == BlockPrism.LENS_TINT_INDEX && level != null && pos != null
                    && level.getBlockEntity(pos) instanceof BlockEntityPrism prism) {
                Color color = prism.getBeamColor();
                return color != null ? color.getRGB() : -1;
            }
            return -1;
        }, BlocksAS.PRISM.get());
    }

    private void onRegisterReloadListeners(@Nonnull RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(AssetLibrary.INSTANCE);
        // Perks keep their description, which another language changes
        event.registerReloadListener((ResourceManagerReloadListener) resourceManager ->
                PerkTree.PERK_TREE.getPerkPoints(LogicalSide.CLIENT)
                        .forEach(point -> point.getPerk().clearClientTextCaches()));
    }
}
