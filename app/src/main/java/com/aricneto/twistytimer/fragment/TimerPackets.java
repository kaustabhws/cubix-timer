package com.aricneto.twistytimer.fragment;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.ArrayDeque;
import java.security.GeneralSecurityException;
import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;

final class TimerPackets {
    enum Event { CONNECTED, DISCONNECTED, RESET, READY, START, STOP, CLEAR }
    interface Listener { void receive(Event event, int milliseconds); }

    private final Listener listener;
    private final ByteBuffer buffer = ByteBuffer.allocate(256);
    private int expectedBlock;
    private int length;

    TimerPackets(Listener listener) {
        this.listener = listener;
    }

    void gan(byte[] packet) {
        if (packet.length < 6 || packet[0] != (byte) 0xfe || packet[2] != 1
                || (packet[1] & 255) != packet.length - 2) return;
        switch (packet[3]) {
            case 1: listener.receive(Event.READY, 0); break;
            case 2: listener.receive(Event.CLEAR, 0); break;
            case 3: listener.receive(Event.START, 0); break;
            case 5: listener.receive(Event.RESET, 0); break;
            case 4:
                if (packet.length != 10) return;
                int seconds = packet[5] & 255;
                int millis = (packet[6] & 255) + (packet[7] & 255) * 256;
                if (seconds < 60 && millis < 1000) {
                    listener.receive(Event.STOP, (packet[4] & 255) * 60000 + seconds * 1000 + millis);
                }
        }
    }

    private static int checksum(byte[] data, int size) {
        int crc = 65535;
        for (int i = 0; i < size; i++) {
            crc ^= data[i] & 255;
            for (int bit = 0; bit < 8; bit++) {
                crc = (crc >>> 1) ^ ((crc & 1) == 1 ? 0xa001 : 0);
            }
        }
        return crc;
    }

    private static byte[] transform(int mode, byte[] bytes) throws GeneralSecurityException {
        byte[] key = new byte[16];
        Arrays.fill(key, (byte) 0x77);
        Cipher cipher = Cipher.getInstance("AES/ECB/NoPadding");
        cipher.init(mode, new SecretKeySpec(key, "AES"));
        return cipher.doFinal(bytes);
    }

    static ArrayDeque<byte[]> greetings(String address) throws GeneralSecurityException {
        ArrayDeque<byte[]> writes = new ArrayDeque<>();
        String[] octets = address.split(":");
        for (int model : new int[]{0x2108, 0x2205}) {
            ByteBuffer frame = ByteBuffer.allocate(32);
            frame.putInt(1).putInt(0).putShort((short) 1).putShort((short) 17);
            frame.putInt(0).put((byte) 0).putShort((short) model).putShort((short) 1);
            frame.put((byte) (model == 0x2108 ? 5 : 6)).put((byte) 0x5a);
            for (int i = 5; i >= 0; i--) frame.put((byte) Integer.parseInt(octets[i], 16));
            frame.putShort((short) checksum(frame.array(), frame.position())).put((byte) 1);
            byte[] body = transform(Cipher.ENCRYPT_MODE, frame.array());
            writes.add(ByteBuffer.allocate(20).putInt(0x00214000).put(body, 0, 16).array());
            writes.add(ByteBuffer.allocate(17).put((byte) 1).put(body, 16, 16).array());
        }
        return writes;
    }

    void qiyi(byte[] packet) throws GeneralSecurityException {
        if (packet.length < 2) return;
        int block = packet[0] & 255;
        if (block == 0) {
            buffer.clear();
            expectedBlock = 0;
            length = (packet[1] & 255) - 2;
        }
        int offset = block == 0 ? 4 : 1;
        if (length < 19 || block != expectedBlock || packet.length <= offset
                || packet.length - offset > buffer.remaining()) return;
        buffer.put(packet, offset, packet.length - offset);
        expectedBlock++;
        if (buffer.position() < length) return;
        int size = length;
        length = 0;
        if (buffer.position() % 16 != 0) return;
        ByteBuffer data = ByteBuffer.wrap(transform(Cipher.DECRYPT_MODE,
                Arrays.copyOf(buffer.array(), buffer.position())));
        if (data.getShort(8) != 0x1003 || data.getShort(10) != size - 14
                || checksum(data.array(), size - 2) != (data.getShort(size - 2) & 65535)) return;
        int count = data.getShort(14);
        if (count < 5 || count > size - 18) return;
        if (data.getShort(12) == 0x0101 && count >= 8) {
            listener.receive(Event.STOP, data.getInt(20));
        } else if (data.getShort(12) == 0x0404) {
            switch (data.get(16)) {
                case 0: listener.receive(Event.RESET, 0); break;
                case 2: listener.receive(Event.READY, 0); break;
                case 3: listener.receive(Event.START, 0); break;
            }
        }
    }
}
