package com.movtery.zalithlauncher.game.launch;

import java.io.*;
import java.util.*;

/** Kar Network sunucusunu servers.dat listesinin en üstüne sabitler. */
public final class KarServerPin {
    private static final String NAME = "Kar Network";
    private static final String IP = "karnw.mcsh.gg";

    /** Her oyun başlatmadan hemen önce çağır. gameDir = o sürümün .minecraft klasörü. */
    @SuppressWarnings("unchecked")
    public static void pin(File gameDir) throws IOException {
        File file = new File(gameDir, "servers.dat");
        Map<String, Tag> root = new LinkedHashMap<>();
        if (file.length() > 0) {
            try (DataInputStream in = new DataInputStream(new BufferedInputStream(new FileInputStream(file)))) {
                if (in.readByte() != 10) throw new IOException("Geçersiz servers.dat");
                in.readUTF();
                root = (Map<String, Tag>) read(in, (byte) 10);
            }
        }

        List<Tag> servers = new ArrayList<>();
        Tag old = root.get("servers");
        if (old != null) servers.addAll(((TagList) old.value).items);

        // Aynı IP zaten varsa çıkar (ikon vb. ayarları korunur), sonra başa ekle
        Map<String, Tag> kar = new LinkedHashMap<>();
        for (Iterator<Tag> it = servers.iterator(); it.hasNext(); ) {
            Map<String, Tag> s = (Map<String, Tag>) it.next().value;
            Tag ip = s.get("ip");
            if (ip != null && IP.equalsIgnoreCase((String) ip.value)) {
                kar = s;
                it.remove();
            }
        }
        kar.put("name", new Tag((byte) 8, NAME));
        kar.put("ip", new Tag((byte) 8, IP));
        servers.add(0, new Tag((byte) 10, kar));
        root.put("servers", new Tag((byte) 9, new TagList((byte) 10, servers)));

        gameDir.mkdirs();
        File tmp = new File(gameDir, "servers.dat.tmp");
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(tmp)))) {
            out.writeByte(10);
            out.writeUTF("");
            write(out, (byte) 10, root);
        }
        if (!tmp.renameTo(file)) throw new IOException("servers.dat yazılamadı");
    }

    private static final class Tag {
        final byte type;
        final Object value;
        Tag(byte type, Object value) { this.type = type; this.value = value; }
    }

    private static final class TagList {
        final byte type;
        final List<Tag> items;
        TagList(byte type, List<Tag> items) { this.type = type; this.items = items; }
    }

    private static Object read(DataInput in, byte type) throws IOException {
        switch (type) {
            case 1: return in.readByte();
            case 2: return in.readShort();
            case 3: return in.readInt();
            case 4: return in.readLong();
            case 5: return in.readFloat();
            case 6: return in.readDouble();
            case 7: { byte[] a = new byte[in.readInt()]; in.readFully(a); return a; }
            case 8: return in.readUTF();
            case 9: {
                byte t = in.readByte();
                int n = in.readInt();
                List<Tag> l = new ArrayList<>();
                for (int i = 0; i < n; i++) l.add(new Tag(t, read(in, t)));
                return new TagList(t, l);
            }
            case 10: {
                Map<String, Tag> m = new LinkedHashMap<>();
                for (byte t = in.readByte(); t != 0; t = in.readByte()) {
                    String key = in.readUTF();
                    m.put(key, new Tag(t, read(in, t)));
                }
                return m;
            }
            case 11: { int[] a = new int[in.readInt()]; for (int i = 0; i < a.length; i++) a[i] = in.readInt(); return a; }
            case 12: { long[] a = new long[in.readInt()]; for (int i = 0; i < a.length; i++) a[i] = in.readLong(); return a; }
            default: throw new IOException("Bilinmeyen NBT tipi: " + type);
        }
    }

    @SuppressWarnings("unchecked")
    private static void write(DataOutput out, byte type, Object v) throws IOException {
        switch (type) {
            case 1: out.writeByte((Byte) v); break;
            case 2: out.writeShort((Short) v); break;
            case 3: out.writeInt((Integer) v); break;
            case 4: out.writeLong((Long) v); break;
            case 5: out.writeFloat((Float) v); break;
            case 6: out.writeDouble((Double) v); break;
            case 7: { byte[] a = (byte[]) v; out.writeInt(a.length); out.write(a); break; }
            case 8: out.writeUTF((String) v); break;
            case 9: {
                TagList l = (TagList) v;
                out.writeByte(l.type);
                out.writeInt(l.items.size());
                for (Tag t : l.items) write(out, l.type, t.value);
                break;
            }
            case 10: {
                for (Map.Entry<String, Tag> e : ((Map<String, Tag>) v).entrySet()) {
                    out.writeByte(e.getValue().type);
                    out.writeUTF(e.getKey());
                    write(out, e.getValue().type, e.getValue().value);
                }
                out.writeByte(0);
                break;
            }
            case 11: { int[] a = (int[]) v; out.writeInt(a.length); for (int x : a) out.writeInt(x); break; }
            case 12: { long[] a = (long[]) v; out.writeInt(a.length); for (long x : a) out.writeLong(x); break; }
            default: throw new IOException("Bilinmeyen NBT tipi: " + type);
        }
    }
}
