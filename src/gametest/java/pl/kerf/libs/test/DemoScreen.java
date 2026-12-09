package pl.kerf.libs.test;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import pl.kerf.libs.gui.ContextMenu;
import pl.kerf.libs.gui.Grid;
import pl.kerf.libs.gui.Insets;
import pl.kerf.libs.gui.Label;
import pl.kerf.libs.gui.Leaf;
import pl.kerf.libs.gui.Node;
import pl.kerf.libs.gui.Panel;
import pl.kerf.libs.gui.Stack;
import pl.kerf.libs.gui.Surface;
import pl.kerf.libs.theme.Draw;
import pl.kerf.libs.theme.EmptyState;
import pl.kerf.libs.theme.FlatButton;
import pl.kerf.libs.theme.Theme;
import pl.kerf.libs.theme.Widgets;

/** Ekran demo: okno z tytułem, akapitem, siatką kart, kontrolkami, pustą listą, przyciskami i menu kontekstowym. */
public class DemoScreen extends Screen {
	private Node root;
	private ContextMenu menu;

	public DemoScreen() {
		super(Component.literal("Kerf Libs"));
	}

	@Override
	protected void init() {
		int w = Math.max(0, Math.min(this.width - 12, 320));
		List<Node> cards = new ArrayList<>();
		Draw.Icon[] icons = {Draw.Icon.HUD, Draw.Icon.COMBAT, Draw.Icon.VISUALS, Draw.Icon.ITEMS, Draw.Icon.MISC, Draw.Icon.GEAR};
		for (int i = 0; i < icons.length; i++) {
			Draw.Icon icon = icons[i];
			String name = "Karta " + (i + 1);
			Surface face = (context, box) -> {
				Draw.icon(context, icon, box.x() + 6, box.y() + (box.h() - 9) / 2, Theme.ACCENT);
				Draw.text(context, this.font, name, box.x() + 20, box.y() + (box.h() - 8) / 2, Theme.TEXT_2);
			};
			cards.add(Panel.of(Surface.CARD.and(Surface.accentBar(2)).and(face), Leaf.spacer().h(20)));
		}

		Surface controls = (context, box) -> {
			int half = box.w() / 2 - 4;
			Widgets.slider(context, box.x(), box.y() + 4, half, 0.65F, Theme.ACCENT);
			Draw.toggle(context, box.x() + half + 8, box.y(), 1.0F);
			Draw.toggle(context, box.x() + half + 40, box.y(), 0.0F);
			Widgets.field(context, box.x(), box.y() + 16, half, 16, true, true);
			Widgets.field(context, box.x() + half + 8, box.y() + 16, box.w() - half - 8, 16, false, false, true);
		};
		Surface empty = (context, box) -> EmptyState.render(context, this.font, box.x(), box.y(), box.w(), box.h(), Draw.Icon.SEARCH, "Pusta lista", "Tu pojawią się wpisy");

		FlatButton ok = FlatButton.builder(Component.literal("Zapisz"), b -> this.onClose()).dimensions(0, 0, 10, 20).style(FlatButton.Style.PRIMARY).build();
		FlatButton cancel = FlatButton.builder(Component.literal("Anuluj"), b -> this.onClose()).dimensions(0, 0, 10, 20).style(FlatButton.Style.SECONDARY).build();
		this.addRenderableWidget(ok);
		this.addRenderableWidget(cancel);

		this.root = Panel.of(Surface.WINDOW, Stack.column(6,
			Label.line(this.font, "Kerf Libs: demo", Theme.TEXT),
			Label.paragraph(this.font, "Układ w stylu flexboxa, motywy, animacje i gotowe kontrolki. Polskie znaki: zażółć gęślą jaźń.", Theme.TEXT_3).h(Node.CONTENT),
			Grid.of(3, 4, cards.toArray(new Node[0])),
			Panel.of(controls, Leaf.spacer().h(32)),
			Panel.of(Surface.INSET.and(empty), Leaf.spacer().h(EmptyState.height(this.font, "Tu pojawią się wpisy", w - 20))),
			Stack.row(6, Leaf.widget(cancel).h(20), Leaf.widget(ok).h(20))
		)).padding(Insets.all(10));
		int h = Math.max(0, Math.min(this.root.heightFor(w), this.height - 8));
		int x = (this.width - w) / 2;
		int y = (this.height - h) / 2;
		this.root.layout(x, y, w, h);
		this.menu = ContextMenu.open(this.font, x + w - 80, y + 96, this.width, this.height,
			List.of(ContextMenu.Entry.of("Przywróć", () -> { }), ContextMenu.Entry.of("Kopiuj", () -> { }), new ContextMenu.Entry("Wklej", () -> { }, false)));
	}

	@Override
	//? if <26.1.2 {
	public void render(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
		this.root.render(context);
		super.render(context, mouseX, mouseY, deltaTicks);
	//?} else if <26.4 {
	/*public void extractRenderState(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
		this.root.render(context);
		super.extractRenderState(context, mouseX, mouseY, deltaTicks);
	*///?} else {
	/*public void extractRenderState(GuiGraphics context) {
		int mouseX = context.mouseX(), mouseY = context.mouseY();
		this.root.render(context);
		super.extractRenderState(context);
	*///?}
		this.menu.render(context, this.font, mouseX, mouseY);
	}
}
