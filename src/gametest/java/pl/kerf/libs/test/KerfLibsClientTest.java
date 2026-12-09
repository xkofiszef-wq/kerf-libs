package pl.kerf.libs.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import pl.kerf.libs.gui.Align;
import pl.kerf.libs.gui.Animation;
import pl.kerf.libs.gui.ContextMenu;
import pl.kerf.libs.gui.Easing;
import pl.kerf.libs.gui.Entrance;
import pl.kerf.libs.gui.Flow;
import pl.kerf.libs.gui.Grid;
import pl.kerf.libs.gui.Hovers;
import pl.kerf.libs.gui.Insets;
import pl.kerf.libs.gui.Intro;
import pl.kerf.libs.gui.Label;
import pl.kerf.libs.gui.Leaf;
import pl.kerf.libs.gui.Node;
import pl.kerf.libs.gui.Panel;
import pl.kerf.libs.gui.ScalePreview;
import pl.kerf.libs.gui.Selection;
import pl.kerf.libs.gui.Stack;
import pl.kerf.libs.gui.Surface;
import pl.kerf.libs.gui.Wrap;
import pl.kerf.libs.theme.Theme;

/**
 * Testy Kerf Libs w prawdziwej grze: układ nigdy nie daje ujemnych pudełek, tekst mieści się w swoim miejscu, krzywe i
 * animacje kończą się tam, gdzie trzeba, a ekran demo z każdym tłem i kontrolką rysuje się bez błędu przy skali GUI 2, 4 i 6.
 */
public class KerfLibsClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		Intro.enabled = false;
		context.runOnClient(client -> libChecks());
		for (int theme : new int[] {0, 9}) {
			context.runOnClient(client -> Theme.apply(theme, null));
			for (int scale : new int[] {2, 4, 6}) {
				context.runOnClient(client -> {
					client.options.guiScale().set(scale);
					//? if <26.1.2 {
					client.resizeDisplay();
					//?} else {
					/*client.resizeGui();
					*///?}
				});
				context.setScreen(DemoScreen::new);
				context.waitTicks(3);
				context.takeScreenshot("demo_theme" + theme + "_s" + scale);
			}
		}

		// Animacja otwarcia okna (Intro) musi dać się włączyć i nie psuć ekranu.
		Intro.enabled = true;
		context.setScreen(DemoScreen::new);
		context.waitTicks(10);
		context.takeScreenshot("demo_intro");
		Intro.enabled = false;
		// Test musi skończyć się na ekranie tytułowym.
		context.setScreen(net.minecraft.client.gui.screens.TitleScreen::new);
	}

	private static void check(boolean ok, String message) {
		if (!ok) {
			throw new AssertionError("kerf_libs: " + message);
		}
	}

	private static void libChecks() {
		var rnd = new java.util.Random(7);
		// Selection: klik, Shift+klik, usuwanie głównego.
		var sel = new Selection<String>();
		sel.click("a");
		sel.shiftClick("b");
		sel.shiftClick("c");
		check(sel.size() == 3 && "c".equals(sel.primary()), "Selection shift add");
		sel.click("a");
		check(sel.size() == 3 && "a".equals(sel.primary()), "Selection click on member keeps the group");
		sel.shiftClick("a");
		check(sel.size() == 2 && !sel.has("a") && sel.primary() != null, "Selection shift remove primary");
		sel.click("z");
		check(sel.size() == 1 && "z".equals(sel.primary()), "Selection click on outsider replaces the group");
		sel.click(null);
		check(sel.size() == 0 && sel.primary() == null, "Selection click on empty clears");
		check(ScalePreview.guiSize(854, 4) == 214 && ScalePreview.guiSize(1920, 6) == 320, "guiSize rounds up like Minecraft");
		var font = net.minecraft.client.Minecraft.getInstance().font;
		newLibChecks(rnd);
		animationChecks();
		for (int i = 0; i < 2000; i++) {
			int total = rnd.nextInt(300) - 20;
			int[] sizes = new int[1 + rnd.nextInt(6)];
			for (int k = 0; k < sizes.length; k++) {
				sizes[k] = rnd.nextInt(4) == 0 ? Flow.FILL : rnd.nextInt(120) - 10;
			}

			for (var rect : Flow.row(0, 0, total, total, rnd.nextInt(8), sizes)) {
				check(rect.w() >= 0 && rect.h() >= 0, "Flow.row negative size " + rect);
			}

			for (var rect : Flow.column(0, 0, total, total, rnd.nextInt(8), sizes)) {
				check(rect.w() >= 0 && rect.h() >= 0, "Flow.column negative size " + rect);
			}

			var line = Label.line(font, "Dłuższa wiadomość numer " + i + " z polskimi znakami żółć", 0xFFFFFFFF);
			var para = Label.paragraph(font, "Dłuższa wiadomość numer " + i + ", która musi się zawinąć w kilku liniach", 0xFFFFFFFF);
			var tree = Stack.column(rnd.nextInt(5), line, para.h(rnd.nextInt(60))).padding(Insets.all(rnd.nextInt(12)));
			tree.layout(rnd.nextInt(50), rnd.nextInt(50), rnd.nextInt(300) - 10, rnd.nextInt(200) - 10);
			check(line.box().w() >= 0 && line.box().h() >= 0 && para.box().w() >= 0 && para.box().h() >= 0, "Stack negative box");
			check(line.fits(), "line label outside its box, box " + line.box());
			// Węższe niż jeden znak się nie zawinie: wtedy chroni dopiero scissor w renderze.
			check(para.box().w() < 12 || para.fits(), "paragraph label outside its box, box " + para.box());
		}
	}

	private static void animationChecks() {
		boolean was = Intro.enabled;
		Intro.enabled = true;
		var entrance = new Entrance(30, 200, 10);
		long t0 = System.nanoTime();
		check(entrance.at(0, t0 - 1_000_000_000L) == 0.0F || entrance.at(0, t0) < 0.2F, "Entrance: row 0 starts hidden");
		check(entrance.at(3, t0 + 150_000_000L) < entrance.at(0, t0 + 150_000_000L), "Entrance: later rows lag behind");
		check(entrance.at(50, t0 + 2_000_000_000L) == 1.0F, "Entrance: rows past the cascade limit settle too");
		Intro.enabled = false;
		check(entrance.at(5, t0) == 1.0F && entrance.offset(5, 10) == 0, "Entrance: off when Intro is disabled");
		Intro.enabled = was;

		var hovers = new Hovers<String>(18.0F);
		check(hovers.get("a", false) == 0.0F, "Hovers: untouched key is 0");
		float first = hovers.get("a", true);
		check(first >= 0.0F && first <= 1.0F, "Hovers: value in 0..1");
	}

	private static void newLibChecks(java.util.Random rnd) {
		var fill = Flow.FILL;
		var weighted = Flow.row(0, 0, 300, 10, 0, new int[] {fill, fill}, new int[2], new int[] {1, 2});
		check(weighted[0].w() == 100 && weighted[1].w() == 200, "Flow weights 1:2 gave " + weighted[0].w() + "/" + weighted[1].w());
		var even = Flow.row(0, 0, 101, 10, 0, fill, fill);
		check(even[0].w() == 50 && even[1].w() == 51, "Flow equal fill remainder goes to the last one");

		var a = Leaf.spacer().w(20).h(10);
		Stack.row(0, a).justify(Align.END).align(Align.CENTER).layout(0, 0, 100, 20);
		check(a.box().x() == 80 && a.box().y() == 5, "Stack justify END / align CENTER gave " + a.box());
		var b = Leaf.spacer().w(20).h(10);
		Stack.row(0, b).justify(Align.CENTER).layout(0, 0, 100, 20);
		check(b.box().x() == 40 && b.box().y() == 0, "Stack justify CENTER gave " + b.box());
		var c = Leaf.spacer().h(10);
		var d = Leaf.spacer().h(10).grow(3);
		Stack.row(0, c, d).justify(Align.END).layout(0, 0, 100, 10);
		check(c.box().x() == 0 && c.box().w() == 25 && d.box().w() == 75, "Stack grow 1:3 with justify (fills take everything) gave " + c.box() + " " + d.box());

		var cells = new Node[7];
		for (int k = 0; k < cells.length; k++) {
			cells[k] = Leaf.spacer().h(12);
		}

		var grid = Grid.of(3, 5, cells);
		check(grid.heightFor(100) == 3 * 12 + 2 * 5, "Grid height " + grid.heightFor(100));
		grid.layout(0, 0, 100, 100);
		check(cells[4].box().x() == 35 && cells[4].box().y() == 17 && cells[4].box().w() == 30, "Grid cell 4 at " + cells[4].box());

		var chips = new Node[5];
		for (int k = 0; k < chips.length; k++) {
			chips[k] = Leaf.spacer().w(30).h(10);
		}

		var wrap = Wrap.of(5, chips);
		check(wrap.heightFor(100) == 25, "Wrap height " + wrap.heightFor(100));
		wrap.layout(0, 0, 100, 25);
		check(chips[2].box().x() == 70 && chips[2].box().y() == 0 && chips[3].box().x() == 0 && chips[3].box().y() == 15, "Wrap lines " + chips[2].box() + " " + chips[3].box());
		var centered = Wrap.of(5, chips).justify(Align.CENTER);
		centered.layout(0, 0, 100, 25);
		check(chips[3].box().x() == 17, "Wrap CENTER last line " + chips[3].box());

		var inner = Leaf.spacer().h(10);
		var panel = Panel.of(Surface.NONE, inner).padding(Insets.all(6));
		check(panel.heightFor(80) == 22, "Panel height " + panel.heightFor(80));
		panel.layout(10, 10, 80, 22);
		check(inner.box().x() == 16 && inner.box().y() == 16 && inner.box().w() == 68 && inner.box().h() == 10, "Panel child " + inner.box());

		// Losowe drzewa z nowymi kontenerami: nigdy ujemne pudełka, Wrap nie wychodzi poza szerokość.
		for (int i = 0; i < 500; i++) {
			var kids = new Node[1 + rnd.nextInt(9)];
			for (int k = 0; k < kids.length; k++) {
				kids[k] = Leaf.spacer().w(rnd.nextInt(3) == 0 ? Node.FILL : rnd.nextInt(80)).h(rnd.nextInt(30)).grow(1 + rnd.nextInt(3));
			}

			int w = rnd.nextInt(200) - 10;
			Node tree = switch (i % 3) {
				case 0 -> Grid.of(1 + rnd.nextInt(4), rnd.nextInt(6), kids);
				case 1 -> Wrap.of(rnd.nextInt(6), kids).justify(Align.values()[rnd.nextInt(3)]);
				default -> Stack.row(rnd.nextInt(6), kids).justify(Align.values()[rnd.nextInt(3)]).align(Align.values()[rnd.nextInt(3)]);
			};
			tree.layout(0, 0, w, rnd.nextInt(120) - 10);
			for (var kid : kids) {
				check(kid.box().w() >= 0 && kid.box().h() >= 0, "negative box " + kid.box() + " in " + tree.describe());
				check(i % 3 != 1 || w <= 0 || kid.box().x() + kid.box().w() <= w, "Wrap child outside width " + w + ": " + kid.box());
			}
		}

		Easing[] curves = {Easing.LINEAR, Easing.SINE, Easing.OUT_QUAD,
			Easing.OUT_CUBIC, Easing.OUT_QUART, Easing.OUT_EXPO, Easing.IN_OUT_CUBIC,
			Easing.OUT_BACK, Easing.OUT_BOUNCE};
		for (var curve : curves) {
			check(Math.abs(curve.at(0.0F)) < 1.0E-4F && Math.abs(curve.at(1.0F) - 1.0F) < 1.0E-4F && Math.abs(curve.at(5.0F) - 1.0F) < 1.0E-4F, "Easing endpoints");
		}

		var anim = Animation.of(100, Easing.LINEAR).forwards();
		long t0 = 1_000_000_000L;
		check(anim.value(t0) == 0.0F, "Animation starts at 0");
		check(Math.abs(anim.value(t0 + 50_000_000L) - 0.5F) < 1.0E-3F, "Animation halfway after 50 ms");
		anim.backwards();
		check(Math.abs(anim.value(t0 + 75_000_000L) - 0.25F) < 1.0E-3F, "Animation reverses from where it is");
		check(anim.value(t0 + 10_000_000_000L) == 0.0F && !anim.running(), "Animation long pause clamps and ends at 0");
		var menuFont = net.minecraft.client.Minecraft.getInstance().font;
		var entries = java.util.List.of(ContextMenu.Entry.of("A", () -> { }), ContextMenu.Entry.of("B", () -> { }),
			new ContextMenu.Entry("C", () -> { }, false));
		var corner = ContextMenu.open(menuFont, 300, 200, 320, 240, entries);
		var cb = corner.box();
		check(cb.x() + cb.w() <= 320 && cb.y() + cb.h() <= 240 && cb.x() >= 0 && cb.y() >= 0, "ContextMenu outside the screen " + cb);
		check(corner.entryAt(cb.x() + 5, cb.y() + 3 + ContextMenu.ROW_H + 1) == 1 && corner.entryAt(cb.x() - 1, cb.y() + 5) == -1, "ContextMenu entryAt");
		var free = ContextMenu.open(menuFont, 10, 10, 320, 240, entries);
		check(free.box().x() == 10 && free.box().y() == 10, "ContextMenu opens at the cursor");
		check(Intro.scale(0.0F) == 0.94F && Intro.scale(1.0F) == 1.0F, "Intro scale range");
	}
}
