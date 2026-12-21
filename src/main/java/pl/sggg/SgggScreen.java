package pl.sggg;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.option.ServerList;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class SgggScreen extends Screen {

    private final Screen parent;
    private TextFieldWidget nickField;

    private final List<String> wyniki = new CopyOnWriteArrayList<>();
    private final AtomicInteger sprawdzono = new AtomicInteger(0);
    private volatile int doSprawdzenia = 0;
    private volatile int generacja = 0;
    private volatile boolean szukano = false;
    private volatile String szukanyNick = "";
    private String komunikat = "";

    public SgggScreen(Screen parent) {
        super(Text.literal("SGGG"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        nickField = new TextFieldWidget(textRenderer, width / 2 - 100, 60, 200, 20, Text.literal("Nick"));
        nickField.setMaxLength(16);
        nickField.setPlaceholder(Text.literal("Wpisz nick gracza"));
        addDrawableChild(nickField);
        setInitialFocus(nickField);

        addDrawableChild(ButtonWidget.builder(Text.literal("Szukaj"), b -> szukaj())
                .dimensions(width / 2 - 100, 86, 98, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Wstecz"), b -> close())
                .dimensions(width / 2 + 2, 86, 98, 20).build());
    }

    @Override
    public void close() {
        generacja++; // przerywa wyświetlanie starych wyników
        client.setScreen(parent);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            szukaj();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private List<String> zbierzAdresy() {
        Set<String> adresy = new LinkedHashSet<>();

        // 1. serwery z Twojej listy w grze
        try {
            ServerList lista = new ServerList(client);
            lista.loadFile();
            for (int i = 0; i < lista.size(); i++) {
                ServerInfo info = lista.get(i);
                if (info != null && info.address != null && !info.address.isBlank()) {
                    adresy.add(info.address.trim());
                }
            }
        } catch (Exception ignored) {}

        // 2. dodatkowe serwery z pliku config/sggg_servers.txt
        try {
            Path plik = FabricLoader.getInstance().getConfigDir().resolve("sggg_servers.txt");
            if (!Files.exists(plik)) {
                Files.writeString(plik,
                        "# Dodatkowe serwery do przeszukania, jeden adres na linię.\n"
                                + "# Przykład:\n"
                                + "# play.mojserwer.pl\n"
                                + "# mc.inny-serwer.net:25570\n");
            }
            for (String linia : Files.readAllLines(plik)) {
                String l = linia.trim();
                if (!l.isEmpty() && !l.startsWith("#")) adresy.add(l);
            }
        } catch (Exception ignored) {}

        return new ArrayList<>(adresy);
    }

    private void szukaj() {
        String nick = nickField.getText().trim();
        if (nick.isEmpty()) {
            komunikat = "Wpisz nick gracza!";
            return;
        }
        komunikat = "";
        wyniki.clear();
        szukanyNick = nick;
        szukano = true;
        sprawdzono.set(0);

        final int mojaGeneracja = ++generacja;
        List<String> adresy = zbierzAdresy();
        doSprawdzenia = adresy.size();
        if (adresy.isEmpty()) {
            komunikat = "Brak serwerów do sprawdzenia. Dodaj je do listy w grze lub do config/sggg_servers.txt";
            return;
        }

        ExecutorService pula = Executors.newFixedThreadPool(16, r -> {
            Thread t = new Thread(r, "SGGG-ping");
            t.setDaemon(true);
            return t;
        });
        for (String adres : adresy) {
            pula.submit(() -> {
                try {
                    if (mojaGeneracja != generacja) return;
                    ServerPinger.Result r = ServerPinger.ping(adres, 4000);
                    for (String gracz : r.sample()) {
                        if (gracz.equalsIgnoreCase(nick) && mojaGeneracja == generacja) {
                            wyniki.add(adres + "  (" + r.online() + "/" + r.max() + " graczy)");
                            break;
                        }
                    }
                } catch (Exception ignored) {
                } finally {
                    if (mojaGeneracja == generacja) sprawdzono.incrementAndGet();
                }
            });
        }
        pula.shutdown();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);

        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("SGGG - Sprawdź Gdzie Gra Gracz"), width / 2, 25, 0xFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer,
                Text.literal("Przeszukuje serwery z Twojej listy oraz z config/sggg_servers.txt"), width / 2, 40, 0x888888);

        int y = 118;
        if (!komunikat.isEmpty()) {
            ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(komunikat), width / 2, y, 0xFF5555);
            return;
        }

        if (szukano) {
            int zrobione = sprawdzono.get();
            int razem = doSprawdzenia;
            boolean koniec = zrobione >= razem;
            String status = koniec
                    ? "Gotowe. Sprawdzono serwerów: " + razem
                    : "Szukam... " + zrobione + "/" + razem;
            ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(status), width / 2, y, 0xAAAAAA);
            y += 16;

            if (!wyniki.isEmpty()) {
                ctx.drawCenteredTextWithShadow(textRenderer,
                        Text.literal(szukanyNick + " gra na:"), width / 2, y, 0x55FF55);
                y += 14;
                for (String w : wyniki) {
                    ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(w), width / 2, y, 0xFFFFFF);
                    y += 12;
                }
            } else if (koniec) {
                ctx.drawCenteredTextWithShadow(textRenderer,
                        Text.literal("Nie znaleziono gracza " + szukanyNick + " na sprawdzonych serwerach."),
                        width / 2, y, 0xFFAA00);
                y += 12;
                ctx.drawCenteredTextWithShadow(textRenderer,
                        Text.literal("Serwery pokazują tylko część graczy (zwykle do 12) lub ukrywają listę."),
                        width / 2, y, 0x888888);
            }
        }
    }
}
