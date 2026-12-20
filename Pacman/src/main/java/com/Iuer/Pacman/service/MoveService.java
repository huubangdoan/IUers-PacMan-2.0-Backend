package com.Iuer.Pacman.service;

import com.Iuer.Pacman.domain.game.Direction;
import com.Iuer.Pacman.domain.game.MoveRequest;
import com.Iuer.Pacman.domain.game.MoveResult;
import com.Iuer.Pacman.domain.game.PlayerState;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.function.LongSupplier;

@Service
public class MoveService {
    private final LongSupplier nanoClock;

    public MoveService() {
        this(System::nanoTime);
    }

    // Có tham số đồng hồ để test được
    public MoveService(LongSupplier nanoClock) {
        this.nanoClock = nanoClock;
    }

    public MoveResult process(PlayerState player, MoveRequest request) {
        synchronized (player) {
            long nowNanos = nanoClock.getAsLong();
            player.expireRandomEventIfNeeded(nowNanos);
            Direction direction = Direction.fromName(request.direction());

            boolean accepted = request.sequence() == player.sequence() + 1
                    && direction != null
                    && request.row() == player.row() + direction.rowDelta()
                    && request.col() == player.col() + direction.colDelta()
                    && isOpen(player, request.row(), request.col(), nowNanos)
                    && player.moveLimiter().tryConsume(
                            nowNanos,
                            (player.hasFruitEffect("chilli", nowNanos) ? 1.5 : 1.0)
                                    * (player.hasRandomSpeedBoost(nowNanos) ? 2.0 : 1.0)
                    );

            player.advanceSequenceTo(request.sequence());
            PlayerState.FruitPickup pickedFruit = null;
            if (accepted) {
                player.moveTo(request.row(), request.col());
                pickedFruit = player.collectFruitAt(request.row(), request.col(), nowNanos);
            }
            player.processRandomEvents(nowNanos, pickedFruit != null);
            if (pickedFruit != null) player.replaceFruitAfterPickup();

            return new MoveResult(
                    accepted,
                    request.sequence(),
                    player.row(),
                    player.col(),
                    player.score(),
                    List.copyOf(player.collected()),
                    player.fruits(),
                    player.activeFruitEffects(nowNanos),
                    pickedFruit,
                    player.activeRandomEvent(nowNanos),
                    player.nextRandomEventAt(nowNanos)
            );
        }
    }

    private boolean isOpen(PlayerState player, int row, int col, long nowNanos) {
        if (!player.map().inBounds(row, col)) {
            return false;
        }
        // Ô đường và ô chaos (7/8/9) đều đi vào được; hiệu ứng của ô chaos do luật gameplay xử lý
        if (player.map().isWalkable(row, col)) {
            return true;
        }

        return player.hasWallHack(nowNanos);
    }
}