package betterbundle.mixin;

//? if >=26.4 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.injection.At;
//?}
import net.minecraft.client.KeyboardHandler;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerMixin {
    //? if >=26.4 {
    // Vanilla switches to keyboard navigation on Space and picks up the last clicked slot, which breaks Space + left-click.
    @ModifyExpressionValue(method = "keyPress", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/input/KeyEvent;isSelection()Z"))
    private boolean keepMouseInput(boolean selection, @Local(argsOnly = true) KeyEvent event) {
        Minecraft client = Minecraft.getInstance();
        return selection && (event.key() != InputConstants.KEY_SPACE || client.getLastInputType().isKeyboard()
                || !(client.gui.screen() instanceof AbstractContainerScreen<?>));
    }
    //?}
}
