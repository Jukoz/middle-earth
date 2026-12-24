package net.sevenstars.middleearth.features.boardgames;

import java.util.LinkedHashMap;
import java.util.Map;

/** English names and messages for the board games, fed to the generated language file. */
final class BoardGameNames {
    private BoardGameNames() {
    }

    static Map<String, String> all() {
        Map<String, String> m = new LinkedHashMap<>();
        String b = "boardgame.middle-earth.";
        m.put("block.middle-earth.noldorin_kings_board", "Noldorin King's Board");
        m.put("block.middle-earth.cardolan_soldiers_slab", "Cardolan Soldiers' Slab");
        m.put("block.middle-earth.dwarven_sowing_slab", "Dwarven Sowing Slab");
        m.put("block.middle-earth.merels_board", "Merels");
        m.put("block.middle-earth.knucklebones", "Knucklebones");
        m.put("block.middle-earth.board_game_piece", "Game Piece");

        m.put(b + "hint.board", "Use a square to play. Sneak-use with an empty hand to reset.");
        m.put(b + "hint.sowing", "Use one of your pits to sow it. Sneak-use with an empty hand to reset.");
        m.put(b + "hint.knucklebones", "Use to join, then to throw. Sneak-use with an empty hand to reset.");

        m.put(b + "refused.over", "The game is over.");
        m.put(b + "refused.off_board", "Use a square on the board.");
        m.put(b + "refused.stuck", "That piece has no move.");
        m.put(b + "refused.not_yours", "That is not your piece.");
        m.put(b + "refused.pick_first", "Pick up one of your pieces first.");
        m.put(b + "refused.illegal", "That is not a legal move.");
        m.put(b + "refused.remove_enemy", "Mill! Take one of your opponent's men.");
        m.put(b + "refused.in_mill", "That man stands in a mill and cannot be taken.");
        m.put(b + "refused.occupied", "That point is taken.");
        m.put(b + "refused.not_your_pit", "Sow from a pit on your own row.");
        m.put(b + "refused.empty_pit", "That pit is empty.");
        m.put(b + "refused.must_feed", "Your opponent has no counters: you must sow into their row.");
        m.put(b + "not_your_turn", "It is %s's move.");
        m.put(b + "unseated", "the unseated side");

        m.put(b + "reset_hint", "The game is over. Sneak-use with an empty hand to set up a new one.");
        m.put(b + "reset_seated_only", "Only the players at this game can reset it.");
        m.put(b + "reset_confirm", "Sneak-use again within three seconds to reset the game.");
        m.put(b + "reset", "%s set up a new game.");

        m.put(b + "hunt.side.0", "Attackers");
        m.put(b + "hunt.side.1", "Defenders");
        m.put(b + "hunt.captured", "%s takes %s.");
        m.put(b + "hunt.won.0", "The attackers take the king! %s wins.");
        m.put(b + "hunt.won.1", "The king holds out! %s wins.");
        m.put(b + "hunt.draw", "The same position has come round three times: a draw.");

        m.put(b + "soldiers.side.0", "Light");
        m.put(b + "soldiers.side.1", "Dark");
        m.put(b + "soldiers.captured", "%s takes %s.");
        m.put(b + "soldiers.won.0", "Dark is hemmed in! %s wins for light.");
        m.put(b + "soldiers.won.1", "Light is hemmed in! %s wins for dark.");
        m.put(b + "soldiers.draw", "Fifty moves each without a capture: a draw.");

        m.put(b + "sowing.side.0", "Near row");
        m.put(b + "sowing.side.1", "Far row");
        m.put(b + "sowing.captured", "%s captures %s.");
        m.put(b + "sowing.won.0", "%s wins with the near row.");
        m.put(b + "sowing.won.1", "%s wins with the far row.");
        m.put(b + "sowing.draw", "Twenty-four each: a draw.");

        m.put(b + "merels.side.0", "Light");
        m.put(b + "merels.side.1", "Dark");
        m.put(b + "merels.captured", "%s takes a man.");
        m.put(b + "merels.won.0", "%s wins for light.");
        m.put(b + "merels.won.1", "%s wins for dark.");
        m.put(b + "merels.draw", "Fifty moves each without a mill: a draw.");

        m.put(b + "knucklebones.full", "All four seats are taken.");
        m.put(b + "knucklebones.joined", "%s sits down at seat %s.");
        m.put(b + "knucklebones.left", "You give up your seat.");
        m.put(b + "knucklebones.wait_first", "%s throws first.");
        m.put(b + "knucklebones.begun", "This game has begun.");
        m.put(b + "knucklebones.not_your_throw", "It is %s's throw.");
        m.put(b + "knucklebones.threw", "%s throws %s: %s.");
        m.put(b + "knucklebones.threw_named", "%s throws %s (%s): %s.");
        m.put(b + "knucklebones.throw.venus", "Venus");
        m.put(b + "knucklebones.throw.vultures", "Vultures");
        m.put(b + "knucklebones.throw.senio", "Senio");
        m.put(b + "knucklebones.throw.dogs", "Dogs");
        m.put(b + "knucklebones.won", "%s wins with %s!");
        m.put(b + "knucklebones.throw_off", "A tie at the top: throw off, one throw each.");

        m.put(b + "hud.to_move", "%s to move: %s");
        m.put(b + "hud.open_seat", "open seat (move to take it)");
        m.put(b + "hud.selected", "Piece picked up: choose where it goes");
        m.put(b + "hud.reset", "Sneak-use with an empty hand to reset");
        m.put(b + "hud.merels.in_hand", "Men in hand: light %s, dark %s");
        m.put(b + "hud.merels.remove", "Mill! Take an enemy man");
        m.put(b + "hud.sowing.stores", "Captured: near row %s, far row %s");
        m.put(b + "hud.sowing.pit", "This pit holds %s");
        m.put(b + "hud.knucklebones.waiting", "Use to join (%s of 4 seated)");
        m.put(b + "hud.knucklebones.first", "%s throws first");
        m.put(b + "hud.knucklebones.turn", "%s to throw: throw %s of 3, %s this turn");
        m.put(b + "hud.knucklebones.throw_off", "Throw-off: %s to throw");
        m.put(b + "hud.knucklebones.seat", "%s: %s");
        m.put(b + "hud.knucklebones.last", "Last throw: %s");
        return m;
    }
}
