package net.sevenstars.middleearth.features.boardgames.rules;

import java.util.Arrays;
import java.util.random.RandomGenerator;

/**
 * Knucklebones as thrown in the camps of Tol Fuin: four bones, each landing on one of four sides worth 1, 3, 4 or 6.
 * Like real knucklebones the broad sides (3 and 4) come up four times as often as the narrow ones (1 and 6).
 * <ul>
 * <li>Up to four seats, taking turns in seat order. A turn is three throws; points build up and are banked when the
 * turn ends.</li>
 * <li>A throw scores the sum of its sides, except the named throws: Venus (1, 3, 4 and 6) scores 40; Vultures (all
 * four the same, other than 1s) doubles the sum; Senio (exactly one 6) adds 6; Dogs (four 1s) scores nothing, wipes the
 * turn's points and ends the turn.</li>
 * <li>Once a full round ends with someone on 100 or more, the highest score wins. Players tied on top throw off, one
 * throw each, until one throw is best.</li>
 * </ul>
 */
public class KnucklebonesGame {
    public static final int MAX_SEATS = 4, BONES = 4, THROWS_PER_TURN = 3, TARGET = 100;
    public static final int[] SIDES = {1, 3, 4, 6};
    public static final int NONE = -1;
    private static final int VERSION = 1;

    public enum Throw { PLAIN, VENUS, VULTURES, SENIO, DOGS }

    private final boolean[] seated = new boolean[MAX_SEATS];
    private final int[] scores = new int[MAX_SEATS];
    private final int[] faces = new int[BONES];
    private final int[] offScores = new int[MAX_SEATS];
    private boolean started;
    private int current = NONE;
    private int throwsLeft;
    private int turnPoints;
    private int winner = NONE;
    private int throwOff;
    private int lastScore;
    private int lastSeat = NONE;
    private Throw lastThrow = Throw.PLAIN;
    private int throwCount;

    public KnucklebonesGame() {
        reset();
    }

    /** Names a throw of four side values. */
    public static Throw name(int[] sides) {
        int[] s = sides.clone();
        Arrays.sort(s);
        if (s[0] == 1 && s[1] == 3 && s[2] == 4 && s[3] == 6) return Throw.VENUS;
        if (s[0] == s[3]) return s[0] == 1 ? Throw.DOGS : Throw.VULTURES;
        int sixes = 0;
        for (int v : s) if (v == 6) sixes++;
        return sixes == 1 ? Throw.SENIO : Throw.PLAIN;
    }

    /** Points for a throw of four side values. */
    public static int score(int[] sides) {
        int sum = 0;
        for (int v : sides) sum += v;
        return switch (name(sides)) {
            case VENUS -> 40;
            case VULTURES -> sum * 2;
            case SENIO -> sum + 6;
            case DOGS -> 0;
            case PLAIN -> sum;
        };
    }

    /** One bone: 1 and 6 one time in ten each, 3 and 4 four times in ten each. */
    public static int roll(RandomGenerator random) {
        int r = random.nextInt(10);
        return r == 0 ? 1 : r < 5 ? 3 : r < 9 ? 4 : 6;
    }

    public boolean started() {
        return started;
    }

    public boolean seated(int seat) {
        return seated[seat];
    }

    public int seatedCount() {
        int n = 0;
        for (boolean b : seated) if (b) n++;
        return n;
    }

    public int score(int seat) {
        return scores[seat];
    }

    public int current() {
        return current;
    }

    public int throwsLeft() {
        return throwsLeft;
    }

    public int turnPoints() {
        return turnPoints;
    }

    public int winner() {
        return winner;
    }

    public boolean over() {
        return winner != NONE;
    }

    public boolean inThrowOff(int seat) {
        return (throwOff & (1 << seat)) != 0;
    }

    public boolean throwingOff() {
        return throwOff != 0;
    }

    /** The last throw's sides (all 0 before the first throw). */
    public int face(int bone) {
        return faces[bone];
    }

    public Throw lastThrow() {
        return lastThrow;
    }

    public int lastScore() {
        return lastScore;
    }

    public int lastSeat() {
        return lastSeat;
    }

    /** Counts every throw ever made on this game, so clients can tell a new throw from an old one. */
    public int throwCount() {
        return throwCount;
    }

    /** Takes a free seat before the first throw; returns it, or {@link #NONE} if full or already started. */
    public int join() {
        if (started) return NONE;
        for (int s = 0; s < MAX_SEATS; s++) {
            if (!seated[s]) {
                seated[s] = true;
                return s;
            }
        }
        return NONE;
    }

    /** Frees a seat. Before the start it is simply open again; during play its player drops out of the game. */
    public void leave(int seat) {
        if (!seated[seat]) return;
        seated[seat] = false;
        throwOff &= ~(1 << seat);
        if (!started || winner != NONE) return;
        if (seatedCount() == 0) {
            reset();
            return;
        }
        if (seat == current) {
            turnPoints = 0;
            advance();
        }
    }

    /** A throw by the seat whose turn it is (the first throw locks the seats). */
    public void throwBones(RandomGenerator random) {
        if (winner != NONE || (!started && seatedCount() == 0)) return;
        int[] sides = new int[BONES];
        for (int i = 0; i < BONES; i++) sides[i] = roll(random);
        apply(sides);
    }

    /** Applies a throw with known sides; public so tests can drive exact throws. */
    public void apply(int[] sides) {
        if (winner != NONE) return;
        if (!started) {
            if (seatedCount() == 0) return;
            started = true;
            current = nextSeat(NONE);
            throwsLeft = THROWS_PER_TURN;
        }
        if (current == NONE) return;
        System.arraycopy(sides, 0, faces, 0, BONES);
        lastThrow = name(sides);
        lastScore = score(sides);
        lastSeat = current;
        throwCount++;
        if (throwOff != 0) {
            offScores[current] = lastScore;
            advance();
            return;
        }
        if (lastThrow == Throw.DOGS) {
            turnPoints = 0;
            advance();
            return;
        }
        turnPoints += lastScore;
        if (--throwsLeft <= 0) advance();
    }

    /** Ends the current turn: banks its points and moves on, settling the round when it has gone all the way round. */
    private void advance() {
        if (throwOff != 0) {
            int next = nextIn(throwOff, current);
            if (next > current) {
                current = next;
                return;
            }
            settleThrowOff();
            return;
        }
        if (current != NONE && seated[current]) scores[current] += turnPoints;
        turnPoints = 0;
        int next = nextSeat(current);
        if (next <= current) {
            int best = -1;
            for (int s = 0; s < MAX_SEATS; s++) if (seated[s]) best = Math.max(best, scores[s]);
            if (best >= TARGET) {
                int tied = 0;
                for (int s = 0; s < MAX_SEATS; s++) if (seated[s] && scores[s] == best) tied |= 1 << s;
                if (Integer.bitCount(tied) == 1) {
                    winner = Integer.numberOfTrailingZeros(tied);
                    current = NONE;
                    return;
                }
                startThrowOff(tied);
                return;
            }
        }
        current = next;
        throwsLeft = THROWS_PER_TURN;
    }

    private void startThrowOff(int mask) {
        throwOff = mask;
        Arrays.fill(offScores, 0);
        current = nextIn(mask, NONE);
        throwsLeft = 1;
    }

    private void settleThrowOff() {
        int best = -1;
        for (int s = 0; s < MAX_SEATS; s++) if (inThrowOff(s)) best = Math.max(best, offScores[s]);
        int tied = 0;
        for (int s = 0; s < MAX_SEATS; s++) if (inThrowOff(s) && offScores[s] == best) tied |= 1 << s;
        if (Integer.bitCount(tied) <= 1) {
            winner = tied == 0 ? NONE : Integer.numberOfTrailingZeros(tied);
            throwOff = 0;
            current = NONE;
            return;
        }
        startThrowOff(tied);
    }

    /** The next seated seat after {@code after} in seat order, wrapping round; {@link #NONE} gives the first. */
    private int nextSeat(int after) {
        for (int i = 1; i <= MAX_SEATS; i++) {
            int s = Math.floorMod(after + i, MAX_SEATS);
            if (after == NONE) s = i - 1;
            if (seated[s]) return s;
        }
        return NONE;
    }

    /** The next seat in a mask after {@code after}; wraps to the first when none is later. */
    private int nextIn(int mask, int after) {
        for (int s = after + 1; s < MAX_SEATS; s++) if ((mask & (1 << s)) != 0) return s;
        for (int s = 0; s < MAX_SEATS; s++) if ((mask & (1 << s)) != 0) return s;
        return NONE;
    }

    public void reset() {
        Arrays.fill(seated, false);
        Arrays.fill(scores, 0);
        Arrays.fill(faces, 0);
        Arrays.fill(offScores, 0);
        started = false;
        current = NONE;
        throwsLeft = 0;
        turnPoints = 0;
        winner = NONE;
        throwOff = 0;
        lastScore = 0;
        lastSeat = NONE;
        lastThrow = Throw.PLAIN;
    }

    /** Starts a fresh game keeping everyone in their seats. */
    public void rematch() {
        boolean[] keep = seated.clone();
        int count = throwCount;
        reset();
        System.arraycopy(keep, 0, seated, 0, MAX_SEATS);
        throwCount = count;
    }

    public int[] save() {
        int[] data = new int[13 + 3 * MAX_SEATS + BONES];
        int i = 0;
        data[i++] = VERSION;
        data[i++] = started ? 1 : 0;
        data[i++] = current;
        data[i++] = throwsLeft;
        data[i++] = turnPoints;
        data[i++] = winner;
        data[i++] = throwOff;
        data[i++] = lastScore;
        data[i++] = lastSeat;
        data[i++] = lastThrow.ordinal();
        data[i++] = throwCount;
        data[i++] = 0;
        data[i++] = 0;
        for (int s = 0; s < MAX_SEATS; s++) data[i++] = seated[s] ? 1 : 0;
        for (int s = 0; s < MAX_SEATS; s++) data[i++] = scores[s];
        for (int s = 0; s < MAX_SEATS; s++) data[i++] = offScores[s];
        for (int b = 0; b < BONES; b++) data[i++] = faces[b];
        return data;
    }

    public void load(int[] data) {
        if (data == null || data.length != 13 + 3 * MAX_SEATS + BONES || data[0] != VERSION) {
            reset();
            return;
        }
        int i = 1;
        started = data[i++] != 0;
        current = data[i++];
        throwsLeft = data[i++];
        turnPoints = data[i++];
        winner = data[i++];
        throwOff = data[i++];
        lastScore = data[i++];
        lastSeat = data[i++];
        int t = data[i++];
        lastThrow = t >= 0 && t < Throw.values().length ? Throw.values()[t] : Throw.PLAIN;
        throwCount = data[i++];
        i += 2;
        for (int s = 0; s < MAX_SEATS; s++) seated[s] = data[i++] != 0;
        for (int s = 0; s < MAX_SEATS; s++) scores[s] = data[i++];
        for (int s = 0; s < MAX_SEATS; s++) offScores[s] = data[i++];
        for (int b = 0; b < BONES; b++) faces[b] = data[i++];
    }
}
