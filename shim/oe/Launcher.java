package oe;
// Starts the MIDlet named on the command line (default: com.thorstenduval.explorer.App) on the Java SE shim.
public class Launcher {
    public static void main(String[] args) throws Exception {
        String cls = args.length > 0 ? args[0] : "com.thorstenduval.explorer.App";
        javax.microedition.midlet.MIDlet m = (javax.microedition.midlet.MIDlet) Class.forName(cls).getDeclaredConstructor().newInstance();
        m.shimStart();
        // -Doe.keys="<ms>:<key>,..." (key = MIDP key code, e.g. -5 fire, 50 = '2'): types keys, delays are relative to the previous one.
        // -Doe.shots=<dir> -Doe.shotEvery=<ms> -Doe.shotCount=<n>: write numbered PNGs of the screen, then exit.
        final javax.microedition.lcdui.Display disp = javax.microedition.lcdui.Display.getDisplay(m);
        final String keys = System.getProperty("oe.keys");
        Thread typist = new Thread(() -> {
            try {
                if (keys == null) return;
                for (String k : keys.split(",")) {
                    String[] p = k.trim().split(":");
                    Thread.sleep(Long.parseLong(p[0]));
                    javax.microedition.lcdui.ShimAccess.key(disp, Integer.parseInt(p[1]));
                }
            } catch (InterruptedException e) { }
        });
        typist.setDaemon(true);
        typist.start();
        String dir = System.getProperty("oe.shots");
        if (dir != null) {
            new java.io.File(dir).mkdirs();
            long every = Long.getLong("oe.shotEvery", 2000);
            int n = Integer.getInteger("oe.shotCount", 5);
            for (int i = 0; i < n; i++) {
                Thread.sleep(every);
                javax.microedition.lcdui.ShimAccess.snapshot(javax.microedition.lcdui.Display.getDisplay(m),
                    new java.io.File(dir, String.format("shot%03d.png", i)));
            }
            System.exit(0);
        }
    }
}
