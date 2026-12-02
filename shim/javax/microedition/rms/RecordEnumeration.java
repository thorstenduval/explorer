package javax.microedition.rms;
public interface RecordEnumeration {
    int nextRecordId() throws InvalidRecordIDException, RecordStoreException;
    boolean hasNextElement();
    void destroy();
}
