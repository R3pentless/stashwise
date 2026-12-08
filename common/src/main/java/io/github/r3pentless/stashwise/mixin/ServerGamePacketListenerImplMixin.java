package io.github.r3pentless.stashwise.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.r3pentless.stashwise.config.StashwiseConfig;
import io.github.r3pentless.stashwise.server.Operations;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Crafting z pobliskich skrzyn. Jedyne miejsce, gdzie vanilla uklada recepture z ksiegi receptur,
 * nie ma zdarzenia w Fabric API ani w NeoForge, wiec owijamy samo wywolanie ukladania: tuz przed nim,
 * po wszystkich kontrolach vanilli (watek, menu, receptura odblokowana), dobieramy brakujace skladniki.
 * Tylko stol rzemieslniczy (CraftingMenu) i zwykle receptury craftingu; inne menu sa nietkniete.
 */
@Mixin(value = ServerGamePacketListenerImpl.class, priority = 1500)
public abstract class ServerGamePacketListenerImplMixin {

    @Shadow
    public ServerPlayer player;

    @WrapOperation(
            method = "handlePlaceRecipe",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/RecipeBookMenu;handlePlacement(ZZLnet/minecraft/world/item/crafting/RecipeHolder;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/player/Inventory;)Lnet/minecraft/world/inventory/RecipeBookMenu$PostPlaceAction;")
    )
    private RecipeBookMenu.PostPlaceAction stashwise$pullFromChests(RecipeBookMenu menu, boolean useMaxItems, boolean allowDropping,
                                                                    RecipeHolder<?> recipe, ServerLevel level, Inventory inventory,
                                                                    Operation<RecipeBookMenu.PostPlaceAction> original) {
        if (menu instanceof CraftingMenu
                && recipe.value() instanceof CraftingRecipe
                && StashwiseConfig.get().enableCraftFromChests
                && Operations.CRAFT_FROM_CHESTS.contains(this.player.getUUID())) {
            Operations.pullIngredients(this.player, recipe, useMaxItems);
        }
        return original.call(menu, useMaxItems, allowDropping, recipe, level, inventory);
    }
}
