package ytrag;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.Callable;

/**
 * Small helpers shared across the package.
 */
public class util {

    private static final List<String[]> PROBE_HOSTS = List.of(
        new String[]{"www.youtube.com", "443"},
        new String[]{"1.1.1.1", "53"},
        new String[]{"8.8.8.8", "53"}
    );

    public static boolean networkUp(int timeoutMs) {
        for (String[] hp : PROBE_HOSTS) {
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(hp[0], Integer.parseInt(hp[1])), timeoutMs);
                return true;
            } catch (Exception ignored) {
            }
        }
        return false;
    }

    public static boolean waitForNetwork(double maxWaitSeconds, double pollSeconds) throws InterruptedException {
        if (networkUp(4000)) {
            return true;
        }
        double waited = 0.0;
        System.out.println("[network] connection lost — pausing until it returns");
        while (waited < maxWaitSeconds) {
            Thread.sleep((long) (pollSeconds * 1000));
            waited += pollSeconds;
            if (networkUp(4000)) {
                System.out.printf("[network] connection restored after %.0f min — resuming%n", waited / 60.0);
                return true;
            }
        }
        return false;
    }

    public static <T> T withRetry(Callable<T> fn, int attempts, double baseDelaySeconds) throws Exception {
        double delay = baseDelaySeconds;
        for (int attempt = 1; attempt <= attempts; attempt++) {
            try {
                return fn.call();
            } catch (Exception exc) {
                if (attempt == attempts) {
                    throw exc;
                }
                if (!networkUp(4000)) {
                    waitForNetwork(6 * 3600, 30.0);
                }
                Thread.sleep((long) (delay * 1000));
                delay = Math.min(delay * 2, 60.0);
            }
        }
        throw new IllegalStateException("Unreachable");
    }
}
