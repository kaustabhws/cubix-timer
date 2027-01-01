package com.aricneto.twistytimer.fragment;

import java.util.ArrayList;
import java.util.Arrays;
import org.junit.Test;
import static org.junit.Assert.*;

public class TimerPacketsTest {
    @Test public void ganReportsHardwareMilliseconds() {
        ArrayList<String> events = new ArrayList<>();
        TimerPackets packets = new TimerPackets((event, time) -> events.add(event + "=" + time));
        packets.gan(new byte[]{-2,4,1,3,0,0});
        packets.gan(new byte[]{-2,8,1,4,1,23,56,1,0,0});
        packets.gan(new byte[]{-2,8,1,4,1,60,0,0,0,0});
        packets.gan(new byte[]{-2,4,1,5,0,0});
        assertEquals(Arrays.asList("START=0", "STOP=83312", "RESET=0"), events);
    }

    @Test public void qiyiAssemblesSplitResultsAndRejectsCorruption() throws Exception {
        ArrayList<Integer> results = new ArrayList<>();
        TimerPackets packets = new TimerPackets((event, time) -> results.add(time));
        byte[] frame = new byte[32];
        java.nio.ByteBuffer data = java.nio.ByteBuffer.wrap(frame);
        data.position(8);
        data.putShort((short) 0x1003).putShort((short) 16).putShort((short) 0x101)
                .putShort((short) 12).putInt(0).putInt(12345).putInt(0);
        data.putShort((short) 0x51ab);
        byte[] key = new byte[16];
        Arrays.fill(key, (byte) 0x77);
        javax.crypto.Cipher cipher = javax.crypto.Cipher.getInstance("AES/ECB/NoPadding");
        cipher.init(javax.crypto.Cipher.ENCRYPT_MODE, new javax.crypto.spec.SecretKeySpec(key, "AES"));
        for (int i = 0; i < 2; i++) {
            byte[] encrypted = cipher.doFinal(frame);
            byte[] first = java.nio.ByteBuffer.allocate(20).putInt(0x00204000).put(encrypted, 0, 16).array();
            byte[] last = java.nio.ByteBuffer.allocate(17).put((byte) 1).put(encrypted, 16, 16).array();
            packets.qiyi(last);
            packets.qiyi(first);
            packets.qiyi(last);
            frame[23] ^= 1;
        }
        assertEquals(Arrays.asList(12345), results);
    }

    @Test public void qiyiNegotiationDoesNotProduceSolves() throws Exception {
        TimerPackets packets = new TimerPackets((event, time) -> fail());
        var writes = TimerPackets.greetings("01:02:03:04:05:06");
        assertEquals(4, writes.size());
        for (byte[] packet : writes) {
            assertEquals(packet[0] == 0 ? 20 : 17, packet.length);
            packets.qiyi(packet);
        }
    }
}
