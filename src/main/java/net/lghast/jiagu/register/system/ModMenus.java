package net.lghast.jiagu.register.system;

import net.lghast.jiagu.JiaguReappear;
import net.lghast.jiagu.common.content.blockentity.*;
import net.lghast.jiagu.common.system.menu.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.annotation.Nullable;
import java.util.function.Supplier;

public class ModMenus {
    private static final Logger LOGGER = LogManager.getLogger();

    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, JiaguReappear.MOD_ID);

    public static final Supplier<MenuType<CharacterCrafterMenu>> CHARACTER_CRAFTER_MENU =
            MENUS.register("character_crafter_menu", () ->
                    IMenuTypeExtension.create((windowId, inv, data) ->
                            new CharacterCrafterMenu(windowId, inv)));

    public static final Supplier<MenuType<PrescriptionMenu>> PRESCRIPTION_MENU =
            MENUS.register("prescription_menu", () ->
                    IMenuTypeExtension.create((windowId, inv, data) ->
                            new PrescriptionMenu(windowId, inv, ItemStack.EMPTY)));

    public static final Supplier<MenuType<DictionaryMenu>> DICTIONARY_MENU =
            MENUS.register("dictionary_menu", () ->
                    IMenuTypeExtension.create((windowId, inv, data) ->
                            new DictionaryMenu(windowId)));

    public static final Supplier<MenuType<AutoDisassemblerMenu>> AUTO_DISASSEMBLER_MENU =
            MENUS.register("auto_disassembler_menu", () ->
                    IMenuTypeExtension.create((windowId, inv, data) -> {
                        BlockPos pos = data.readBlockPos();
                        AutoDisassemblerBlockEntity blockEntity = resolve(inv, pos, AutoDisassemblerBlockEntity.class);
                        if (blockEntity == null) {
                            blockEntity = new AutoDisassemblerBlockEntity(pos, Blocks.AIR.defaultBlockState());
                        }
                        return new AutoDisassemblerMenu(windowId, inv, blockEntity);
                    }));

    public static final Supplier<MenuType<CangjieMorpherMenu>> CANGJIE_MORPHER_MENU =
            MENUS.register("cangjie_morpher_menu", () ->
                    IMenuTypeExtension.create((windowId, inv, data) -> {
                        BlockPos pos = data.readBlockPos();
                        CangjieMorpherBlockEntity blockEntity = resolve(inv, pos, CangjieMorpherBlockEntity.class);
                        if (blockEntity == null) {
                            blockEntity = new CangjieMorpherBlockEntity(pos, Blocks.AIR.defaultBlockState());
                        }
                        return new CangjieMorpherMenu(windowId, inv, blockEntity);
                    }));

    public static final Supplier<MenuType<RubbingMachineMenu>> RUBBING_MACHINE_MENU =
            MENUS.register("rubbing_machine_menu", () ->
                    IMenuTypeExtension.create((windowId, inv, data) -> {
                        BlockPos pos = data.readBlockPos();
                        RubbingMachineBlockEntity blockEntity = resolve(inv, pos, RubbingMachineBlockEntity.class);
                        if (blockEntity == null) {
                            blockEntity = new RubbingMachineBlockEntity(pos, Blocks.AIR.defaultBlockState());
                        }
                        return new RubbingMachineMenu(windowId, inv, blockEntity);
                    }));

    public static final Supplier<MenuType<YaowangGourdMenu>> YAOWANG_GOURD_MENU =
            MENUS.register("yaowang_gourd_menu", () ->
                    IMenuTypeExtension.create((windowId, inv, data) -> {
                        BlockPos pos = data.readBlockPos();
                        YaowangGourdBlockEntity blockEntity = resolve(inv, pos, YaowangGourdBlockEntity.class);
                        if (blockEntity == null) {
                            blockEntity = new YaowangGourdBlockEntity(pos, Blocks.AIR.defaultBlockState());
                        }
                        return new YaowangGourdMenu(windowId, inv, blockEntity);
                    }));

    @Nullable
    private static <T extends BlockEntity> T resolve(Inventory inventory, BlockPos pos, Class<T> type) {
        BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
        if (!type.isInstance(blockEntity)) {
            LOGGER.warn("Missing block entity for menu at {}", pos);
            return null;
        }
        return type.cast(blockEntity);
    }

    public static void register(IEventBus eventBus){
        MENUS.register(eventBus);
    }
}
