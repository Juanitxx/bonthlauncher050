package bonth.client;

import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.nio.file.Path;

/** Idioma del mod en 26.x: sale de options.txt (lo pone el launcher). Textos del codigo en espanol -> en / pt. */
public class Tr26 {
    private static final String[][] ROWS = {
        {"CPS", "CPS", "CPS"}, {"Memoria", "Memory", "Memoria"}, {"Teclas", "Keys", "Teclas"}, {"Yaw / Pitch", "Yaw / Pitch", "Yaw / Pitch"}, {"Tiempo de juego", "Playtime", "Tempo de jogo"},
        {"Servidor", "Server", "Servidor"}, {"Un jugador", "Singleplayer", "Um jogador"}, {"Linea de ojos (roja)", "Eye line (red)", "Linha dos olhos (vermelha)"}, {"Linea de mirada", "View line", "Linha de visao"},
        {"Ocultar tras paredes", "Hide behind walls", "Ocultar atras de paredes"}, {"Screenshots", "Screenshots", "Capturas"}, {"Copiar chat", "Copy chat", "Copiar chat"},
        {"Captura guardada", "Screenshot saved", "Captura salva"}, {"Captura borrada", "Screenshot deleted", "Captura apagada"}, {"Captura copiada", "Screenshot copied", "Captura copiada"},
        {"Ruta de la captura copiada", "Screenshot path copied", "Caminho da captura copiado"}, {"No se pudo abrir la captura", "Could not open the screenshot", "Nao foi possivel abrir a captura"},
        {"No se pudo borrar la captura", "Could not delete the screenshot", "Nao foi possivel apagar a captura"}, {"Abrir", "Open", "Abrir"}, {"Copiar", "Copy", "Copiar"},
        {"Captura: abrir", "Screenshot: open", "Captura: abrir"}, {"Captura: copiar", "Screenshot: copy", "Captura: copiar"}, {"Captura: borrar", "Screenshot: delete", "Captura: apagar"},
        {"Buscar...", "Search...", "Buscar..."}, {"OPCIONES", "OPTIONS", "OPCOES"}, {"ACTIVADO", "ENABLED", "ATIVADO"}, {"DESACTIVADO", "DISABLED", "DESATIVADO"}, {"TODOS", "ALL", "TUDO"},
        {"MECANICAS", "MECHANICS", "MECANICAS"}, {"VISUAL", "VISUAL", "VISUAL"}, {"VOLVER", "BACK", "VOLTAR"}, {"Sin resultados", "No results", "Sem resultados"},
        {"COPIAR CHAT", "COPY CHAT", "COPIAR CHAT"}, {"COPIAR TODO", "COPY ALL", "COPIAR TUDO"}, {"Haz clic en un mensaje para copiarlo", "Click a message to copy it", "Clique em uma mensagem para copia-la"},
        {"Mensaje copiado", "Message copied", "Mensagem copiada"}, {"Chat copiado", "Chat copied", "Chat copiado"}, {"No se pudo leer el chat en esta version.", "Could not read the chat in this version.", "Nao foi possivel ler o chat nesta versao."},
        {"Todavia no hay mensajes", "No messages yet", "Ainda nao ha mensagens"}, {"Color", "Color", "Cor"}, {"Ajustes de la hitbox", "Hitbox settings", "Ajustes da hitbox"},
        {"Coordenadas", "Coordinates", "Coordenadas"}, {"Direccion", "Direction", "Direcao"}, {"Velocidad", "Speed", "Velocidade"},
        {"Hora", "Clock", "Hora"}, {"Armadura", "Armor", "Armadura"}, {"Efectos", "Effects", "Efeitos"}, {"Hitbox", "Hitbox", "Hitbox"},
        {"Hitbox de mobs", "Mob hitbox", "Hitbox de mobs"}, {"Waypoints", "Waypoints", "Waypoints"}, {"MODS", "MODS", "MODS"},
        {"AJUSTES", "SETTINGS", "AJUSTES"}, {"Esc para cerrar", "Esc to close", "Esc para fechar"}, {"+ ANADIR AQUI", "+ ADD HERE", "+ ADICIONAR AQUI"},
        {"Sin waypoints todavia.", "No waypoints yet.", "Nenhum waypoint ainda."}, {"Borrar", "Delete", "Apagar"},
        {"Musica del menu", "Menu music", "Musica do menu"}, {"Activada", "On", "Ativada"}, {"Desactivada", "Off", "Desativada"},
        {"Volumen", "Volume", "Volume"}, {"Se cambia desde los ajustes de Bonth Client.", "Change it in Bonth Client settings.", "Altere nos ajustes do Bonth Client."},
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
