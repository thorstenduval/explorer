package javax.microedition.rms;
import java.io.*;
import java.util.*;
// Java SE shim of the MIDP record store: one file <name>.rms per store in the save directory
// (-Doe.saves=<dir>, default ~/Documents/Explorer/saves), rewritten on every change. Record ids start at 1 and are never reused.
public class RecordStore {
    private static File dir() { File d = new File(System.getProperty("oe.saves", System.getProperty("user.home") + File.separator + "Documents" + File.separator + "Explorer" + File.separator + "saves")); d.mkdirs(); return d; }
    private static File file(String name) { return new File(dir(), name + ".rms"); }
    private final String name;
    private final TreeMap<Integer, byte[]> records = new TreeMap<>();
    private int nextId = 1;
    private boolean open = true;

    private RecordStore(String name) { this.name = name; }

    public static synchronized RecordStore openRecordStore(String name, boolean create) throws RecordStoreException {
        File f = file(name);
        RecordStore rs = new RecordStore(name);
        if (f.exists()) {
            try (DataInputStream in = new DataInputStream(new BufferedInputStream(new FileInputStream(f)))) {
                rs.nextId = in.readInt();
                int n = in.readInt();
                for (int i = 0; i < n; i++) {
                    int id = in.readInt();
                    byte[] d = new byte[in.readInt()];
                    in.readFully(d);
                    rs.records.put(id, d);
                }
            } catch (IOException e) { throw new RecordStoreException(e.toString()); }
        } else if (create) {
            rs.flush();
        } else {
            throw new RecordStoreNotFoundException(name);
        }
        return rs;
    }
    public static synchronized void deleteRecordStore(String name) throws RecordStoreException {
        File f = file(name);
        if (!f.exists()) throw new RecordStoreNotFoundException(name);
        if (!f.delete()) throw new RecordStoreException("cannot delete " + name);
    }
    public static synchronized String[] listRecordStores() {
        String[] files = dir().list((d, n) -> n.endsWith(".rms"));
        if (files == null || files.length == 0) return null;
        String[] r = new String[files.length];
        for (int i = 0; i < r.length; i++) r[i] = files[i].substring(0, files[i].length() - 4);
        return r;
    }
    private void check() throws RecordStoreNotOpenException { if (!open) throw new RecordStoreNotOpenException(name); }
    private void flush() throws RecordStoreException {
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(file(name))))) {
            out.writeInt(nextId);
            out.writeInt(records.size());
            for (Map.Entry<Integer, byte[]> e : records.entrySet()) {
                out.writeInt(e.getKey());
                out.writeInt(e.getValue().length);
                out.write(e.getValue());
            }
        } catch (IOException e) { throw new RecordStoreException(e.toString()); }
    }
    public synchronized void closeRecordStore() throws RecordStoreException { check(); open = false; }
    public synchronized int addRecord(byte[] d, int off, int n) throws RecordStoreException {
        check();
        int id = nextId++;
        records.put(id, Arrays.copyOfRange(d, off, off + n));
        flush();
        return id;
    }
    public synchronized void setRecord(int id, byte[] d, int off, int n) throws RecordStoreException {
        check();
        if (!records.containsKey(id)) throw new InvalidRecordIDException();
        records.put(id, Arrays.copyOfRange(d, off, off + n));
        flush();
    }
    public synchronized byte[] getRecord(int id) throws RecordStoreException {
        check();
        byte[] d = records.get(id);
        if (d == null) throw new InvalidRecordIDException();
        return d.clone();
    }
    public synchronized int getNumRecords() throws RecordStoreException { check(); return records.size(); }
    public synchronized RecordEnumeration enumerateRecords(RecordFilter f, RecordComparator c, boolean keep) throws RecordStoreException {
        check();
        List<Integer> ids = new ArrayList<>();
        for (Map.Entry<Integer, byte[]> e : records.entrySet())
            if (f == null || f.matches(e.getValue())) ids.add(e.getKey());
        if (c != null) ids.sort((a, b) -> c.compare(records.get(a), records.get(b)));
        final Iterator<Integer> it = ids.iterator();
        return new RecordEnumeration() {
            public boolean hasNextElement() { return it.hasNext(); }
            public int nextRecordId() throws RecordStoreException {
                if (!it.hasNext()) throw new InvalidRecordIDException();
                return it.next();
            }
            public void destroy() {}
        };
    }
}
