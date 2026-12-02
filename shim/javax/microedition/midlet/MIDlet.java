package javax.microedition.midlet;
// Java SE shim of the MIDP 2.0 MIDlet. Application properties come from the jar manifest values below,
// overridable with -Dmidlet.<Name>=value (e.g. -Dmidlet.App-StartupMap=1).
public abstract class MIDlet {
    private static final java.util.Map<String, String> MANIFEST = new java.util.HashMap<>();
    static {
        MANIFEST.put("MIDlet-Name", "Orcs and Elves");
        MANIFEST.put("MIDlet-Version", "1.3.38");
        MANIFEST.put("MIDlet-Vendor", "Electronic Arts");
    }
    protected MIDlet() {}
    protected abstract void startApp() throws MIDletStateChangeException;
    protected abstract void pauseApp();
    protected abstract void destroyApp(boolean unconditional) throws MIDletStateChangeException;
    public final void notifyDestroyed() { System.exit(0); }
    public final String getAppProperty(String key) {
        String v = System.getProperty("midlet." + key);
        return v != null ? v : MANIFEST.get(key);
    }
    public final boolean platformRequest(String url) throws ConnectionNotFoundException {
        System.err.println("[shim] platformRequest " + url);
        return false;
    }
    /** Shim only: the launcher calls startApp through here (it is protected in MIDP). */
    public final void shimStart() throws MIDletStateChangeException { startApp(); }
}
