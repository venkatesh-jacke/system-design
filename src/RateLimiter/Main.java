package RateLimiter;

import RateLimiter.enums.UserTier;
import RateLimiter.model.User;
import RateLimiter.service.RateLimiterService;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Main {

    /**
     * Simulates multiple requests hitting the Rate Limiter
     * at exactly the same time.
     *
     * Why?
     * In real applications, many users/requests can arrive concurrently.
     * This verifies that our Rate Limiter is thread-safe and
     * does not allow more requests than configured.
     */
    static void checkConcurrency(RateLimiterService rateLimiterService) throws InterruptedException {

        User freeUser1 = new User("user1", UserTier.FREE);

        // Simulate 20 simultaneous requests.
        int threads = 20;

        /*
         * Thread pool containing 20 worker threads.
         * Each thread represents one incoming request.
         */
        ExecutorService executor = Executors.newFixedThreadPool(threads);

        /*
         * CyclicBarrier blocks every thread until all
         * 20 threads have reached this point.
         *
         * This ensures all requests start almost simultaneously,
         * creating real concurrency.
         */
        CyclicBarrier barrier = new CyclicBarrier(threads);

        /*
         * CountDownLatch allows the main thread to wait until
         * every request has completed.
         */
        CountDownLatch latch = new CountDownLatch(threads);

        for (int i = 1; i <= threads; i++) {

            // Capture loop variable for lambda.
            final int reqNum = i;

            executor.submit(() -> {

                try {

                    /*
                     * Wait here until every thread has arrived.
                     *
                     * Once all 20 threads reach this point,
                     * they all continue together.
                     */
                    barrier.await();

                } catch (Exception e) {
                    e.printStackTrace();
                }

                /*
                 * Every thread now tries to access the
                 * Rate Limiter simultaneously.
                 */
                boolean allowed =
                        rateLimiterService.allowRequest(freeUser1);

                System.out.println(
                        Thread.currentThread().getName()
                                + " | Request " + reqNum
                                + " : "
                                + (allowed ? "ALLOWED" : "BLOCKED"));

                /*
                 * Notify that this thread has completed.
                 */
                latch.countDown();
            });
        }

        /*
         * Wait until every thread has finished.
         *
         * Without this, the main method may terminate
         * before background threads complete.
         */
        latch.await();

        // Shut down thread pool.
        executor.shutdown();
    }

    public static void main(String[] args)
            throws InterruptedException {

        RateLimiterService rateLimiterService =
                new RateLimiterService();

        /*
         * Free User
         *
         * Limit:
         * 10 requests / 60 seconds
         */
        User freeUser =
                new User("user1", UserTier.FREE);

        /*
         * Premium User
         *
         * Limit:
         * 100 requests / 60 seconds
         */
        User premiumUser =
                new User("user2", UserTier.PREMIUM);

        /*
         * Uncomment below to test sequential requests.
         *
         * Here requests are sent one after another
         * with 100ms delay.
         */

        System.out.println("=== Free User Requests ===");

        System.out.println("=== Free User Requests ===");
        for (int i = 1; i <= 15; i++) {
            boolean allowed = rateLimiterService.allowRequest(freeUser);
            System.out.println("Request " + i + " for Free User: " + (allowed ? "ALLOWED" : "BLOCKED"));
            Thread.sleep(100); // simulate delay between requests
        }

        System.out.println("\n=== Premium User Requests ===");
        for (int i = 1; i <= 120; i++) {
            boolean allowed = rateLimiterService.allowRequest(premiumUser);
            System.out.println("Request " + i + " for Premium User: " + (allowed ? "ALLOWED" : "BLOCKED"));
            Thread.sleep(100);
        }

        /*
         * Test concurrent requests.
         *
         * All 20 requests hit the Rate Limiter together.
         */
        //checkConcurrency(rateLimiterService);
    }
}