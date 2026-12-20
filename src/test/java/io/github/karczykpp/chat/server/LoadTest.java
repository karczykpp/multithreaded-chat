package io.github.karczykpp.chat.server;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class LoadTest {

    private static final int PAIRS = 100;
    private static final int MESSAGES = 50;

    @Test
    @Timeout(60)
    void shouldDeliverAllMessagesBetween200Clients() throws Exception {
        ChatServer server = TestServer.create();
        server.start();
        List<TestClient> senders = new ArrayList<>();
        List<TestClient> receivers = new ArrayList<>();
        try {
            for (int i = 0; i < PAIRS; i++) {
                senders.add(new TestClient(server.getPort()));
                receivers.add(new TestClient(server.getPort()));
            }
            runAll(8, pair -> {
                login(senders.get(pair), "sender" + pair);
                login(receivers.get(pair), "receiver" + pair);
                return 0;
            });

            long start = System.nanoTime();
            int delivered = runAll(PAIRS, pair -> talk(senders.get(pair), receivers.get(pair), pair));
            long millis = (System.nanoTime() - start) / 1_000_000;
            int threads = ManagementFactory.getThreadMXBean().getThreadCount();
            System.out.println("Delivered " + delivered + " messages in " + millis + " ms, platform threads: " + threads);

            assertEquals(PAIRS * MESSAGES, delivered);
        } finally {
            for (TestClient client : senders) {
                client.close();
            }
            for (TestClient client : receivers) {
                client.close();
            }
            server.stop();
        }
    }

    private interface PairTask {
        int run(int pair) throws Exception;
    }

    private int runAll(int threads, PairTask task) throws Exception {
        try (ExecutorService executor = Executors.newFixedThreadPool(threads)) {
            List<Future<Integer>> results = new ArrayList<>();
            for (int i = 0; i < PAIRS; i++) {
                int pair = i;
                results.add(executor.submit(() -> task.run(pair)));
            }
            int sum = 0;
            for (Future<Integer> result : results) {
                sum += result.get();
            }
            return sum;
        }
    }

    private int talk(TestClient sender, TestClient receiver, int pair) throws Exception {
        int delivered = 0;
        for (int i = 0; i < MESSAGES; i++) {
            sender.send("""
            {"type":"SEND_MESSAGE","payload":{"to":"receiver%d","content":"%d"}}""".formatted(pair, i));
            if (receiver.receive().contains("\"content\":\"" + i + "\"")) {
                delivered++;
            }
        }
        return delivered;
    }

    private void login(TestClient client, String username) throws Exception {
        client.send("""
        {"type":"REGISTER","payload":{"username":"%s","password":"password"}}""".formatted(username));
        client.send("""
        {"type":"LOGIN","payload":{"username":"%s","password":"password"}}""".formatted(username));
    }
}
