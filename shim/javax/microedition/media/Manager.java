package javax.microedition.media;
import java.io.IOException;
import java.io.InputStream;
// Java SE shim: MIDI only, played with javax.sound.midi. Set -Doe.mute=true to silence it. The output (SoundFont, other MIDI device) is chosen in MidiOut.
public final class Manager {
    public static Player createPlayer(InputStream s, String type) throws IOException, MediaException {
        if (s == null) throw new IOException("no stream");
        if (Boolean.getBoolean("oe.debug")) System.err.println("[shim] createPlayer " + type);
        return new MidiPlayer(s);
    }

    private static final class MidiPlayer implements Player, javax.sound.midi.MetaEventListener {
        private final javax.sound.midi.Sequence seq;
        private javax.sound.midi.Sequencer sequencer;
        private int state = UNREALIZED, loops = 1;
        private PlayerListener listener;

        MidiPlayer(InputStream s) throws IOException, MediaException {
            try { seq = javax.sound.midi.MidiSystem.getSequence(s); }
            catch (javax.sound.midi.InvalidMidiDataException e) { throw new MediaException(e.toString()); }
        }
        public synchronized void realize() throws MediaException {
            if (state >= REALIZED) return;
            try {
                if (!Boolean.getBoolean("oe.mute")) {
                    javax.sound.midi.Receiver out = MidiOut.get();
                    if (out == null) throw new MediaException("no MIDI output");
                    sequencer = javax.sound.midi.MidiSystem.getSequencer(false);
                    sequencer.open();
                    sequencer.getTransmitter().setReceiver(out);
                    sequencer.setSequence(seq);
                    sequencer.addMetaEventListener(this);
                }
            } catch (Exception e) { sequencer = null; System.err.println("[shim] no MIDI: " + e); e.printStackTrace(); }
            state = REALIZED;
        }
        public synchronized void prefetch() throws MediaException { realize(); if (state < PREFETCHED) state = PREFETCHED; }
        public synchronized void start() throws MediaException {
            prefetch();
            if (sequencer != null) {
                sequencer.setLoopCount(loops < 0 ? javax.sound.midi.Sequencer.LOOP_CONTINUOUSLY : Math.max(loops - 1, 0));
                sequencer.setTickPosition(0);
                sequencer.start();
            }
            state = STARTED;
            if (Boolean.getBoolean("oe.debug")) System.err.println("[shim] player start, sequencer=" + sequencer);
            if (listener != null) listener.playerUpdate(this, PlayerListener.STARTED, null);
        }
        public synchronized void stop() throws MediaException {
            if (sequencer != null && sequencer.isRunning()) { sequencer.stop(); MidiOut.allOff(MidiOut.get()); }
            if (state == STARTED) state = PREFETCHED;
        }
        public synchronized void deallocate() { if (state > REALIZED) state = REALIZED; }
        public synchronized void close() {
            if (sequencer != null) { sequencer.removeMetaEventListener(this); sequencer.close(); sequencer = null; }
            state = CLOSED;
        }
        public synchronized int getState() { return state; }
        public synchronized void setLoopCount(int count) { loops = count; }
        public synchronized void addPlayerListener(PlayerListener l) { listener = l; }
        public Control getControl(String name) { return null; }
        public void meta(javax.sound.midi.MetaMessage m) {
            if (m.getType() == 47) {
                PlayerListener l; synchronized (this) { if (state == STARTED) state = PREFETCHED; l = listener; }
                if (l != null) l.playerUpdate(this, PlayerListener.END_OF_MEDIA, null);
            }
        }
    }
}
