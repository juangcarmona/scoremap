package scoremap.feature.library;

import android.media.midi.MidiDeviceInfo;
import android.media.midi.MidiManager;
import android.os.Handler;
import java.util.Arrays;
import java.util.List;

/** Compatibility bridge for Android releases before transport-specific MIDI discovery. */
final class LegacyMidiDiscovery {
    private LegacyMidiDiscovery() {}

    static void register(MidiManager manager, MidiManager.DeviceCallback callback, Handler handler) {
        manager.registerDeviceCallback(callback, handler);
    }

    static List<MidiDeviceInfo> devices(MidiManager manager) {
        return Arrays.asList(manager.getDevices());
    }
}
