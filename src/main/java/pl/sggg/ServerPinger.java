package pl.sggg;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.naming.directory.Attribute;
import javax.naming.directory.Attributes;
import javax.naming.directory.DirContext;
import javax.naming.directory.InitialDirContext;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Hashtable;
import java.util.List;

/** Zwykły "Server List Ping" - to samo zapytanie, które wysyła lista serwerów w grze. */
public final class ServerPinger {

    public record Result(int online, int max, List<String> sample) {}

    private ServerPinger() {}

    public static Result ping(String address, int timeoutMs) throws IOException {
        String host = address.trim();
        int port = 25565;
        boolean hasPort = false;

        int colon = host.lastIndexOf(':');
        if (colon > 0 && colon == host.indexOf(':')) {
            try {
                port = Integer.parseInt(host.substring(colon + 1));
                host = host.substring(0, colon);
                hasPort = true;
            } catch (NumberFormatException ignored) {}
        }

        String connectHost = host;
        if (!hasPort) {
            String[] srv = resolveSrv(host);
            if (srv != null) {
                connectHost = srv[0];
                port = Integer.parseInt(srv[1]);
            }
        }

        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(connectHost, port), timeoutMs);
            socket.setSoTimeout(timeoutMs);

            DataOutputStream out = new DataOutputStream(socket.getOutputStream());
            DataInputStream in = new DataInputStream(socket.getInputStream());

            // handshake
            ByteArrayOutputStream hsBytes = new ByteArrayOutputStream();
            DataOutputStream hs = new DataOutputStream(hsBytes);
            writeVarInt(hs, 0x00);
            writeVarInt(hs, 767);
            byte[] hostBytes = host.getBytes(StandardCharsets.UTF_8);
            writeVarInt(hs, hostBytes.length);
            hs.write(hostBytes);
            hs.writeShort(port);
            writeVarInt(hs, 1);
            writeVarInt(out, hsBytes.size());
            out.write(hsBytes.toByteArray());

            // status request
            writeVarInt(out, 1);
            writeVarInt(out, 0x00);
            out.flush();

            // odpowiedź
            readVarInt(in); // długość pakietu
            int id = readVarInt(in);
            if (id != 0x00) throw new IOException("Zły pakiet: " + id);
            int len = readVarInt(in);
            if (len <= 0 || len > 1_000_000) throw new IOException("Zła długość odpowiedzi");
            byte[] data = new byte[len];
            in.readFully(data);

            JsonObject json = JsonParser.parseString(new String(data, StandardCharsets.UTF_8)).getAsJsonObject();
            int online = 0, max = 0;
            List<String> sample = new ArrayList<>();
            if (json.has("players") && json.get("players").isJsonObject()) {
                JsonObject players = json.getAsJsonObject("players");
                if (players.has("online")) online = players.get("online").getAsInt();
                if (players.has("max")) max = players.get("max").getAsInt();
                if (players.has("sample") && players.get("sample").isJsonArray()) {
                    JsonArray arr = players.getAsJsonArray("sample");
                    for (JsonElement e : arr) {
                        if (e.isJsonObject() && e.getAsJsonObject().has("name")) {
                            sample.add(e.getAsJsonObject().get("name").getAsString());
                        }
                    }
                }
            }
            return new Result(online, max, sample);
        }
    }

    private static String[] resolveSrv(String host) {
        try {
            Hashtable<String, String> env = new Hashtable<>();
            env.put("java.naming.factory.initial", "com.sun.jndi.dns.DnsContextFactory");
            env.put("java.naming.provider.url", "dns:");
            env.put("com.sun.jndi.dns.timeout.initial", "2000");
            env.put("com.sun.jndi.dns.timeout.retries", "1");
            DirContext ctx = new InitialDirContext(env);
            Attributes attrs = ctx.getAttributes("_minecraft._tcp." + host, new String[]{"SRV"});
            Attribute a = attrs.get("srv");
            if (a != null && a.size() > 0) {
                String[] p = a.get(0).toString().split(" ");
                String target = p[3];
                if (target.endsWith(".")) target = target.substring(0, target.length() - 1);
                return new String[]{target, p[2]};
            }
        } catch (Exception ignored) {}
        return null;
    }

    private static void writeVarInt(DataOutputStream out, int value) throws IOException {
        while ((value & ~0x7F) != 0) {
            out.writeByte((value & 0x7F) | 0x80);
            value >>>= 7;
        }
        out.writeByte(value);
    }

    private static int readVarInt(DataInputStream in) throws IOException {
        int value = 0, pos = 0;
        while (true) {
            int b = in.readUnsignedByte();
            value |= (b & 0x7F) << pos;
            if ((b & 0x80) == 0) break;
            pos += 7;
            if (pos >= 32) throw new IOException("VarInt za długi");
        }
        return value;
    }
}
