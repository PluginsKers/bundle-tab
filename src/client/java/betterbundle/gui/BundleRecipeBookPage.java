package betterbundle.gui;

import betterbundle.util.BundleContentsHelper;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractContainerWidget;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.narration.NarrationElementOutput;
//? if >=26.4 {
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.input.KeyEvent;
//?}
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
//? if >=26.4 {
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.ExtendedRecipeBookCategory;
//?}

import java.util.ArrayList;
import java.util.List;
//? if >=26.4
import java.util.Optional;

public final class BundleRecipeBookPage extends AbstractContainerWidget {
    //? if >=26.4 {
    public static final RecipeBookComponent.TabInfo TAB = new RecipeBookComponent.TabInfo(new ItemStack(Items.BUNDLE),
            Optional.empty(), new ExtendedRecipeBookCategory() {}, Component.translatable("better-bundle.tab"));
    //?}
    private static final int PAGE_SIZE = 20;
    private static final WidgetSprites BACK = new WidgetSprites(
            Identifier.withDefaultNamespace("recipe_book/page_backward"),
            Identifier.withDefaultNamespace("recipe_book/page_backward_highlighted"));
    private static final WidgetSprites NEXT = new WidgetSprites(
            Identifier.withDefaultNamespace("recipe_book/page_forward"),
            Identifier.withDefaultNamespace("recipe_book/page_forward_highlighted"));
    private static final Identifier RECIPE_SLOT = Identifier.withDefaultNamespace("recipe_book/slot_craftable");
    private static final Identifier BUNDLE_SLOT = Identifier.withDefaultNamespace("container/bundle/slot_background");
    private static final Identifier HIGHLIGHT = Identifier.withDefaultNamespace("container/bundle/slot_highlight_front");

    private final AbstractContainerMenu menu;
    private final List<ItemButton> buttons = new ArrayList<>();
    private final List<AbstractWidget> children = new ArrayList<>();
    private EditBox search;
    private ImageButton back;
    private ImageButton previous;
    private ImageButton next;
    private int selectedSlot = -1;
    private int page;
    private int pageCount = 1;
    private int entryCount;
    private String lastQuery = "";

    private record Entry(Slot bundle, int itemIndex, ItemStack stack) {}

    public BundleRecipeBookPage(AbstractContainerMenu menu) {
        //? if >=26.1 {
        super(0, 0, 147, 166, Component.empty(), defaultSettings(0));
        //?} else
        /*super(0, 0, 147, 166, Component.empty());*/
        this.menu = menu;
        for (int i = 0; i < PAGE_SIZE; i++) buttons.add(new ItemButton());
    }

    public void init(int x, int y, EditBox search) {
        setPosition(x, y);
        this.search = search;
        for (int i = 0; i < PAGE_SIZE; i++) buttons.get(i).setPosition(x + 11 + i % 5 * 25, y + 31 + i / 5 * 25);
        back = new ImageButton(x + 118, y + 12, 12, 17, BACK, button -> showBundles(), Component.translatable("better-bundle.back"));
        back.setTooltip(Tooltip.create(back.getMessage()));
        previous = new ImageButton(x + 38, y + 137, 12, 17, BACK, button -> { page--; refresh(); },
                Component.translatable("gui.recipebook.previous_page"));
        previous.setTooltip(Tooltip.create(previous.getMessage()));
        next = new ImageButton(x + 93, y + 137, 12, 17, NEXT, button -> { page++; refresh(); },
                Component.translatable("gui.recipebook.next_page"));
        next.setTooltip(Tooltip.create(next.getMessage()));
        children.clear();
        children.add(back);
        children.addAll(buttons);
        children.add(previous);
        children.add(next);
        refresh();
    }

    public Slot selectedBundle() {
        if (selectedSlot < 0) return null;
        Slot slot = menu.getSlot(selectedSlot);
        if (BundleContentsHelper.isBundle(slot.getItem())) return slot;
        showBundles();
        return null;
    }

    public void showBundles() {
        selectedSlot = -1;
        page = 0;
        search.setValue("");
    }

    private List<Entry> entries() {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.player.containerMenu != menu) return List.of();
        List<Entry> entries = new ArrayList<>();
        Slot selected = selectedBundle();
        if (selected == null) {
            for (Slot slot : BundleContentsHelper.bundleSlots(client.player)) entries.add(new Entry(slot, -1, slot.getItem().copy()));
        } else {
            var items = BundleContentsHelper.contents(selected.getItem()).itemCopies().toList();
            for (int i = 0; i < items.size(); i++) entries.add(new Entry(selected, i, items.get(i)));
        }
        return entries.stream().filter(entry -> BundleContentsHelper.matchesSearch(entry.stack(), search.getValue())).toList();
    }

    private void refresh() {
        List<Entry> entries = entries();
        if (!lastQuery.equals(search.getValue())) {
            page = 0;
            lastQuery = search.getValue();
        }
        entryCount = entries.size();
        pageCount = Math.max(1, (entryCount + PAGE_SIZE - 1) / PAGE_SIZE);
        page = Math.clamp(page, 0, pageCount - 1);
        for (int i = 0; i < PAGE_SIZE; i++) {
            ItemButton button = buttons.get(i);
            int index = page * PAGE_SIZE + i;
            button.entry = index < entryCount ? entries.get(index) : null;
            button.visible = button.entry != null;
            if (button.entry != null) button.setMessage(button.entry.stack().getHoverName());
        }
        back.visible = selectedSlot >= 0;
        previous.visible = page > 0;
        next.visible = page + 1 < pageCount;
    }

    public boolean contains(double mouseX, double mouseY) {
        return mouseX >= getX() && mouseX < getX() + width && mouseY >= getY() && mouseY < getY() + height;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        refresh();
        for (AbstractWidget child : children) {
            if (child.mouseClicked(event, doubleClick)) return true;
        }
        if (contains(event.x(), event.y()) && event.y() >= getY() + 31) {
            Slot selected = selectedBundle();
            if (selected != null && !menu.getCarried().isEmpty() && isPrimaryOrSecondary(event.button())) {
                BundlePanelInteraction.clickSlot(selected, event.button() == InputConstants.MOUSE_BUTTON_LEFT ? 0 : 1);
            }
            return true;
        }
        return false;
    }

    public boolean dropCarried(MouseButtonEvent event) {
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT || selectedBundle() != null || menu.getCarried().isEmpty()
                || !contains(event.x(), event.y()) || event.y() < getY() + 31) return false;
        refresh();
        for (ItemButton button : buttons) {
            if (button.visible && button.isMouseOver(event.x(), event.y())) {
                BundlePanelInteraction.clickSlot(button.entry.bundle(), 0);
                return true;
            }
        }
        if (pageCount > 1 && event.y() >= getY() + 131) return false;
        entries().stream().map(Entry::bundle)
                .filter(slot -> BundleContentsHelper.canFitItem(slot.getItem(), menu.getCarried()))
                .findFirst().ifPresent(slot -> BundlePanelInteraction.clickSlot(slot, 0));
        return true;
    }

    //? if >=26.4 {
    @Override
    public boolean keyPressed(KeyEvent event) {
        // Space also belongs to Space + left-click, so it only presses buttons during keyboard navigation.
        return Minecraft.getInstance().getLastInputType().isKeyboard() && super.keyPressed(event);
    }
    //?}

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
        refresh();
        for (AbstractWidget child : children) {
            //? if >=26.4 {
            child.extractRenderState(graphics);
            //?} else
            /*child.extractRenderState(graphics, mouseX, mouseY, partialTick);*/
        }
        var font = Minecraft.getInstance().font;
        if (entryCount == 0 && !search.getValue().isEmpty()) {
            graphics.textWithWordWrap(font, Component.translatable("better-bundle.no_results"), getX() + 15, getY() + 55, 117, 0xFFFFFFFF);
        }
        if (pageCount == 1) return;
        Component footer = Component.translatable("gui.recipebook.page", page + 1, pageCount);
        String label = font.plainSubstrByWidth(footer.getString(), 125);
        graphics.centeredText(font, label, getX() + 73, getY() + 141, 0xFFFFFFFF);
    }

    @Override
    public List<AbstractWidget> children() {
        return children;
    }

    @Override
    public List<AbstractWidget> getNarratables() {
        return children.stream().filter(AbstractWidget::isActive).toList();
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {}

    @Override
    protected int contentHeight() {
        return height;
    }

    //? if <26.1 {
    /*@Override
    protected double scrollRate() {
        return 0;
    }
    *///?}

    private static boolean isPrimaryOrSecondary(int button) {
        return button == InputConstants.MOUSE_BUTTON_LEFT || button == InputConstants.MOUSE_BUTTON_RIGHT;
    }

    private final class ItemButton extends AbstractWidget {
        private Entry entry;

        private ItemButton() {
            super(0, 0, 25, 25, Component.empty());
        }

        @Override
        protected boolean isValidClickButton(MouseButtonInfo button) {
            return isPrimaryOrSecondary(button.button());
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean doubleClick) {
            activate(event.button() == InputConstants.MOUSE_BUTTON_LEFT, event.hasShiftDown());
        }

        //? if >=26.4 {
        @Override
        public boolean keyPressed(KeyEvent event) {
            if (!isActive() || !event.isSelection() || event.repeat()) return false;
            playDownSound(Minecraft.getInstance().getSoundManager());
            activate(!event.hasControlDown(), event.hasShiftDown());
            return true;
        }
        //?}

        private void activate(boolean primary, boolean quickMove) {
            if (!menu.getCarried().isEmpty()) {
                BundlePanelInteraction.clickSlot(entry.bundle(), primary ? 0 : 1);
            } else if (entry.itemIndex() >= 0) {
                BundlePanelInteraction.takeItem(entry.bundle(), entry.itemIndex(), quickMove);
            } else if (primary) {
                selectedSlot = entry.bundle().index;
                page = 0;
                search.setValue("");
            } else {
                BundlePanelInteraction.clickSlot(entry.bundle(), 1);
            }
            refresh();
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
            boolean bundleList = entry.itemIndex() < 0;
            graphics.blitSprite(GuiPipeline.TEXTURED, bundleList ? RECIPE_SLOT : BUNDLE_SLOT,
                    getX(), getY(), bundleList ? 25 : 24, bundleList ? 25 : 24);
            graphics.item(entry.stack(), getX() + 4, getY() + 4);
            graphics.itemDecorations(Minecraft.getInstance().font, entry.stack(), getX() + 4, getY() + 4);
            if (isHighlighted()) {
                graphics.blitSprite(GuiPipeline.TEXTURED, HIGHLIGHT, getX(), getY(), 24, 24);
                //? if >=26.4 {
                setTooltip(Tooltip.createForItem(Screen.getTooltipFromItem(Minecraft.getInstance(), entry.stack()), entry.stack()));
                //?} else
                /*graphics.setTooltipForNextFrame(Minecraft.getInstance().font, entry.stack(), mouseX, mouseY);*/
            }
            handleCursor(graphics);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
