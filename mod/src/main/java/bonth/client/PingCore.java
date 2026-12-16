package bonth.client;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.Socket;

/** Ping real al servidor: cada pocos segundos abre una conexion corta como la lista de servidores y mide cuanto tarda en volver un "ping".
 *  Asi no depende del numero del tab (que el servidor actualiza poco y a veces se queda pegado). Sin nada de Minecraft: sirve en todas las versiones. */
public final class PingCore {
    private PingCore() {}
    private static volatile int last = -1;
    private static volatile boolean busy;
    private static volatile String forAddress = "";
    private static long nextAt;
    private static final java.util.Map<String, String[]> SRV = new java.util.concurrent.ConcurrentHashMap<String, String[]>();

    /** Ultimo ping medido en ms para esa direccion, o -1 si todavia no hay. */
    public static int ms(String address) { return address != null && address.equalsIgnoreCase(forAddress) ? last : -1; }

    public static void update(String address) {
        if (address == null || address.isEmpty()) { last = -1; forAddress = ""; return; }
        long now = System.currentTimeMillis();
        if (busy || now < nextAt) return;
        nextAt = now + 5000;
        busy = true;
        final String a = address;
        Thread t = new Thread(new Runnable() { public void run() {
            try {
                int r = measure(a);
                if (r >= 0) { last = forAddress.equalsIgnoreCase(a) && last >= 0 ? (last * 2 + r) / 3 : r; forAddress = a; }
            } catch (Throwable ignored) {
            } finally { busy = false; }
        }}, "Bonth ping");
        t.setDaemon(true);
        t.start();
    }

    private static int measure(String address) throws IOException {
        String host = address.trim(); int port = 25565;
        int c = host.lastIndexOf(':');
        if (c > 0 && host.indexOf(']') < c && host.indexOf(':') == c) { try { port = Integer.parseInt(host.substring(c + 1)); } catch (NumberFormatException ignored) { } host = host.substring(0, c); }
        else {
            String[] srv = srv(host);
            if (srv != null) { host = srv[0]; port = Integer.parseInt(srv[1]); }
        }
        Socket s = new Socket();
        try {
            s.setSoTimeout(3000);
            s.setTcpNoDelay(true);
            s.connect(new InetSocketAddress(host, port), 3000);
            DataOutputStream out = new DataOutputStream(s.getOutputStream());
            DataInputStream in = new DataInputStream(s.getInputStream());
            ByteArrayOutputStream hs = new ByteArrayOutputStream();
            DataOutputStream h = new DataOutputStream(hs);
            h.writeByte(0x00); varint(h, 47); string(h, host); h.writeShort(port); varint(h, 1);
            packet(out, hs.toByteArray());
            packet(out, new byte[]{0x00});
            int len = readVarint(in); byte[] skip = new byte[len]; in.readFully(skip); // estado del servidor (no se usa)
            ByteArrayOutputStream ps = new ByteArrayOutputStream();
            DataOutputStream p = new DataOutputStream(ps);
            p.writeByte(0x01); p.writeLong(System.currentTimeMillis());
            long t0 = System.nanoTime();
            packet(out, ps.toByteArray());
            int plen = readVarint(in); byte[] pong = new byte[plen]; in.readFully(pong);
            return (int) Math.max(1, Math.round((System.nanoTime() - t0) / 1e6));
        } finally { try { s.close(); } catch (IOException ignored) { } }
    }

    /** Registro SRV de Minecraft (_minecraft._tcp): muchos servidores lo usan para el puerto o la maquina real. */
    private static String[] srv(String host) {
        if (SRV.containsKey(host)) { String[] r = SRV.get(host); return r.length == 0 ? null : r; }
        String[] r = new String[0];
        try {
            java.util.Hashtable<String, String> env = new java.util.Hashtable<String, String>();
            env.put("java.naming.factory.initial", "com.sun.jndi.dns.DnsContextFactory");
            env.put("com.sun.jndi.dns.timeout.initial", "2000");
            javax.naming.directory.DirContext ctx = new javax.naming.directory.InitialDirContext(env);
            javax.naming.directory.Attribute at = ctx.getAttributes("_minecraft._tcp." + host, new String[]{"SRV"}).get("srv");
            if (at != null && at.size() > 0) {
                String[] f = at.get(0).toString().split(" ");
                if (f.length >= 4) { String target = f[3].endsWith(".") ? f[3].substring(0, f[3].length() - 1) : f[3]; r = new String[]{target, f[2]}; }
            }
        } catch (Throwable ignored) { }
        SRV.put(host, r);
        return r.length == 0 ? null : r;
    }

    private static void packet(DataOutputStream out, byte[] data) throws IOException { varint(out, data.length); out.write(data); out.flush(); }
    private static void string(DataOutputStream o, String s) throws IOException { byte[] b = s.getBytes("UTF-8"); varint(o, b.length); o.write(b); }
    private static void varint(DataOutputStream o, int v) throws IOException {
        while ((v & ~0x7F) != 0) { o.writeByte((v & 0x7F) | 0x80); v >>>= 7; }
        o.writeByte(v);
    }
    private static int readVarint(InputStream in) throws IOException {
        int v = 0, n = 0, b;
        do { b = in.read(); if (b < 0) throw new IOException("fin"); v |= (b & 0x7F) << (7 * n++); if (n > 5) throw new IOException("varint"); } while ((b & 0x80) != 0);
        return v;
    }
}
