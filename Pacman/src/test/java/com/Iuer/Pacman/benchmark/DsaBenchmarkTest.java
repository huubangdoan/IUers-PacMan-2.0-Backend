package com.Iuer.Pacman.benchmark;

import com.Iuer.Pacman.domain.gacha.GachaEngine;
import com.Iuer.Pacman.domain.gacha.Rarity;
import com.Iuer.Pacman.domain.gacha.SkinCatalog;
import com.Iuer.Pacman.domain.game.MoveRateLimiter;
import com.Iuer.Pacman.domain.game.map.ClassicMap;
import com.Iuer.Pacman.domain.game.map.GameMap;
import com.Iuer.Pacman.domain.game.map.GhostSpawn;
import com.Iuer.Pacman.domain.game.map.MapRegistry;
import com.Iuer.Pacman.domain.game.map.MapValidator;
import com.Iuer.Pacman.domain.index.TreeIndex;
import com.Iuer.Pacman.security.LoginAttemptService;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertTrue;

class DsaBenchmarkTest {

    private record BenchRow(
            String dsaName,
            String complexity,
            int samples,
            long totalNanos,
            String comparison
    ) {
        String formattedTime() {
            double totalMs = totalNanos / 1_000_000.0;
            double avgNs = (double) totalNanos / samples;
            return String.format(Locale.US, "%.3f ms (%.1f ns/op)", totalMs, avgNs);
        }
    }

    private static volatile long blackhole;

    @Test
    void runBenchmarksAndExportMarkdown() throws IOException {
        List<BenchRow> rows = new ArrayList<>();

        // 1. TreeIndex (AVL Tree) vs TreeMap vs HashMap
        int nTree = 20_000;
        String[] keys = new String[nTree];
        for (int i = 0; i < nTree; i++) {
            keys[i] = "user_" + ((i * 7919) % nTree) + "_" + i;
        }

        // Warmup
        TreeIndex<String, Integer> warmupTree = new TreeIndex<>();
        for (int i = 0; i < 2_000; i++) warmupTree.insert(keys[i], i);
        for (int i = 0; i < 2_000; i++) blackhole += warmupTree.find(keys[i]);
        for (int i = 0; i < 2_000; i++) warmupTree.erase(keys[i]);

        TreeIndex<String, Integer> avl = new TreeIndex<>();
        long tAvlInsert = measure(() -> {
            for (int i = 0; i < nTree; i++) avl.insert(keys[i], i);
        });
        long tAvlFind = measure(() -> {
            long sum = 0;
            for (int i = 0; i < nTree; i++) {
                Integer v = avl.find(keys[i]);
                if (v != null) sum += v;
            }
            blackhole = sum;
        });
        long tAvlErase = measure(() -> {
            for (int i = 0; i < nTree; i++) avl.erase(keys[i]);
        });

        TreeMap<String, Integer> rbTree = new TreeMap<>();
        long tRbInsert = measure(() -> {
            for (int i = 0; i < nTree; i++) rbTree.put(keys[i], i);
        });
        long tRbFind = measure(() -> {
            long sum = 0;
            for (int i = 0; i < nTree; i++) {
                Integer v = rbTree.get(keys[i]);
                if (v != null) sum += v;
            }
            blackhole = sum;
        });

        Map<String, Integer> hashMap = new HashMap<>();
        long tHashInsert = measure(() -> {
            for (int i = 0; i < nTree; i++) hashMap.put(keys[i], i);
        });
        long tHashFind = measure(() -> {
            long sum = 0;
            for (int i = 0; i < nTree; i++) {
                Integer v = hashMap.get(keys[i]);
                if (v != null) sum += v;
            }
            blackhole = sum;
        });

        rows.add(new BenchRow("TreeIndex (AVL) - insert", "O(log n)", nTree, tAvlInsert,
                ratio(tAvlInsert, tAvlFind, "chậm hơn `find`") + "; " + ratio(tAvlInsert, tRbInsert, "so với `TreeMap.put`")));
        rows.add(new BenchRow("TreeIndex (AVL) - find", "O(log n)", nTree, tAvlFind,
                "Nhanh nhất trong `TreeIndex`; " + ratio(tAvlFind, tHashFind, "so với `HashMap.get`")));
        rows.add(new BenchRow("TreeIndex (AVL) - erase", "O(log n)", nTree, tAvlErase,
                ratio(tAvlErase, tAvlFind, "chậm hơn `find`") + "; " + ratio(tAvlErase, tAvlInsert, "so với `insert`")));
        rows.add(new BenchRow("TreeMap (Red-Black, baseline) - get", "O(log n)", nTree, tRbFind,
                ratio(tRbFind, tAvlFind, "so với `TreeIndex.find` (không lock)")));
        rows.add(new BenchRow("HashMap (baseline) - get", "O(1) avg", nTree, tHashFind,
                ratio(tAvlFind, tHashFind, "nhanh hơn `TreeIndex.find`") + " (không lock, không sort)"));

        // 2. MapValidator BFS Flood Fill vs GameMap.dotCount
        GameMap classicMap = ClassicMap.create();
        GameMap largeMap = createSyntheticMap(MapValidator.MAX_SIZE, MapValidator.MAX_SIZE);
        int nMap = 1_000;

        for (int i = 0; i < 100; i++) {
            MapValidator.check(classicMap);
            blackhole += classicMap.dotCount();
        }

        long tCheckClassic = measure(() -> {
            int s = 0;
            for (int i = 0; i < nMap; i++) s += MapValidator.check(classicMap).size();
            blackhole = s;
        });
        long tCheckLarge = measure(() -> {
            int s = 0;
            for (int i = 0; i < nMap; i++) s += MapValidator.check(largeMap).size();
            blackhole = s;
        });
        long tDotCountLarge = measure(() -> {
            int s = 0;
            for (int i = 0; i < nMap; i++) s += largeMap.dotCount();
            blackhole = s;
        });

        rows.add(new BenchRow("MapValidator.check (2x BFS Flood Fill, 21x21)", "O(R * C)", nMap, tCheckClassic,
                ratio(tCheckLarge, tCheckClassic, "nhanh hơn bản 64x64")));
        rows.add(new BenchRow("MapValidator.check (2x BFS Flood Fill, 64x64)", "O(R * C)", nMap, tCheckLarge,
                ratio(tCheckLarge, tDotCountLarge, "chậm hơn `GameMap.dotCount` (do 2 lần BFS + ArrayDeque)")));
        rows.add(new BenchRow("GameMap.dotCount (Linear Scan, 64x64)", "O(R * C)", nMap, tDotCountLarge,
                "Nhanh hơn `MapValidator.check` vì chỉ duyệt mảng 1 lần"));

        // 3. SkinCatalog & MapRegistry (Hash lookup vs Linear filter)
        int nLookup = 50_000;
        for (int i = 0; i < 5_000; i++) {
            SkinCatalog.find("thanos");
            SkinCatalog.byRarity(Rarity.RARE);
            MapRegistry.findMap("classic");
        }

        long tSkinFind = measure(() -> {
            int s = 0;
            for (int i = 0; i < nLookup; i++) {
                if (SkinCatalog.find("thanos").isPresent()) s++;
            }
            blackhole = s;
        });
        long tSkinByRarity = measure(() -> {
            int s = 0;
            for (int i = 0; i < nLookup; i++) {
                s += SkinCatalog.byRarity(Rarity.RARE).size();
            }
            blackhole = s;
        });
        long tMapFind = measure(() -> {
            int s = 0;
            for (int i = 0; i < nLookup; i++) {
                s += MapRegistry.findMap("classic").pointsPerDot();
            }
            blackhole = s;
        });

        rows.add(new BenchRow("SkinCatalog.find (LinkedHashMap)", "O(1)", nLookup, tSkinFind,
                ratio(tSkinByRarity, tSkinFind, "nhanh hơn `byRarity`")));
        rows.add(new BenchRow("SkinCatalog.byRarity (Stream filter)", "O(n)", nLookup, tSkinByRarity,
                ratio(tSkinByRarity, tSkinFind, "chậm hơn `find` (duyệt 30 skin + tạo List)")));
        rows.add(new BenchRow("MapRegistry.findMap (LinkedHashMap)", "O(1)", nLookup, tMapFind,
                "Tương đương `SkinCatalog.find` (" + ratio(tMapFind, tSkinFind, "so với `SkinCatalog.find`") + ")"));

        // 4. Sliding Window Rate Limiter (LoginAttemptService)
        int nLogin = 50_000;
        LoginAttemptService loginService = new LoginAttemptService();
        for (int i = 0; i < 2_000; i++) {
            String k = "warm_" + (i % 100);
            loginService.loginFailed(k);
            loginService.isBlocked(k);
            loginService.loginSucceeded(k);
        }

        long tLoginFailed = measure(() -> {
            for (int i = 0; i < nLogin; i++) {
                loginService.loginFailed("u_" + (i % 1_000));
            }
        });
        long tIsBlocked = measure(() -> {
            int blocked = 0;
            for (int i = 0; i < nLogin; i++) {
                if (loginService.isBlocked("u_" + (i % 1_000))) blocked++;
            }
            blackhole = blocked;
        });
        long tLoginSucceeded = measure(() -> {
            for (int i = 0; i < nLogin; i++) {
                loginService.loginSucceeded("u_" + (i % 1_000));
            }
        });

        rows.add(new BenchRow("LoginAttemptService.loginFailed (Sliding Window Deque)", "O(1) amortized", nLogin, tLoginFailed,
                ratio(tLoginFailed, tIsBlocked, "so với `isBlocked`")));
        rows.add(new BenchRow("LoginAttemptService.isBlocked (Sliding Window Deque)", "O(1) amortized", nLogin, tIsBlocked,
                "Nhanh hơn `loginFailed`; " + ratio(tIsBlocked, tLoginSucceeded, "so với `loginSucceeded`")));
        rows.add(new BenchRow("LoginAttemptService.loginSucceeded (ConcurrentHashMap.remove)", "O(1)", nLogin, tLoginSucceeded,
                "Nhanh nhất trong 3 method của `LoginAttemptService`"));

        // 5. Token Bucket Rate Limiter (MoveRateLimiter)
        int nMove = 100_000;
        MoveRateLimiter limiter = new MoveRateLimiter(10.0, 5, 0L);
        for (int i = 0; i < 5_000; i++) limiter.tryConsume(i * 100_000_000L, 1.0);
        long tTokenBucket = measure(() -> {
            int ok = 0;
            for (int i = 0; i < nMove; i++) {
                if (limiter.tryConsume(i * 100_000_000L, 1.5)) ok++;
            }
            blackhole = ok;
        });
        rows.add(new BenchRow("MoveRateLimiter.tryConsume (Token Bucket)", "O(1)", nMove, tTokenBucket,
                "Phép tính số học O(1) + `synchronized`, nhanh hơn thao tác Deque của `LoginAttemptService`"));

        // 6. GachaEngine.roll (HashSet dedup + weighted RNG)
        GachaEngine gacha = new GachaEngine();
        Random rng = new Random(42);
        Set<String> owned = Set.of("black", "blue", "fire");
        int nGacha = 5_000;

        for (int i = 0; i < 500; i++) {
            blackhole += gacha.roll(1, owned, rng).size();
            blackhole += gacha.roll(10, owned, rng).size();
        }

        long tRoll1 = measure(() -> {
            int s = 0;
            for (int i = 0; i < nGacha; i++) s += gacha.roll(1, owned, rng).size();
            blackhole = s;
        });
        long tRoll10 = measure(() -> {
            int s = 0;
            for (int i = 0; i < nGacha; i++) s += gacha.roll(10, owned, rng).size();
            blackhole = s;
        });
        long tRoll100 = measure(() -> {
            int s = 0;
            for (int i = 0; i < nGacha; i++) s += gacha.roll(100, owned, rng).size();
            blackhole = s;
        });

        rows.add(new BenchRow("GachaEngine.roll(1) (HashSet + RNG)", "O(k * S)", nGacha, tRoll1,
                "Baseline 1 lần roll (k=1, S=30 skin)"));
        rows.add(new BenchRow("GachaEngine.roll(10) (HashSet + RNG + Pity)", "O(k * S)", nGacha, tRoll10,
                ratio(tRoll10, tRoll1, "chậm hơn `roll(1)`") + " (k=10)"));
        rows.add(new BenchRow("GachaEngine.roll(100) (HashSet + RNG + Pity)", "O(k * S)", nGacha, tRoll100,
                ratio(tRoll100, tRoll10, "chậm hơn `roll(10)`") + " (tỉ lệ tuyến tính theo k)"));

        // Write Markdown report to repo root
        Path outPath = resolveOutputPath();
        String markdown = buildMarkdown(rows);
        Files.writeString(outPath, markdown, StandardCharsets.UTF_8);
        System.out.println("Benchmark report written to: " + outPath);

        assertTrue(Files.exists(outPath));
        assertTrue(Files.size(outPath) > 500);
        for (BenchRow r : rows) {
            assertTrue(r.totalNanos() > 0, r.dsaName() + " must have positive duration");
        }
    }

    public static void main(String[] args) throws IOException {
        new DsaBenchmarkTest().runBenchmarksAndExportMarkdown();
    }

    private static long measure(Runnable task) {
        long start = System.nanoTime();
        task.run();
        return System.nanoTime() - start;
    }

    private static String ratio(long a, long b, String label) {
        if (b <= 0) return label;
        double r = (double) a / b;
        return String.format(Locale.US, "%.2fx %s", r, label);
    }

    private static GameMap createSyntheticMap(int rows, int cols) {
        int[][] grid = new int[rows][cols];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                boolean border = r == 0 || c == 0 || r == rows - 1 || c == cols - 1;
                grid[r][c] = border ? 1 : 0;
            }
        }
        return new GameMap(
                "bench-64x64",
                "Benchmark 64x64",
                grid,
                1,
                1,
                10,
                List.of(new GhostSpawn(rows - 2, cols - 2, "blinky")),
                Map.of()
        );
    }

    private static Path resolveOutputPath() {
        Path cwd = Path.of("").toAbsolutePath();
        if (cwd.getFileName() != null && "Pacman".equalsIgnoreCase(cwd.getFileName().toString())) {
            return cwd.getParent().resolve("DSA_BENCHMARK.md");
        }
        return cwd.resolve("DSA_BENCHMARK.md");
    }

    private static String buildMarkdown(List<BenchRow> rows) {
        StringBuilder sb = new StringBuilder();
        sb.append("# Tóm tắt DSA & Kết quả Benchmark — IUers PacMan 2.0 Backend\n\n");
        sb.append("## 1. Tóm tắt các Cấu trúc dữ liệu & Thuật toán (DSA) trong project\n\n");
        sb.append("1. **AVL Tree (`TreeIndex<K, V>`)** — `com.Iuer.Pacman.domain.index.TreeIndex` (dùng bởi `UserIndexService`):\n");
        sb.append("   - Cây tìm kiếm nhị phân tự cân bằng (AVL) với 4 phép xoay (LL, RR, LR, RL) và `ReentrantReadWriteLock` cho phép đọc đồng thời an toàn thread.\n");
        sb.append("   - Dùng làm in-memory index tra cứu nhanh `User` theo `username` (`insert`, `find`, `erase`, `size`).\n\n");
        sb.append("2. **BFS Flood Fill trên lưới 2D (`MapValidator`)** — `com.Iuer.Pacman.domain.game.map.MapValidator`:\n");
        sb.append("   - Duyệt đồ thị lưới 2D (`int[][] grid`) bằng hàng đợi `ArrayDeque<int[]>` và mảng đánh dấu `boolean[][] seen` (tối đa `64x64`).\n");
        sb.append("   - Chạy 2 lượt BFS (`reachAll` và `reachSafe`) để đảm bảo không có ô bị cô lập và mọi dot đều ăn được mà không phải đi qua ô chết (`Tiles.DEATH`).\n\n");
        sb.append("3. **Hash Table / Catalog Lookup (`LinkedHashMap`, `HashSet`, `ConcurrentHashMap`)**:\n");
        sb.append("   - `SkinCatalog`: dùng `LinkedHashMap` (`find(id)` đạt $O(1)$) và Stream filter trên `List` (`byRarity(rarity)` đạt $O(n)$).\n");
        sb.append("   - `MapRegistry`: dùng `LinkedHashMap` lưu map/mode (`findMap`, `findMode` đạt $O(1)$).\n");
        sb.append("   - `PlayerState`: dùng `ConcurrentHashMap.newKeySet()` theo dõi dot đã ăn (`collected`), `HashMap` lưu hiệu ứng trái cây (`fruitEffects`).\n");
        sb.append("   - `GachaEngine`: dùng `HashSet` kiểm tra trùng skin (`!owned.add(...)`) kết hợp random theo tỉ lệ và cơ chế pity.\n\n");
        sb.append("4. **Sliding Window Rate Limiter (`LoginAttemptService`)** — `com.Iuer.Pacman.security.LoginAttemptService`:\n");
        sb.append("   - Kết hợp `ConcurrentHashMap<String, Deque<Long>>` và `ArrayDeque` lưu timestamp các lần đăng nhập sai trong cửa sổ 15 phút, dọn các phần tử hết hạn ở đầu hàng đợi (`pollFirst`).\n\n");
        sb.append("5. **Token Bucket Rate Limiter (`MoveRateLimiter`)** — `com.Iuer.Pacman.domain.game.MoveRateLimiter`:\n");
        sb.append("   - Giới hạn tốc độ di chuyển theo thời gian thực (`System.nanoTime()`), nạp token theo `refillPerSecond * speedMultiplier` và giới hạn `capacity`.\n\n");
        sb.append("6. **Scan lưới & Top-N Leaderboard (`GameEventService`, `LeaderboardService`)**:\n");
        sb.append("   - `GameEventService.teleport`: quét lưới $R \\times C$ thu thập các ô `Tiles.FLOOR` rồi chọn ngẫu nhiên ($O(R \\times C)$).\n");
        sb.append("   - `LeaderboardService`: truy vấn Top-N từ DB kết hợp `Collectors.toMap` ghép username theo `UUID` ($O(k)$ với $k$ là `limit`).\n\n");

        sb.append("## 2. Bảng kết quả Benchmark\n\n");
        sb.append("> Benchmark chạy bằng JUnit (`DsaBenchmarkTest`) trên JVM hiện tại với warmup trước khi đo bằng `System.nanoTime()`.\n\n");
        sb.append("| Tên DSA | Time Complexity | Số mẫu | Thời gian chạy thực tế | So sánh giữa các method với nhau |\n");
        sb.append("| --- | --- | ---: | ---: | --- |\n");
        for (BenchRow r : rows) {
            sb.append("| ").append(r.dsaName())
              .append(" | `").append(r.complexity()).append("`")
              .append(" | ").append(String.format(Locale.US, "%,d", r.samples()))
              .append(" | ").append(r.formattedTime())
              .append(" | ").append(r.comparison())
              .append(" |\n");
        }

        sb.append("\n## 3. Nhận xét so sánh giữa các method\n\n");
        sb.append("- **`TreeIndex` (`find` vs `insert` vs `erase`)**: `find` nhanh hơn `insert` và `erase` vì chỉ dùng `readLock` và không phải cập nhật chiều cao hay xoay cây cân bằng; so với `HashMap.get` ($O(1)$), `TreeIndex.find` chậm hơn do duyệt cây $O(\\log n)$ và chi phí `ReentrantReadWriteLock`.\n");
        sb.append("- **`MapValidator.check` vs `GameMap.dotCount`**: Cả hai đều có độ phức tạp $O(R \\times C)$, nhưng `MapValidator.check` chậm hơn đáng kể vì duyệt lưới kiểm tra điều kiện và chạy 2 lần BFS bằng `ArrayDeque`.\n");
        sb.append("- **`SkinCatalog.find` vs `SkinCatalog.byRarity`**: `find` tra cứu `LinkedHashMap` trong $O(1)$ nên nhanh hơn rõ rệt so với `byRarity` ($O(n)$ duyệt toàn bộ danh sách và cấp phát `List` mới).\n");
        sb.append("- **`LoginAttemptService` (`loginSucceeded` vs `isBlocked` vs `loginFailed`)**: `loginSucceeded` nhanh nhất vì chỉ gọi `ConcurrentHashMap.remove`; `isBlocked` và `loginFailed` cần khóa `Deque` cục bộ để dọn cửa sổ trượt.\n");
        sb.append("- **`GachaEngine.roll(1)` vs `roll(10)` vs `roll(100)`**: Thời gian chạy tăng gần như tuyến tính theo số lượt roll $k$ (chi phí mỗi lượt bị ảnh hưởng bởi `SkinCatalog.byRarity`).\n");
        return sb.toString();
    }
}
