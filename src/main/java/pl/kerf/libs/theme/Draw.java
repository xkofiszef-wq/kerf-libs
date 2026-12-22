package pl.kerf.libs.theme;

import pl.kerf.libs.KerfLibs;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
//? if <26.4 {
import net.minecraft.client.renderer.RenderPipelines;
//?} else {
/*import net.minecraft.client.renderer.pipeline.RenderPipelines;
*///?}
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fStack;

/**
 * Prymitywy rysowania interfejsu: zaokrąglone prostokąty, obramowania, cienie i ikony.
 * Zaokrąglone kształty: kilka wypełnień plus 4 rogi z gotowej tekstury wygładzonego koła, więc tanie nawet przy wielu kartach.
 */
public final class Draw {
	private Draw() {
	}

	/**
	 * Prostokąt z zaokrąglonymi rogami (styl z projektu w Figmie: przyciski i pola mają 4 px). Promienie 1-2 są
	 * pomijane, bo w pikselach GUI i tak nie dają widocznego łuku. Panele i kafelki mają 0, więc zostają kwadratowe.
	 */
	public static void round(GuiGraphics context, int x, int y, int w, int h, int r, int color) {
		roundExact(context, x, y, w, h, r < 3 ? 0 : r, color);
	}

	/**
	 * Półprzezroczyste kwadraty na tle okna (w jego prostokącie, pod treścią): stały wzór liczony z hasha komórki siatki, więc nic nie miga, nie trzeba nic
	 * zapamiętywać i pasuje do każdego rozmiaru ekranu. Co czwarta komórka ma kwadrat, część pełna, część sam obrys.
	 */
	public static void backdrop(GuiGraphics context, int rx, int ry, int w, int h, int color) {
		final int cell = 56;
		context.enableScissor(rx + 1, ry + 1, rx + w - 1, ry + h - 1);
		for (int cy = 0; cy * cell < h; cy++) {
			for (int cx = 0; cx * cell < w; cx++) {
				int hash = cx * 73856093 ^ cy * 19349663;
				hash ^= hash >>> 13;
				hash *= 0x5BD1E995;
				hash ^= hash >>> 15;
				if ((hash & 3) != 0) {
					continue;
				}

				int size = 14 + (hash >>> 4 & 15);
				int x = rx + cx * cell + (hash >>> 8 & 0xFF) % (cell - size);
				int y = ry + cy * cell + (hash >>> 16 & 0xFF) % (cell - size);
				// Lekko przewrócone: kąt 4-32 stopni w lewo albo w prawo.
				int tilt = 4 * ((hash >>> 25 & 7) + 1);
				float angle = (float) Math.toRadians((hash >>> 28 & 1) == 0 ? -tilt : tilt);
				context.pose().pushMatrix();
				context.pose().translate(x + size / 2.0F, y + size / 2.0F);
				context.pose().rotate(angle);
				int half = size / 2;
				if ((hash >>> 24 & 1) == 0) {
					context.fill(-half, -half, half, half, Theme.alpha(color, 0x12));
				} else {
					int edge = Theme.alpha(color, 0x2A);
					context.fill(-half, -half, half, -half + 1, edge);
					context.fill(-half, half - 1, half, half, edge);
					context.fill(-half, -half + 1, -half + 1, half - 1, edge);
					context.fill(half - 1, -half + 1, half, half - 1, edge);
				}

				context.pose().popMatrix();
			}
		}

		context.disableScissor();
	}

	/** Jak {@link #round}, ale bez progu: zaokrągla też małe promienie (przyciski i przełącznik z projektu w Figmie). */
	public static void roundExact(GuiGraphics context, int x, int y, int w, int h, int r, int color) {
		if (w <= 0 || h <= 0) {
			return;
		}

		r = Math.min(r, Math.min(w, h) / 2);
		if (r <= 0) {
			context.fill(x, y, x + w, y + h, color);
			return;
		}

		int s = screenScale();
		Matrix3x2fStack matrices = context.pose();
		matrices.pushMatrix();
		matrices.scale(1.0F / s, 1.0F / s);
		shape(context, x * s, y * s, w * s, h * s, r * s, 0, color);
		matrices.popMatrix();
	}

	// --- slab look: corners cut at 45 degrees ---

	public static final int TL = 1;
	public static final int TR = 2;
	public static final int BR = 4;
	public static final int BL = 8;

	/** How many screen pixels one GUI pixel takes, for callers that draw in screen pixels (see {@link #cutPx}). */
	public static int pixels() {
		return screenScale();
	}

	/** Rectangle with the chosen corners cut at 45 degrees; {@code cut} in GUI pixels. */
	public static void cut(GuiGraphics context, int x, int y, int w, int h, int cut, int corners, int color) {
		int s = screenScale();
		Matrix3x2fStack matrices = context.pose();
		matrices.pushMatrix();
		matrices.scale(1.0F / s, 1.0F / s);
		cutPx(context, x * s, y * s, w * s, h * s, cut * s, corners, 0, color);
		matrices.popMatrix();
	}

	/** The same in screen pixels (matrix already scaled down by {@link #pixels}); ring > 0 draws only a border this thick. */
	public static void cutPx(GuiGraphics context, int x, int y, int w, int h, int cut, int corners, int ring, int color) {
		if (w <= 0 || h <= 0) {
			return;
		}

		int c = Math.min(cut, Math.min(w, h) / 2);
		int tl = (corners & TL) != 0 ? c : 0;
		int tr = (corners & TR) != 0 ? c : 0;
		int br = (corners & BR) != 0 ? c : 0;
		int bl = (corners & BL) != 0 ? c : 0;
		if (ring == 0) {
			context.fill(x + tl, y, x + w - tr, y + c, color);
			context.fill(x, y + c, x + w, y + h - c, color);
			context.fill(x + bl, y + h - c, x + w - br, y + h, color);
		} else {
			context.fill(x + tl, y, x + w - tr, y + ring, color);
			context.fill(x + bl, y + h - ring, x + w - br, y + h, color);
			context.fill(x, y + Math.max(tl, ring), x + ring, y + h - Math.max(bl, ring), color);
			context.fill(x + w - ring, y + Math.max(tr, ring), x + w, y + h - Math.max(br, ring), color);
		}

		corner(context, x, y, tl, TL, ring, color);
		corner(context, x + w - tr, y, tr, TR, ring, color);
		corner(context, x + w - br, y + h - br, br, BR, ring, color);
		corner(context, x, y + h - bl, bl, BL, ring, color);
	}

	/** Triangle that fills a size x size square except the named corner, in screen pixels. */
	public static void corner(GuiGraphics context, int x, int y, int size, int corner, int ring, int color) {
		if (size > 0) {
			context.blit(pl.kerf.libs.render.Pipelines.GUI_TEXTURED, cutMask(size, corner, ring), x, y, 0.0F, 0.0F, size, size, size, size, color);
		}
	}

	private static Identifier cutMask(int size, int corner, int ring) {
		return CIRCLES.computeIfAbsent(1 << 30 | corner << 24 | size << 8 | ring, key -> {
			Identifier id = Identifier.fromNamespaceAndPath(pl.kerf.libs.KerfLibs.MOD_ID, "cut_" + size + "_" + corner + "_" + ring);
			NativeImage image = new NativeImage(size, size, true);
			// The diagonal border is as thick as the straight one, so it covers ring * sqrt(2) pixels across.
			int band = ring == 0 ? 2 * size : Math.max(1, Math.round(ring * 1.4142F));
			for (int px = 0; px < size; px++) {
				for (int py = 0; py < size; py++) {
					int dx = corner == TR || corner == BR ? size - 1 - px : px;
					int dy = corner == BL || corner == BR ? size - 1 - py : py;
					int depth = dx + dy - (size - 1);
					int alpha = depth < 0 || depth > band ? 0 : depth == 0 || depth == band ? 128 : 255;
					image.setPixel(px, py, alpha << 24 | 0xFFFFFF);
				}
			}

			pl.kerf.libs.render.Textures.register(id, () -> "Kerf Libs " + id, image);
			return id;
		});
	}

	/** Raised control of the slab look (button, chosen segment): cut corners, lit top edge and a dark bottom side. */
	public static void raised(GuiGraphics context, int x, int y, int w, int h, int cut, int color) {
		int s = screenScale();
		Matrix3x2fStack matrices = context.pose();
		matrices.pushMatrix();
		matrices.scale(1.0F / s, 1.0F / s);
		raisedPx(context, x * s, y * s, w * s, h * s, cut * s, s, color);
		matrices.popMatrix();
	}

	private static void raisedPx(GuiGraphics context, int x, int y, int w, int h, int cut, int s, int color) {
		cutPx(context, x, y, w, h, cut, TL | BR, 0, color);
		if (Theme.depth) {
			int lit = Math.max(1, Math.round(0.8F * s));
			int side = Math.max(1, Math.round(1.8F * s));
			context.fill(x + cut, y, x + w, y + lit, Theme.LIFT);
			context.fill(x, y + h - side, x + w - cut, y + h, Theme.alpha(0xFF000000, Math.round(0x50 * (color >>> 24) / 255.0F)));
		}
	}

	/** Starts drawing an element that sinks under the cursor: shrinks it around its center by up to 2 px per side. Close with {@link #endPress}. */
	public static void beginPress(GuiGraphics context, int x, int y, int w, int h, float press) {
		Matrix3x2fStack matrices = context.pose();
		matrices.pushMatrix();
		if (press > 0.0F) {
			float scale = 1.0F - press * Math.min(0.12F, 4.0F / Math.max(w, h));
			matrices.translate(x + w / 2.0F, y + h / 2.0F);
			matrices.scale(scale, scale);
			matrices.translate(-x - w / 2.0F, -y - h / 2.0F);
		}
	}

	public static void endPress(GuiGraphics context) {
		context.pose().popMatrix();
	}

	/** Obramowanie o grubości 1 px (kwadratowe rogi, jak {@link #round}). */
	public static void outline(GuiGraphics context, int x, int y, int w, int h, int r, int color) {
		outlineExact(context, x, y, w, h, r < 3 ? 0 : r, color);
	}

	/** Jak {@link #outline}, ale bez progu promienia (para do {@link #roundExact}). */
	public static void outlineExact(GuiGraphics context, int x, int y, int w, int h, int r, int color) {
		r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
		if (r <= 0) {
			context.fill(x, y, x + w, y + 1, color);
			context.fill(x, y + h - 1, x + w, y + h, color);
			context.fill(x, y + 1, x + 1, y + h - 1, color);
			context.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
			return;
		}

		int s = screenScale();
		Matrix3x2fStack matrices = context.pose();
		matrices.pushMatrix();
		matrices.scale(1.0F / s, 1.0F / s);
		shape(context, x * s, y * s, w * s, h * s, r * s, s, color);
		matrices.popMatrix();
	}

	/** Ile pikseli ekranu ma jeden piksel GUI (skala GUI). */
	private static int screenScale() {
		// W powiększonym menu (KerfLibs.drawScale) piksel menu to więcej pikseli ekranu: kształty liczą się wtedy dokładniej.
		return Math.max(1, Math.round((float) Minecraft.getInstance().getWindow().getGuiScale() * pl.kerf.libs.KerfLibs.drawScale));
	}

	/**
	 * Zaokrąglony prostokąt w pikselach ekranu (macierz już przeskalowana): środek i boki to zwykłe wypełnienia,
	 * a cztery rogi to ćwiartki wygładzonego koła z tekstury, w kolorze kształtu. {@code ring} = 0: wypełniony,
	 * {@code ring} > 0: sama ramka tej grubości.
	 */
	private static void shape(GuiGraphics context, int x, int y, int w, int h, int r, int ring, int color) {
		if (Theme.slab) {
			// A circle becomes a diamond, everything else gets two cut corners; tiny radii stay square.
			int s = screenScale();
			boolean dot = w == h && 2 * r >= w;
			cutPx(context, x, y, w, h, dot ? r : r < 3 * s ? 0 : Math.min(r, 4 * s), dot ? TL | TR | BR | BL : TL | BR, ring, color);
			return;
		}

		if (ring == 0) {
			context.fill(x + r, y, x + w - r, y + h, color);
			context.fill(x, y + r, x + r, y + h - r, color);
			context.fill(x + w - r, y + r, x + w, y + h - r, color);
		} else {
			context.fill(x + r, y, x + w - r, y + ring, color);
			context.fill(x + r, y + h - ring, x + w - r, y + h, color);
			context.fill(x, y + r, x + ring, y + h - r, color);
			context.fill(x + w - ring, y + r, x + w, y + h - r, color);
		}

		Identifier circle = circle(r, ring);
		int size = 2 * r;
		context.blit(pl.kerf.libs.render.Pipelines.GUI_TEXTURED, circle, x, y, 0.0F, 0.0F, r, r, size, size, color);
		context.blit(pl.kerf.libs.render.Pipelines.GUI_TEXTURED, circle, x + w - r, y, r, 0.0F, r, r, size, size, color);
		context.blit(pl.kerf.libs.render.Pipelines.GUI_TEXTURED, circle, x, y + h - r, 0.0F, r, r, r, size, size, color);
		context.blit(pl.kerf.libs.render.Pipelines.GUI_TEXTURED, circle, x + w - r, y + h - r, r, r, r, r, size, size, color);
	}

	private static final Map<Integer, Identifier> CIRCLES = new HashMap<>();

	/** Białe koło (albo pierścień) o promieniu r pikseli, z krawędzią wygładzoną; tworzone raz na rozmiar. */
	private static Identifier circle(int r, int ring) {
		return CIRCLES.computeIfAbsent(r << 16 | ring, key -> {
			Identifier id = Identifier.fromNamespaceAndPath(pl.kerf.libs.KerfLibs.MOD_ID, "round_" + r + "_" + ring);
			NativeImage image = new NativeImage(2 * r, 2 * r, true);
			for (int px = 0; px < 2 * r; px++) {
				for (int py = 0; py < 2 * r; py++) {
					image.setPixel(px, py, coverage(r, ring, px, py) << 24 | 0xFFFFFF);
				}
			}

			pl.kerf.libs.render.Textures.register(id, () -> "Kerf Libs " + id, image);
			return id;
		});
	}

	/**
	 * Krycie (0-255) piksela koła o środku (r, r): ile z 16 punktów próbkowania 4x4 w pikselu leży w kole
	 * (a przy {@code ring} > 0 w pierścieniu o tej grubości). To daje gładką krawędź zamiast schodków.
	 */
	public static int coverage(int r, int ring, int px, int py) {
		int inside = 0;
		for (int a = 0; a < 4; a++) {
			for (int b = 0; b < 4; b++) {
				double dx = px + (a + 0.5) / 4.0 - r;
				double dy = py + (b + 0.5) / 4.0 - r;
				double d = Math.sqrt(dx * dx + dy * dy);
				if (d <= r && (ring == 0 || d >= r - ring)) {
					inside++;
				}
			}
		}

		return Math.round(inside * 255.0F / 16.0F);
	}

	/** Płaska karta: wypełnienie i cienka ramka. */
	public static void card(GuiGraphics context, int x, int y, int w, int h, int r, int fill, int border) {
		round(context, x, y, w, h, r, fill);
		outline(context, x, y, w, h, r, border);
	}

	/**
	 * Miękki cień wokół okna: same pierścienie na zewnątrz, bez wypełnienia, żeby nie przyciemniać
	 * półprzezroczystego szkła od spodu.
	 */
	public static void shadow(GuiGraphics context, int x, int y, int w, int h, int r, int size) {
		if (Theme.slab) {
			// Hard side below and to the left plus a soft tail, as if the slab stood on the panel under it.
			if (Theme.depth) {
				for (int i = 1; i <= size; i++) {
					cut(context, x - i, y + i, w, h, Math.min(Math.max(r, 0), 4), TL | BR, Theme.alpha(0xFF000000, Math.round(38.0F * (1.0F - (float) (i - 1) / size))));
				}
			}

			return;
		}

		for (int i = 1; i <= size; i++) {
			int alpha = Math.round(70.0F * (1.0F - (float) i / (size + 1)));
			// Pierścienie cienia idą za kształtem okna: przy zaokrąglonym rośnie też ich promień.
			outline(context, x - i, y - i + 1, w + 2 * i, h + 2 * i, r > 0 ? r + i : 0, alpha << 24);
		}
	}

	/**
	 * Przełącznik z Figmy (komponent "Przełącznik"): pigułka 20x10 z ramką 1 px, gałka 8x8, włączony w kolorze akcentu
	 * motywu. Gałka jeździ płynnie po pikselach ekranu, nie skacze co piksel GUI. {@code t} = 0 (wył.) .. 1 (wł.).
	 */
	public static void toggle(GuiGraphics context, int x, int y, float t) {
		int s = screenScale();
		Matrix3x2fStack matrices = context.pose();
		matrices.pushMatrix();
		matrices.scale(1.0F / s, 1.0F / s);
		int px = x * s;
		int py = y * s;
		int w = 20 * s;
		int h = 10 * s;
		int knob = 8 * s;
		if (Theme.slab) {
			t = Math.min(1.0F, Math.max(0.0F, t));
			raisedPx(context, px, py, w, h, 3 * s, s, Theme.mix(Theme.CTL, Theme.ACCENT, t));
			int side = 7 * s;
			int inset = Math.round(1.5F * s);
			int sx = px + inset + Math.round((w - side - 2 * inset) * t);
			cutPx(context, sx, py + inset, side, side, 2 * s, TL | BR, 0, Theme.mix(Theme.TEXT_3, 0xFFFFFFFF, t));
			if (Theme.depth) {
				context.fill(sx, py + inset + side - Math.max(1, Math.round(1.6F * s)), sx + side - 2 * s, py + inset + side, 0x40000000);
			}

			matrices.popMatrix();
			return;
		}

		shape(context, px, py, w, h, h / 2, 0, Theme.mix(0xFF1A1D26, Theme.alpha(Theme.ACCENT, 0xE6), t));
		shape(context, px, py, w, h, h / 2, s, Theme.mix(Theme.BORDER_STRONG, Theme.ACCENT, t));
		int kx = px + s + Math.round((w - knob - 2 * s) * Math.min(1.0F, Math.max(0.0F, t)));
		shape(context, kx, py + s, knob, knob, knob / 2, 0, Theme.mix(0xFF8C92A0, 0xFFF0F1F5, t));
		matrices.popMatrix();
	}

	/**
	 * Tekst dopasowany do szerokości przez zmniejszenie (do 65 procent), a nie ucięcie; dopiero poniżej tego rozmiaru jest skracany wielokropkiem.
	 * Dzięki temu opisy pod modułami i w modułach są czytelne przy każdej skali GUI.
	 */
	public static void textScaled(GuiGraphics context, Font font, String text, int x, int y, int maxWidth, int color) {
		String full = KerfLibs.t(text);
		int w = font.width(full);
		if (w <= maxWidth) {
			context.drawString(font, full, x, y, color, false);
			return;
		}

		float scale = Math.max(0.65F, (float) maxWidth / w);
		String shown = fit(font, text, Math.round(maxWidth / scale));
		context.pose().pushMatrix();
		context.pose().translate(x, y + (1.0F - scale) * 4.0F);
		context.pose().scale(scale, scale);
		context.drawString(font, shown, 0, 0, color, false);
		context.pose().popMatrix();
	}

	/** Tekst dopasowany do szerokości, z wielokropkiem. */
	public static String fit(Font font, String text, int width) {
		text = KerfLibs.t(text);
		if (font.width(text) <= width) {
			return text;
		}

		// Pudełko węższe niż samo "…": lepiej nic niż tekst wystający poza pudełko.
		if (width < font.width("…")) {
			return "";
		}

		return font.plainSubstrByWidth(text, Math.max(0, width - font.width("…"))).stripTrailing() + "…";
	}

	/** Tekst łamany na linie o danej szerokości (najwyżej maxLines, ostatnia skrócona wielokropkiem). */
	public static java.util.List<String> wrap(Font font, String text, int width, int maxLines) {
		java.util.List<String> lines = new java.util.ArrayList<>();
		StringBuilder line = new StringBuilder();
		for (String word : text.split(" ")) {
			String next = line.isEmpty() ? word : line + " " + word;
			if (font.width(next) <= width || line.isEmpty()) {
				line = new StringBuilder(next);
			} else {
				lines.add(line.toString());
				line = new StringBuilder(word);
			}
		}

		if (!line.isEmpty()) {
			lines.add(line.toString());
		}

		if (lines.size() > maxLines) {
			java.util.List<String> cut = new java.util.ArrayList<>(lines.subList(0, maxLines));
			cut.set(maxLines - 1, fit(font, cut.get(maxLines - 1) + " " + lines.get(maxLines), width));
			return cut;
		}

		return lines;
	}

	public static void text(GuiGraphics context, Font font, String text, int x, int y, int color) {
		context.drawString(font, KerfLibs.t(text), x, y, color, false);
	}

	public static void text(GuiGraphics context, Font font, Component text, int x, int y, int color) {
		context.drawString(font, text, x, y, color, false);
	}

	// --- ikony (rysowane z masek 9x9, w kolorze podanym przez wywołującego) ---

	private static final String[] ICON_ALL = {
		"###...###", "###...###", "##.....##", "....#....", "...###...", "....#....", "##.....##", "###...###", "###...###"
	};
	private static final String[] ICON_HUD = {
		"#########", "#.......#", "#.##....#", "#.##....#", "#.......#", "#....##.#", "#....##.#", "#.......#", "#########"
	};
	private static final String[] ICON_COMBAT = {
		".......##", "......###", ".....###.", "....###..", "##.###...", "#####....", ".###.....", ".####....", "#..##...."
	};
	private static final String[] ICON_VISUALS = {
		".........", "...###...", ".##...##.", "#..###..#", "#.#####.#", "#..###..#", ".##...##.", "...###...", "........."
	};
	private static final String[] ICON_ITEMS = {
		"...###...", ".##...##.", "#.......#", "##.....##", "#.##.##.#", "#...#...#", "#...#...#", ".##.#.##.", "...###..."
	};
	private static final String[] ICON_MISC = {
		"..#......", "#####....", "..#......", "......#..", "...######", "......#..", ".#.......", "######...", ".#......."
	};
	private static final String[] ICON_SEARCH = {
		".###.....", "#...#....", "#...#....", "#...#....", ".###.....", "....##...", ".....##..", "......##.", "........."
	};
	private static final String[] ICON_GEAR = {
		"...#.#...", ".#.###.#.", "..##.##..", "##.....##", ".#.....#.", "##.....##", "..##.##..", ".#.###.#.", "...#.#..."
	};
	private static final String[] ICON_CLOSE = {
		".........", ".#.....#.", "..#...#..", "...#.#...", "....#....", "...#.#...", "..#...#..", ".#.....#.", "........."
	};
	private static final String[] ICON_BACK = {
		".........", "...#.....", "..#......", ".#.......", "#########", ".#.......", "..#......", "...#.....", "........."
	};
	private static final String[] ICON_LAYOUT = {
		"####.####", "#..#.#..#", "####.####", ".........", "#########", "#.......#", "#########", ".........", "........."
	};

	private static final String[] ICON_EYE = {
		".........", ".........", "..#####..", ".#..#..#.", "#..###..#", ".#..#..#.", "..#####..", ".........", "........."
	};
	private static final String[] ICON_EYE_OFF = {
		"........#", ".......#.", "..####...", ".#..##.#.", "#..###..#", ".#.##..#.", "..#####..", ".#.......", "#........"
	};
	private static final String[] ICON_SHARE = {
		"....#....", "...###...", "..#.#.#..", "....#....", "....#....", "#...#...#", "#.......#", "#.......#", "#########"
	};
	private static final String[] ICON_PROFILE = {
		"...###...", "..#...#..", "..#...#..", "..#...#..", "...###...", ".........", ".#######.", "#.......#", "#.......#"
	};
	private static final String[] ICON_PIN = {
		"..#####..", "..#...#..", "..#...#..", "..#...#..", ".#######.", "....#....", "....#....", "....#....", "....#...."
	};
	private static final String[] ICON_CHECK = {
		".........", "........#", ".......##", "......##.", "#....##..", "##..##...", ".####....", "..##.....", "........."
	};
	private static final String[] ICON_IMAGE = {
		"#########", "#.......#", "#.##....#", "#.##....#", "#.....#.#", "#..#.###.", "#.######.", "#########", "........."
	};
	private static final String[] ICON_TRASH = {
		"...###...", "#########", ".#.....#.", ".#.#.#.#.", ".#.#.#.#.", ".#.#.#.#.", ".#.#.#.#.", ".#.....#.", "..#####.."
	};
	private static final String[] ICON_PLUS = {
		".........", "....#....", "....#....", "....#....", "#########", "....#....", "....#....", "....#....", "........."
	};

	/** Strzałka w kółku: przywróć domyślną wartość. */
	private static final String[] ICON_RESET = {
		"..####...", ".#....#..", "#......#.", "#.....###", "#......#.", "#........", ".#....#..", "..####...", "........."
	};

	public enum Icon {
		ALL(ICON_ALL), HUD(ICON_HUD), COMBAT(ICON_COMBAT), VISUALS(ICON_VISUALS), ITEMS(ICON_ITEMS), MISC(ICON_MISC),
		SEARCH(ICON_SEARCH), GEAR(ICON_GEAR), CLOSE(ICON_CLOSE), BACK(ICON_BACK), LAYOUT(ICON_LAYOUT),
		EYE(ICON_EYE), EYE_OFF(ICON_EYE_OFF), SHARE(ICON_SHARE), PIN(ICON_PIN), PROFILE(ICON_PROFILE), CHECK(ICON_CHECK), IMAGE(ICON_IMAGE), TRASH(ICON_TRASH), PLUS(ICON_PLUS), PACKS(ICON_IMAGE), GALLERY(ICON_IMAGE), RESET(ICON_RESET);

		final String[] mask;

		Icon(String[] mask) {
			this.mask = mask;
		}
	}

	/** Draws the small icons of buttons and fields; a mod can plug in its own icon set. */
	@FunctionalInterface
	public interface IconPainter {
		void draw(GuiGraphics context, Icon icon, int x, int y, int color);
	}

	/** Replaces the built-in pixel icons when set. */
	public static IconPainter iconPainter;

	/** Ikona 9x9 w lewym górnym rogu (x, y). Kolejne piksele w rzędzie łączone w jedno wypełnienie. */
	public static void icon(GuiGraphics context, Icon icon, int x, int y, int color) {
		if (iconPainter != null) {
			iconPainter.draw(context, icon, x, y, color);
			return;
		}

		String[] mask = icon.mask;
		for (int row = 0; row < mask.length; row++) {
			String line = mask[row];
			int start = -1;
			for (int col = 0; col <= line.length(); col++) {
				boolean on = col < line.length() && line.charAt(col) == '#';
				if (on && start < 0) {
					start = col;
				} else if (!on && start >= 0) {
					context.fill(x + start, y + row, x + col, y + row + 1, color);
					start = -1;
				}
			}
		}
	}
}
