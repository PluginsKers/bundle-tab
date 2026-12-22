package betterbundle.mixin;

import betterbundle.gui.BundleRecipeBookAccess;
import betterbundle.gui.BundleRecipeBookPage;
import betterbundle.util.TabMemory;
//? if >=26.4 {
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
//?} else {
/*import betterbundle.gui.BundleTabButton;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookTabButton;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.injection.Redirect;
*///?}
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeBookPage;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.inventory.Slot;
//? if >=26.4
import net.minecraft.world.item.crafting.ExtendedRecipeBookCategory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
//? if >=26.4
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

//? if <26.4
/*import java.util.ArrayList;*/
import java.util.List;
//? if >=26.4
import java.util.stream.Stream;

@Mixin(RecipeBookComponent.class)
public abstract class RecipeBookComponentMixin implements BundleRecipeBookAccess {
    @Shadow @Final protected RecipeBookMenu menu;
    @Shadow private EditBox searchBox;
    @Shadow protected CycleButton<Boolean> filterButton;
    @Shadow public abstract void setVisible(boolean visible);
    @Unique private BundleRecipeBookPage betterbundle$page;

    @Inject(method = "init", at = @At("TAIL"))
    private void openInitialInventoryPage(CallbackInfo ci) {
        if (menu instanceof InventoryMenu && betterbundle$page == null) setVisible(true);
    }

    @Inject(method = "hasClickedOutside", at = @At("HEAD"), cancellable = true)
    private void protectBookClicks(double mouseX, double mouseY, int left, int top, int width, int height, CallbackInfoReturnable<Boolean> cir) {
        var page = betterbundle$getPage();
        if (page != null && page.contains(mouseX, mouseY)) cir.setReturnValue(false);
    }

    @Inject(method = "extractGhostRecipe", at = @At("HEAD"), cancellable = true)
    private void suppressGhostRecipe(CallbackInfo ci) {
        if (betterbundle$getPage() != null) ci.cancel();
    }

    //? if >=26.4 {
    @Shadow @Final private RecipeBookPage recipeBookPage;
    @Shadow @Final private List<AbstractWidget> children;
    @Shadow @Final private List<RecipeBookComponent.TabInfo> tabInfos;
    @Shadow @Final private TabManager tabManager;
    @Shadow private TabNavigationBar tabBar;

    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true)
    private static List<RecipeBookComponent.TabInfo> addBundleTab(List<RecipeBookComponent.TabInfo> tabs) {
        return Stream.concat(Stream.of(BundleRecipeBookPage.TAB), tabs.stream()).toList();
    }

    @Inject(method = "hasSelectedRecipes", at = @At("HEAD"), cancellable = true)
    private void showBundleTab(ExtendedRecipeBookCategory category, CallbackInfoReturnable<Boolean> cir) {
        if (category == BundleRecipeBookPage.TAB.category()) cir.setReturnValue(true);
    }

    @Inject(method = "initVisuals", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/recipebook/RecipeBookComponent;selectMatchingRecipes()V"))
    private void addBundlePage(CallbackInfo ci) {
        if (betterbundle$page == null) betterbundle$page = new BundleRecipeBookPage(menu);
        var book = (AbstractWidget) (Object) this;
        betterbundle$page.init(book.getX(), book.getY(), searchBox);
        children.add(betterbundle$page);
    }

    @ModifyVariable(method = "updateTabs", at = @At("STORE"))
    private Tab restoreLastTab(Tab selected) {
        if (selected != null) return selected;
        return tabInfos.stream().filter(tab -> TabMemory.isLast(menu.getRecipeBookType(), tab.category())).findFirst().orElse(null);
    }

    @Inject(method = "updateCollections", at = @At("HEAD"))
    private void changePage(boolean resetPage, boolean isFiltering, CallbackInfo ci) {
        var tab = (RecipeBookComponent.TabInfo) tabManager.getCurrentTab();
        boolean bundles = tab == BundleRecipeBookPage.TAB;
        betterbundle$page.visible = bundles;
        recipeBookPage.visible = !bundles;
        filterButton.visible = !bundles;
        if (!resetPage) return;
        if (bundles) betterbundle$page.showBundles();
        // Vanilla attaches the tab bar after picking the opening tab, so only the player's choices are saved.
        if (children.contains(tabBar)) TabMemory.save(menu.getRecipeBookType(), tab.category());
    }

    @Override
    public BundleRecipeBookPage betterbundle$getPage() {
        return ((AbstractWidget) (Object) this).isVisible() && tabManager.getCurrentTab() == BundleRecipeBookPage.TAB
                ? betterbundle$page : null;
    }

    @Inject(method = "mouseClicked", at = @At("RETURN"))
    private void returnToBundles(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        var page = betterbundle$getPage();
        if (page != null && cir.getReturnValueZ() && tabBar.isMouseOver(event.x(), event.y())) page.showBundles();
    }

    @Inject(method = "getGhostSlotTooltip", at = @At("HEAD"), cancellable = true)
    private void suppressGhostTooltip(Slot slot, CallbackInfoReturnable<Tooltip> cir) {
        if (betterbundle$getPage() != null) cir.setReturnValue(null);
    }
    //?} else {
    /*@Shadow @Final private List<RecipeBookTabButton> tabButtons;
    @Shadow private RecipeBookTabButton selectedTab;
    @Shadow protected Minecraft minecraft;
    @Shadow private RecipeDisplayId lastRecipe;
    @Shadow private RecipeCollection lastRecipeCollection;
    @Shadow public abstract boolean isVisible();
    @Shadow private int getXOrigin() { throw new AssertionError(); }
    @Shadow private int getYOrigin() { throw new AssertionError(); }
    @Shadow private void onTabButtonPress(Button button) { throw new AssertionError(); }
    @Shadow private void replaceSelected(RecipeBookTabButton button) { throw new AssertionError(); }

    @Inject(method = "initVisuals", at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/gui/screens/recipebook/RecipeBookComponent;selectedTab:Lnet/minecraft/client/gui/screens/recipebook/RecipeBookTabButton;",
            opcode = Opcodes.GETFIELD, ordinal = 0))
    private void addBundleTab(CallbackInfo ci) {
        tabButtons.addFirst(new BundleTabButton(this::onTabButtonPress));
        if (betterbundle$page == null) betterbundle$page = new BundleRecipeBookPage(menu);
        betterbundle$page.init(getXOrigin(), getYOrigin(), searchBox);
    }

    @Inject(method = "initVisuals", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/recipebook/RecipeBookComponent;updateCollections(ZZ)V"))
    private void restoreLastTab(CallbackInfo ci) {
        tabButtons.stream().filter(tab -> tab.visible && TabMemory.isLast(menu.getRecipeBookType(), tab.getCategory()))
                .findFirst().ifPresent(this::replaceSelected);
    }

    @Inject(method = "initVisuals", at = @At("HEAD"))
    private void releaseOldSearch(CallbackInfo ci) {
        if (searchBox != null) searchBox.setFocused(false);
    }

    @Inject(method = "initVisuals", at = @At("TAIL"))
    private void updateFilterVisibility(CallbackInfo ci) {
        filterButton.visible = !(selectedTab instanceof BundleTabButton);
    }

    @Inject(method = "onTabButtonPress", at = @At("TAIL"))
    private void changePage(Button button, CallbackInfo ci) {
        TabMemory.save(menu.getRecipeBookType(), selectedTab.getCategory());
        filterButton.visible = !(selectedTab instanceof BundleTabButton);
        if (selectedTab instanceof BundleTabButton) {
            betterbundle$page.showBundles();
            lastRecipe = null;
            lastRecipeCollection = null;
        }
    }

    @Override
    public BundleRecipeBookPage betterbundle$getPage() {
        return isVisible() && selectedTab instanceof BundleTabButton ? betterbundle$page : null;
    }

    @Redirect(method = "extractRenderState", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/recipebook/RecipeBookPage;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIIF)V"))
    private void renderBundlePage(RecipeBookPage page, GuiGraphicsExtractor graphics, int x, int y, int mouseX, int mouseY, float partialTick) {
        var bundlePage = betterbundle$getPage();
        if (bundlePage != null) bundlePage.extractRenderState(graphics, mouseX, mouseY, partialTick);
        else page.extractRenderState(graphics, x, y, mouseX, mouseY, partialTick);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void clickBundlePage(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        var page = betterbundle$getPage();
        if (page != null && !minecraft.player.isSpectator() && page.mouseClicked(event, doubleClick)) {
            searchBox.setFocused(false);
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "extractTooltip", at = @At("HEAD"), cancellable = true)
    private void suppressRecipeTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY, Slot hovered, CallbackInfo ci) {
        if (betterbundle$getPage() != null) ci.cancel();
    }

    @Inject(method = "setVisible", at = @At("HEAD"))
    private void releaseSearch(boolean visible, CallbackInfo ci) {
        if (!visible && searchBox != null) searchBox.setFocused(false);
    }

    @Inject(method = "updateNarration", at = @At("HEAD"), cancellable = true)
    private void narrateBundlePage(NarrationElementOutput output, CallbackInfo ci) {
        var page = betterbundle$getPage();
        if (page == null) return;
        List<NarratableEntry> entries = new ArrayList<>(page.getNarratables());
        entries.add(searchBox);
        entries.addAll(tabButtons);
        var result = Screen.findNarratableWidget(entries, null);
        if (result != null) result.entry().updateNarration(output.nest());
        ci.cancel();
    }
    *///?}
}
