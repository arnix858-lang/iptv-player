public class LoadLib {
    public static void main(String[] args) {
        try {
            System.load("/storage/emulated/0/Android/data/com.androidharness.app/files/workspace/native-lib/libnative-platform.so");
            System.out.println("Loaded successfully");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
