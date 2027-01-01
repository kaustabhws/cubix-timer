package com.aricneto.twistytimer.fragment;

import android.annotation.SuppressLint;
import android.bluetooth.*;
import android.bluetooth.le.*;
import android.os.*;
import android.widget.*;
import android.view.View;
import android.view.ViewGroup;
import com.aricneto.twistytimer.utils.TimerDialog;
import com.aricneto.twistytimer.utils.ThemeUtils;
import androidx.fragment.app.Fragment;
import com.aricneto.twistify.R;
import java.util.*;
import java.security.GeneralSecurityException;

@SuppressLint("MissingPermission")
final class BluetoothTimer extends BluetoothGattCallback {
    private Fragment owner;
    private ImageView button;
    private final Handler main = Build.VERSION.SDK_INT >= 28
            ? Handler.createAsync(Looper.getMainLooper()) : new Handler(Looper.getMainLooper());
    private TimerPackets.Listener listener;
    private final Runnable timeout = () -> close(R.string.bt_error);
    private BluetoothLeScanner scanner;
    private BluetoothGatt link;
    private TimerDialog picker;
    private TimerPackets packets;
    private ArrayDeque<byte[]> pending;
    private boolean connected;
    private final Map<String,String> names = new HashMap<>();
    private ArrayAdapter<BluetoothDevice> rows;

    private final Runnable finishScan = this::finishScan;

    private void finishScan() {
        stopScan();
        if (picker == null || !picker.isShowing()) return;
        picker.findViewById(R.id.scan_progress).setVisibility(android.view.View.GONE);
        TextView status = picker.findViewById(R.id.scan_status);
        if (rows.isEmpty()) status.setText(R.string.bt_empty);
        else status.setVisibility(View.GONE);
    }

    void attach(Fragment owner, ImageView button, TimerPackets.Listener listener) {
        this.owner = owner;
        this.button = button;
        button.setTag(this);
        this.listener = listener;
        rows = new ArrayAdapter<BluetoothDevice>(owner.requireContext(), R.layout.bluetooth_timer_row) {
            @Override public View getView(int position, View recycled, ViewGroup parent) {
                View row = recycled == null ? owner.getLayoutInflater().inflate(
                        R.layout.bluetooth_timer_row, parent, false) : recycled;
                BluetoothDevice device = getItem(position);
                TextView title = row.findViewById(android.R.id.text1);
                TextView address = row.findViewById(android.R.id.text2);
                title.setText(names.get(device.getAddress()));
                address.setText(device.getAddress());
                return row;
            }
        };
    }

    void detach() {
        if (button != null && button.getTag() == this) {
            button.setOnClickListener(null);
            button.setVisibility(android.view.View.GONE);
            button.setTag(null);
        }
        owner = null;
        listener = null;
        rows = null;
        button = null;
    }

    boolean active() { return link != null; }
    boolean ready() { return connected; }

    private static UUID uuid(String code) {
        return UUID.fromString("0000" + code + "-0000-1000-8000-00805f9b34fb");
    }

    private final ScanCallback results = new ScanCallback() {
        @Override public void onScanFailed(int error) {
            if (scanner != null) close(R.string.bt_error);
        }

        @Override public void onScanResult(int type, ScanResult result) {
            if (scanner == null) return;
            BluetoothDevice device = result.getDevice();
            String address = device.getAddress();
            String name = result.getScanRecord() == null ? null : result.getScanRecord().getDeviceName();
            if (!names.containsKey(address)) {
                names.put(address, name == null ? owner.getString(R.string.bt_timer) : name);
                picker.findViewById(R.id.scan_status).setVisibility(View.GONE);
                rows.add(device);
            } else if (name != null && !name.equals(names.get(address))) {
                names.put(address, name);
                rows.notifyDataSetChanged();
            }
        }
    };

    void scan() {
        if (scanner != null) return;
        try {
            BluetoothManager manager = owner.requireContext().getSystemService(BluetoothManager.class);
            BluetoothAdapter adapter = manager == null ? null : manager.getAdapter();
            if (adapter == null || !adapter.isEnabled()) {
                close(R.string.bt_error);
                return;
            }
            scanner = adapter.getBluetoothLeScanner();
            if (scanner == null) {
                close(R.string.bt_error);
                return;
            }
            names.clear();
            rows.clear();
            View content = owner.getLayoutInflater().inflate(R.layout.bluetooth_scan_status, null);
            picker = new TimerDialog(owner.requireContext()).customView(content)
                    .negativeText(android.R.string.cancel);
            picker.setOnDismissListener(dialog -> stopScan());
            ThemeUtils.roundAndShowDialog(owner.requireContext(), picker);
            ListView list = content.findViewById(R.id.scan_results);
            list.setAdapter(rows);
            list.setOnItemClickListener((parent, view, index, id) -> {
                BluetoothDevice selected = rows.getItem(index);
                picker.dismiss();
                connect(selected);
            });
            List<ScanFilter> filters = new ArrayList<>();
            for (String service : new String[]{"fff0", "fd50"}) {
                filters.add(new ScanFilter.Builder().setServiceUuid(new ParcelUuid(uuid(service))).build());
            }
            for (int manufacturer : new int[]{0x4147, 0x0504}) {
                filters.add(new ScanFilter.Builder().setManufacturerData(manufacturer, new byte[0]).build());
            }
            scanner.startScan(filters, new ScanSettings.Builder()
                    .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(), results);
            main.postDelayed(finishScan, 12000);
        } catch (SecurityException | IllegalStateException e) {
            close(R.string.bt_error);
        }
    }

    private void stopScan() {
        if (scanner == null) return;
        main.removeCallbacks(finishScan);
        try {
            scanner.stopScan(results);
        } catch (SecurityException | IllegalStateException ignored) {
            // Bluetooth may have been disabled during discovery.
        }
        scanner = null;
    }

    private void connect(BluetoothDevice device) {
        stopScan();
        packets = new TimerPackets((event, millis) -> {
            if (listener != null) listener.receive(event, millis);
        });
        try {
            link = device.connectGatt(owner.requireContext().getApplicationContext(), false, this, BluetoothDevice.TRANSPORT_LE);
            if (link == null) {
                close(R.string.bt_error);
                return;
            }
            message(R.string.bt_connecting);
            main.postDelayed(timeout, 15000);
        } catch (SecurityException | IllegalStateException e) {
            close(R.string.bt_error);
        }
    }

    private void message(int id) {
        Toast.makeText(button.getContext(), id, Toast.LENGTH_SHORT).show();
    }

    void close(int reason) {
        stopScan();
        main.removeCallbacksAndMessages(null);
        if (picker != null) picker.dismiss();
        picker = null;
        BluetoothGatt previous = link;
        link = null;
        pending = null;
        connected = false;
        if (button != null && button.getTag() == this) button.setAlpha(0.6f);
        if (previous != null) {
            try {
                previous.close();
            } catch (SecurityException ignored) {
                // Permission was revoked.
            }
            if (listener != null) listener.receive(TimerPackets.Event.DISCONNECTED, 0);
        }
        if (reason != 0 && button != null) message(reason);
    }

    private interface Operation {
        boolean run() throws GeneralSecurityException;
    }

    private void dispatch(BluetoothGatt gatt, Operation operation) {
        main.post(() -> {
            if (link != gatt) return;
            try {
                if (!operation.run()) close(R.string.bt_error);
            } catch (SecurityException | IllegalStateException | GeneralSecurityException e) {
                close(R.string.bt_error);
            }
        });
    }

    @Override public void onConnectionStateChange(BluetoothGatt gatt, int status, int state) {
        dispatch(gatt, () -> {
            if (state == BluetoothProfile.STATE_DISCONNECTED) {
                close(R.string.bt_lost);
                return true;
            }
            return status == 0 && (state != BluetoothProfile.STATE_CONNECTED || gatt.discoverServices());
        });
    }

    private static UUID qiyiChannel(int channel) {
        return UUID.fromString("0000000" + channel + "-0000-1001-8001-00805f9b07d0");
    }

    @Override public void onServicesDiscovered(BluetoothGatt gatt, int status) {
        dispatch(gatt, () -> {
            if (status != 0) return false;
            BluetoothGattService service = gatt.getService(uuid("fff0"));
            BluetoothGattCharacteristic input = service == null ? null : service.getCharacteristic(uuid("fff5"));
            if (input == null) {
                service = gatt.getService(uuid("fd50"));
                if (service == null || service.getCharacteristic(qiyiChannel(1)) == null) return false;
                input = service.getCharacteristic(qiyiChannel(2));
                pending = TimerPackets.greetings(gatt.getDevice().getAddress());
            }
            if (input == null || !gatt.setCharacteristicNotification(input, true)) return false;
            BluetoothGattDescriptor subscription = input.getDescriptor(uuid("2902"));
            return subscription != null && subscription.setValue(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                    && gatt.writeDescriptor(subscription);
        });
    }

    private boolean advance(int status) {
        if (status != 0) return false;
        if (pending != null && !pending.isEmpty()) {
            BluetoothGattCharacteristic output = link.getService(uuid("fd50")).getCharacteristic(qiyiChannel(1));
            output.setWriteType(BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT);
            return output.setValue(pending.remove()) && link.writeCharacteristic(output);
        }
        main.removeCallbacks(timeout);
        // Ask for shorter BLE connection intervals while the external timer is in use.
        link.requestConnectionPriority(BluetoothGatt.CONNECTION_PRIORITY_HIGH);
        connected = true;
        listener.receive(TimerPackets.Event.CONNECTED, 0);
        button.setAlpha(1f);
        message(R.string.bt_connected);
        return true;
    }

    @Override public void onDescriptorWrite(BluetoothGatt gatt, BluetoothGattDescriptor descriptor, int status) {
        dispatch(gatt, () -> advance(status));
    }

    @Override public void onCharacteristicWrite(BluetoothGatt gatt, BluetoothGattCharacteristic output, int status) {
        dispatch(gatt, () -> advance(status));
    }

    @Override public void onCharacteristicChanged(BluetoothGatt gatt, BluetoothGattCharacteristic input) {
        byte[] value = input.getValue();
        if (value == null) return;
        byte[] packet = value.clone();
        dispatch(gatt, () -> {
            if (connected) {
                if (pending == null) packets.gan(packet);
                else packets.qiyi(packet);
            }
            return true;
        });
    }
}
