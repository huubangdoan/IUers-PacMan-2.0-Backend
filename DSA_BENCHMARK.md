# Tóm tắt DSA & Kết quả Benchmark — IUers PacMan 2.0 Backend

## 1. Tóm tắt các Cấu trúc dữ liệu & Thuật toán (DSA) trong project

1. **AVL Tree (`TreeIndex<K, V>`)** — `com.Iuer.Pacman.index.TreeIndex` (dùng bởi `UserIndexService`):
   - Cây tìm kiếm nhị phân tự cân bằng (AVL) với 4 phép xoay (LL, RR, LR, RL) và `ReentrantReadWriteLock` cho phép đọc đồng thời an toàn thread.
   - Dùng làm in-memory index tra cứu nhanh `User` theo `username` (`insert`, `find`, `erase`, `size`).

2. **BFS Flood Fill trên lưới 2D (`MapValidator`)** — `com.Iuer.Pacman.game.map.MapValidator`:
   - Duyệt đồ thị lưới 2D (`int[][] grid`) bằng hàng đợi `ArrayDeque<int[]>` và mảng đánh dấu `boolean[][] seen` (tối đa `64x64`).
   - Chạy 2 lượt BFS (`reachAll` và `reachSafe`) để đảm bảo không có ô bị cô lập và mọi dot đều ăn được mà không phải đi qua ô chết (`Tiles.DEATH`).

3. **Hash Table / Catalog Lookup (`LinkedHashMap`, `HashSet`, `ConcurrentHashMap`)**:
   - `SkinCatalog`: dùng `LinkedHashMap` (`find(id)` đạt $O(1)$) và Stream filter trên `List` (`byRarity(rarity)` đạt $O(n)$).
   - `MapRegistry`: dùng `LinkedHashMap` lưu map/mode (`findMap`, `findMode` đạt $O(1)$).
   - `PlayerState`: dùng `ConcurrentHashMap.newKeySet()` theo dõi dot đã ăn (`collected`), `HashMap` lưu hiệu ứng trái cây (`fruitEffects`).
   - `GachaEngine`: dùng `HashSet` kiểm tra trùng skin (`!owned.add(...)`) kết hợp random theo tỉ lệ và cơ chế pity.

4. **Sliding Window Rate Limiter (`LoginAttemptService`)** — `com.Iuer.Pacman.security.LoginAttemptService`:
   - Kết hợp `ConcurrentHashMap<String, Deque<Long>>` và `ArrayDeque` lưu timestamp các lần đăng nhập sai trong cửa sổ 15 phút, dọn các phần tử hết hạn ở đầu hàng đợi (`pollFirst`).

5. **Token Bucket Rate Limiter (`MoveRateLimiter`)** — `com.Iuer.Pacman.game.MoveRateLimiter`:
   - Giới hạn tốc độ di chuyển theo thời gian thực (`System.nanoTime()`), nạp token theo `refillPerSecond * speedMultiplier` và giới hạn `capacity`.

6. **Scan lưới & Top-N Leaderboard (`GameEventService`, `LeaderboardService`)**:
   - `GameEventService.teleport`: quét lưới $R \times C$ thu thập các ô `Tiles.FLOOR` rồi chọn ngẫu nhiên ($O(R \times C)$).
   - `LeaderboardService`: truy vấn Top-N từ DB kết hợp `Collectors.toMap` ghép username theo `UUID` ($O(k)$ với $k$ là `limit`).

## 2. Bảng kết quả Benchmark

> Benchmark chạy bằng JUnit (`DsaBenchmarkTest`) trên JVM hiện tại với warmup trước khi đo bằng `System.nanoTime()`.

| Tên DSA | Time Complexity | Số mẫu | Thời gian chạy thực tế | So sánh giữa các method với nhau |
| --- | --- | ---: | ---: | --- |
| TreeIndex (AVL) - insert | `O(log n)` | 20,000 | 60.810 ms (3040.5 ns/op) | 2.25x chậm hơn `find`; 2.80x so với `TreeMap.put` |
| TreeIndex (AVL) - find | `O(log n)` | 20,000 | 26.981 ms (1349.0 ns/op) | Nhanh nhất trong `TreeIndex`; 8.60x so với `HashMap.get` |
| TreeIndex (AVL) - erase | `O(log n)` | 20,000 | 23.325 ms (1166.2 ns/op) | 0.86x chậm hơn `find`; 0.38x so với `insert` |
| TreeMap (Red-Black, baseline) - get | `O(log n)` | 20,000 | 16.655 ms (832.8 ns/op) | 0.62x so với `TreeIndex.find` (không lock) |
| HashMap (baseline) - get | `O(1) avg` | 20,000 | 3.137 ms (156.9 ns/op) | 8.60x nhanh hơn `TreeIndex.find` (không lock, không sort) |
| MapValidator.check (2x BFS Flood Fill, 21x21) | `O(R * C)` | 1,000 | 79.381 ms (79380.6 ns/op) | 6.87x nhanh hơn bản 64x64 |
| MapValidator.check (2x BFS Flood Fill, 64x64) | `O(R * C)` | 1,000 | 545.505 ms (545505.0 ns/op) | 211.84x chậm hơn `GameMap.dotCount` (do 2 lần BFS + ArrayDeque) |
| GameMap.dotCount (Linear Scan, 64x64) | `O(R * C)` | 1,000 | 2.575 ms (2575.1 ns/op) | Nhanh hơn `MapValidator.check` vì chỉ duyệt mảng 1 lần |
| SkinCatalog.find (LinkedHashMap) | `O(1)` | 50,000 | 6.516 ms (130.3 ns/op) | 10.29x nhanh hơn `byRarity` |
| SkinCatalog.byRarity (Stream filter) | `O(n)` | 50,000 | 67.078 ms (1341.6 ns/op) | 10.29x chậm hơn `find` (duyệt 30 skin + tạo List) |
| MapRegistry.findMap (LinkedHashMap) | `O(1)` | 50,000 | 5.298 ms (106.0 ns/op) | Tương đương `SkinCatalog.find` (0.81x so với `SkinCatalog.find`) |
| LoginAttemptService.loginFailed (Sliding Window Deque) | `O(1) amortized` | 50,000 | 17.715 ms (354.3 ns/op) | 1.65x so với `isBlocked` |
| LoginAttemptService.isBlocked (Sliding Window Deque) | `O(1) amortized` | 50,000 | 10.767 ms (215.3 ns/op) | Nhanh hơn `loginFailed`; 1.34x so với `loginSucceeded` |
| LoginAttemptService.loginSucceeded (ConcurrentHashMap.remove) | `O(1)` | 50,000 | 8.025 ms (160.5 ns/op) | Nhanh nhất trong 3 method của `LoginAttemptService` |
| MoveRateLimiter.tryConsume (Token Bucket) | `O(1)` | 100,000 | 5.061 ms (50.6 ns/op) | Phép tính số học O(1) + `synchronized`, nhanh hơn thao tác Deque của `LoginAttemptService` |
| GachaEngine.roll(1) (HashSet + RNG) | `O(k * S)` | 5,000 | 10.009 ms (2001.8 ns/op) | Baseline 1 lần roll (k=1, S=30 skin) |
| GachaEngine.roll(10) (HashSet + RNG + Pity) | `O(k * S)` | 5,000 | 40.997 ms (8199.3 ns/op) | 4.10x chậm hơn `roll(1)` (k=10) |
| GachaEngine.roll(100) (HashSet + RNG + Pity) | `O(k * S)` | 5,000 | 385.336 ms (77067.1 ns/op) | 9.40x chậm hơn `roll(10)` (tỉ lệ tuyến tính theo k) |

## 3. Nhận xét so sánh giữa các method

- **`TreeIndex` (`find` vs `insert` vs `erase`)**: `find` nhanh hơn `insert` và `erase` vì chỉ dùng `readLock` và không phải cập nhật chiều cao hay xoay cây cân bằng; so với `HashMap.get` ($O(1)$), `TreeIndex.find` chậm hơn do duyệt cây $O(\log n)$ và chi phí `ReentrantReadWriteLock`.
- **`MapValidator.check` vs `GameMap.dotCount`**: Cả hai đều có độ phức tạp $O(R \times C)$, nhưng `MapValidator.check` chậm hơn đáng kể vì duyệt lưới kiểm tra điều kiện và chạy 2 lần BFS bằng `ArrayDeque`.
- **`SkinCatalog.find` vs `SkinCatalog.byRarity`**: `find` tra cứu `LinkedHashMap` trong $O(1)$ nên nhanh hơn rõ rệt so với `byRarity` ($O(n)$ duyệt toàn bộ danh sách và cấp phát `List` mới).
- **`LoginAttemptService` (`loginSucceeded` vs `isBlocked` vs `loginFailed`)**: `loginSucceeded` nhanh nhất vì chỉ gọi `ConcurrentHashMap.remove`; `isBlocked` và `loginFailed` cần khóa `Deque` cục bộ để dọn cửa sổ trượt.
- **`GachaEngine.roll(1)` vs `roll(10)` vs `roll(100)`**: Thời gian chạy tăng gần như tuyến tính theo số lượt roll $k$ (chi phí mỗi lượt bị ảnh hưởng bởi `SkinCatalog.byRarity`).
