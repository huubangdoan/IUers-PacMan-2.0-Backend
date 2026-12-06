package com.Iuer.Pacman.game;

import com.Iuer.Pacman.service.GameStateService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.function.LongSupplier;

@Service
public class MoveService {
    private final GameStateService gameStateService;
    private final LongSupplier nanoClock;

    @Autowired
    public MoveService(GameStateService gameStateService) {
        this(gameStateService, System::nanoTime);
    }

    // Có tham số đồng hồ để test được
    public MoveService(GameStateService gameStateService, LongSupplier nanoClock) {
        this.gameStateService = gameStateService;
        this.nanoClock = nanoClock;
    }

    public MoveResult process(PlayerState player, MoveRequest request) {
        Direction direction = Direction.fromName(request.direction());

        // Điều kiện được kiểm tra theo đúng thứ tự (dừng sớm) như code gốc,
        // nên Redis chỉ bị gọi khi ô đích là tường và các điều kiện trước đó đã đúng.
        // Kiểm tra tốc độ đặt CUỐI CÙNG: chỉ bước đi hợp lệ mới tốn token.
        boolean accepted = request.sequence() == player.sequence() + 1
                && direction != null
                && request.row() == player.row() + direction.rowDelta()
                && request.col() == player.col() + direction.colDelta()
                && isOpen(player, request.row(), request.col())
                && player.moveLimiter().tryConsume(nanoClock.getAsLong());

        player.advanceSequenceTo(request.sequence());
        if (accepted) {
            player.moveTo(request.row(), request.col());
        }

        return new MoveResult(
                accepted,
                request.sequence(),
                player.row(),
                player.col(),
                player.score(),
                List.copyOf(player.collected())
        );
    }

    private boolean isOpen(PlayerState player, int row, int col) {
        if (!player.map().inBounds(row, col)) {
            return false;
        }
        // Ô đường và ô chaos (7/8/9) đều đi vào được; hiệu ứng của ô chaos do luật gameplay xử lý
        if (player.map().isWalkable(row, col)) {
            return true;
        }

        // Ô tường: chỉ đi được nếu người chơi đang có buff WallHack trong Redis
        try {
            return gameStateService.getState(player.username()).wallHack();
        } catch (Exception e) {
            return false;
        }
    }
}