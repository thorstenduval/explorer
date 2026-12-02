package javax.microedition.media;
import java.io.File;
import javax.sound.midi.MidiDevice;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.Receiver;
import javax.sound.midi.Soundbank;
import javax.sound.midi.Synthesizer;

// Java SE shim: where the music goes. One output is opened on first use and shared by all players.
//   -Doe.soundfont=<file.sf2>   load this SoundFont into the built-in synthesizer (Gervill) instead of its default sounds.
//                               If not given, "soundfont.sf2" is looked for in the current folder and next to the saves
//                               folder (-Doe.saves, so for the built app: the Explorer folder).
//   -Doe.midiout=<name>         send the music to another MIDI output instead of Gervill, e.g. a software synthesizer
//                               or a hardware device. <name> is part of the device's name (case does not matter);
//                               -Doe.midiout=list prints the devices that exist. The SoundFont is not used then.
final class MidiOut {
    private static Receiver receiver;
    private static boolean opened;

    /** The receiver to play on, or null when nothing can be opened (the caller then plays silently). */
    static synchronized Receiver get() {
        if (opened) return receiver;
        opened = true;
        try {
            String want = System.getProperty("oe.midiout");
            if (want != null && want.equalsIgnoreCase("list")) listDevices();
            else if (want != null && !want.isEmpty()) receiver = external(want);
            if (receiver == null) receiver = builtIn();
        } catch (Exception e) {
            System.err.println("[shim] no MIDI: " + e);
        }
        return receiver;
    }

    private static void listDevices() {
        System.err.println("[shim] MIDI devices (use part of the name with -Doe.midiout=<name>):");
        for (MidiDevice.Info i : MidiSystem.getMidiDeviceInfo())
            System.err.println("[shim]   " + i.getName() + " | " + i.getDescription() + " | " + i.getVendor());
    }

    private static Receiver external(String want) throws Exception {
        for (MidiDevice.Info i : MidiSystem.getMidiDeviceInfo()) {
            if (!i.getName().toLowerCase().contains(want.toLowerCase())) continue;
            MidiDevice d = MidiSystem.getMidiDevice(i);
            if (d.getMaxReceivers() == 0) continue;   // an input only
            d.open();
            System.err.println("[shim] MIDI output: " + i.getName());
            return d.getReceiver();
        }
        System.err.println("[shim] no MIDI output matches \"" + want + "\", using the built-in synthesizer (-Doe.midiout=list shows the devices)");
        return null;
    }

    private static File findSoundFont() {
        String p = System.getProperty("oe.soundfont");
        if (p != null && !p.isEmpty()) return new File(p);
        File f = new File("soundfont.sf2");
        if (f.isFile()) return f;
        String saves = System.getProperty("oe.saves");
        if (saves != null) {
            File parent = new File(saves).getAbsoluteFile().getParentFile();
            if (parent != null && (f = new File(parent, "soundfont.sf2")).isFile()) return f;
        }
        return null;
    }

    private static Receiver builtIn() throws Exception {
        Synthesizer synth = MidiSystem.getSynthesizer();
        synth.open();
        File sf = findSoundFont();
        if (sf != null) {
            try {
                Soundbank bank = MidiSystem.getSoundbank(sf);
                if (synth.isSoundbankSupported(bank)) {
                    synth.unloadAllInstruments(synth.getDefaultSoundbank());
                    synth.loadAllInstruments(bank);
                    System.err.println("[shim] SoundFont: " + sf + " (" + bank.getInstruments().length + " instruments)");
                } else System.err.println("[shim] SoundFont not supported: " + sf);
            } catch (Exception e) {
                System.err.println("[shim] cannot load SoundFont " + sf + ": " + e + " (using the default sounds)");
            }
        }
        if (Boolean.getBoolean("oe.debug")) System.err.println("[shim] synth " + synth.getDeviceInfo() + " latency " + synth.getLatency() + "us, voices " + synth.getMaxPolyphony());
        return synth.getReceiver();
    }

    /** Silences every channel (stop leaves notes hanging otherwise, and the output is shared now). */
    static void allOff(Receiver r) {
        try {
            for (int ch = 0; ch < 16; ch++) {
                r.send(new javax.sound.midi.ShortMessage(javax.sound.midi.ShortMessage.CONTROL_CHANGE, ch, 123, 0), -1);
                r.send(new javax.sound.midi.ShortMessage(javax.sound.midi.ShortMessage.CONTROL_CHANGE, ch, 120, 0), -1);
            }
        } catch (Exception e) { }
    }
}
