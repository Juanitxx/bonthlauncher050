package bonth.client;

import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.nio.file.Path;

/** Idioma del mod en 26.x: sale de options.txt (lo pone el launcher). Textos del codigo en espanol -> en / pt. */
public class Tr26 {
    private static final String[][] ROWS = {
        {"Coordenadas", "Coordinates", "Coordenadas"}, {"Direccion", "Direction", "Direcao"}, {"Velocidad", "Speed", "Velocidade"},
        {"Hora", "Clock", "Hora"}, {"Armadura", "Armor", "Armadura"}, {"Efectos", "Effects", "Efeitos"}, {"Hitbox", "Hitbox", "Hitbox"},
        {"Hitbox de mobs", "Mob hitbox", "Hitbox de mobs"}, {"Waypoints", "Waypoints", "Waypoints"}, {"MODS", "MODS", "MODS"},
        {"AJUSTES", "SETTINGS", "AJUSTES"}, {"Esc para cerrar", "Esc to close", "Esc para fechar"}, {"+ ANADIR AQUI", "+ ADD HERE", "+ ADICIONAR AQUI"},
        {"Sin waypoints todavia.", "No waypoints yet.", "Nenhum waypoint ainda."}, {"Borrar", "Delete", "Apagar"},
        {"Musica del menu", "Menu music", "Musica do menu"}, {"Activada", "On", "Ativada"}, {"Desactivada", "Off", "Desativada"},
        {"Volumen", "Volume", "Volume"}, {"Se cambia desde los ajustes de Bonth Launcher.", "Change it in Bonth Launcher settings.", "Altere nos ajustes do Bonth Launcher."},
        {"Sur", "South", "Sul"}, {"Oeste", "West", "Oeste"}, {"Norte", "North", "Norte"}, {"Este", "East", "Leste"},
        {"Waypoint creado", "Waypoint created", "Waypoint criado"}, {"Abrir menu de Bonth", "Open Bonth menu", "Abrir menu da Bonth"},
        {"Abrir waypoints", "Open waypoints", "Abrir waypoints"}, {"Incluir mobs", "Include mobs", "Incluir mobs"}
    };
    private static int lang = -2; private static long checked;
    private static int lang() {
        long now = System.currentTimeMillis();
        if (lang == -2 || now - checked > 3000) {
            checked = now; lang = 1;
            try {
                Path f = FabricLoader.getInstance().getGameDir().resolve("options.txt");
                if (Files.exists(f)) for (String l : Files.readAllLines(f)) if (l.startsWith("lang:")) {
                    String v = l.substring(5).trim().toLowerCase();
                    lang = v.startsWith("es") ? 0 : v.startsWith("pt") ? 2 : 1;
                }
            } catch (Exception ignored) { }
        }
        return lang;
    }
    public static String t(String es) {
        int l = lang();
        if (l == 0) return es;
        for (String[] r : ROWS) if (r[0].equals(es)) return r[l];
        return es;
    }
}
