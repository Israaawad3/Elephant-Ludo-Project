package Controller;

import Model.*;
import java.util.*;

/**
 * Strategy pattern – how a bot plays on the board. Each bot level ({@link Player#botLevel}) has its
 * own strategy; {@link GameController} and {@link SurpriseHandler} only call this interface.
 * Question answers are not part of a strategy: every bot answers at random.
 * <ul>
 *   <li>{@link Easy} – random legal moves.</li>
 *   <li>{@link Medium} – fixed priority rules (capture, safe square, leave the castle, furthest piece).</li>
 *   <li>{@link Hard} – tries every legal move and scores the resulting board with an evaluation
 *       function that uses the exact dice probabilities of the level (one-ply expectimax).</li>
 * </ul>
 */
public interface BotStrategy {
    /**
     * @param g the game; {@code g.moves} holds the legal moves of {@code g.current()}
     * @return the index (0–3) of the piece to move
     */
    int pickMove(Game g);

    /**
     * "Move an opponent back" surprise: which opponent to target (before the die is rolled).
     * @param g the game
     * @param me the bot that landed on the surprise
     * @param opps opponents with at least one piece that can move back (not empty)
     * @return one of {@code opps}
     */
    Player pickOpponent(Game g, Player me, List<Player> opps);

    /**
     * "Move an opponent back" surprise: which of the opponent's pieces moves back.
     * @param g the game
     * @param me the bot that landed on the surprise
     * @param opp the chosen opponent
     * @param pieces the opponent's pieces that can move back (not empty)
     * @param back how many steps the piece moves back
     * @return one of {@code pieces}
     */
    int pickPieceToPushBack(Game g, Player me, Player opp, List<Integer> pieces, int back);

    BotStrategy EASY = new Easy(), MEDIUM = new Medium(), HARD = new Hard();

    /**
     * @param level 0 = Easy, 1 = Medium, 2 = Hard
     * @return the strategy of that level
     */
    static BotStrategy forLevel(int level) { return level <= 0 ? EASY : level == 1 ? MEDIUM : HARD; }

    /** Easy: every choice is random. */
    final class Easy implements BotStrategy {
        public int pickMove(Game g) { List<Integer> ks = new ArrayList<>(g.moves.keySet()); return ks.get(g.random.nextInt(ks.size())); }
        public Player pickOpponent(Game g, Player me, List<Player> opps) { return opps.get(g.random.nextInt(opps.size())); }
        public int pickPieceToPushBack(Game g, Player me, Player opp, List<Integer> ks, int back) { return ks.get(g.random.nextInt(ks.size())); }
    }

    /** Medium: capture (+500) &gt; safe square (+300) &gt; leave the castle (+200) &gt; furthest advance. Targets the leading opponent. */
    final class Medium implements BotStrategy {
        public int pickMove(Game g) {
            Player p = g.current(); int best = -1, bestScore = Integer.MIN_VALUE;
            for (Move m : g.moves.values()) {
                int score = m.target;
                if (m.enter) score += 200;
                String key = g.keyOf(p, m.target);
                if (g.isSafe(key)) score += 300;
                else {
                    long opps = g.piecesAt(key).stream().filter(o -> g.players.get(o[0]) != p).count();
                    if (opps == 1) score += 500;
                }
                if (score > bestScore) { bestScore = score; best = m.piece; }
            }
            return best;
        }
        public Player pickOpponent(Game g, Player me, List<Player> opps) {
            Player lead = opps.get(0);
            for (Player q : opps) if (g.progress(q) > g.progress(lead)) lead = q;
            return lead;
        }
        public int pickPieceToPushBack(Game g, Player me, Player opp, List<Integer> ks, int back) {
            int best = ks.get(0);
            for (int k : ks) if (opp.pieces[k] > opp.pieces[best]) best = k;
            return best;
        }
    }

    /**
     * Hard: for every option, builds the board that would result and scores it with {@link Eval#score}:
     * <pre>
     *   own pieces' value − expected loss from being captured next round
     *   − weight × opponents' pieces' value (a capture lowers it)
     *   + chance of capturing an opponent next turn + Double Blocks in opponents' way
     * </pre>
     * The capture chances use the exact step distribution of the level's dice (including the extra roll
     * after a 6), opponents' Double Blocks on the path, safe squares and opponents who lose their next turn.
     */
    final class Hard implements BotStrategy {
        public int pickMove(Game g) {
            Eval e = new Eval(g, g.current());
            int best = -1; double bestScore = Double.NEGATIVE_INFINITY;
            for (Move m : g.moves.values()) {
                int[][] pos = e.snapshot();
                pos[e.me][m.piece] = m.target;
                e.applyCapture(pos, e.me, m.target);
                double s = e.score(pos);
                Cell c = Board.isFinishKey(g.keyOf(g.current(), m.target)) ? null : g.board.cell(g.keyOf(g.current(), m.target));
                if (c != null && c.special == Cell.Special.SURPRISE) s += e.surpriseValue(m.target);
                if (s > bestScore) { bestScore = s; best = m.piece; }
            }
            return best;
        }
        public Player pickOpponent(Game g, Player me, List<Player> opps) {
            Eval e = new Eval(g, me); Player best = opps.get(0); double bestScore = Double.NEGATIVE_INFINITY;
            for (Player q : opps)
                for (int k : g.piecesMovableBack(q)) {
                    double s = e.score(e.pushBack(g.players.indexOf(q), k, 2));      // 2 = average of half a die, rounded up
                    if (s > bestScore) { bestScore = s; best = q; }
                }
            return best;
        }
        public int pickPieceToPushBack(Game g, Player me, Player opp, List<Integer> ks, int back) {
            Eval e = new Eval(g, me); int best = ks.get(0); double bestScore = Double.NEGATIVE_INFINITY;
            for (int k : ks) {
                double s = e.score(e.pushBack(g.players.indexOf(opp), k, back));
                if (s > bestScore) { bestScore = s; best = k; }
            }
            return best;
        }
    }

    /** Board evaluation of the Hard bot, on copies of the piece positions (the real game is never changed). */
    final class Eval {
        final Game g; final int me, n, fin; final List<List<String>> routes = new ArrayList<>(); final List<Map<String, Integer>> index = new ArrayList<>();
        /** average steps per turn, value of a piece that left the castle, extra value on the home path and in the finish */
        final double avg, enter, home, finish, oppWeight;
        /** reach[d] = probability that one turn moves a piece exactly d steps (one roll, or a 6 and one more roll) */
        final double[] reach;
        /** single[d] = probability that one roll moves a piece exactly d steps */
        final double[] single;

        Eval(Game g, Player bot) {
            this.g = g; this.me = g.players.indexOf(bot); this.n = g.players.size(); this.fin = g.finish();
            for (Player q : g.players) {
                List<String> r = g.board.route(q.animal); routes.add(r);
                Map<String, Integer> ix = new HashMap<>(); for (int i = 0; i < r.size(); i++) ix.putIfAbsent(r.get(i), i); index.add(ix);
            }
            int faces = g.difficulty.multiplierDie == null ? 0 : g.difficulty.multiplierFaces;
            single = new double[6 * Math.max(1, faces - 1) + 1];
            double[] six = new double[single.length];                                  // steps when the regular die shows 6
            double total = 0;
            for (int r = 1; r <= 6; r++) {
                if (faces == 0) { single[r] += 1 / 6.0; six[r] += r == 6 ? 1 / 6.0 : 0; total += r / 6.0; continue; }
                for (int b = 1; b <= faces; b++) {
                    int s = r * (b - 1); double pr = 1.0 / (6 * faces);
                    if (s > 0) single[s] += pr;
                    if (r == 6) six[s] += pr;
                    total += s * pr;
                }
            }
            reach = new double[single.length * 2];
            for (int d = 1; d < single.length; d++) reach[d] += single[d];
            for (int s = 0; s < six.length; s++) if (six[s] > 0) for (int d = 1; d < single.length; d++) if (s + d > 0) reach[s + d] += six[s] * single[d];
            avg = total; enter = 4 * avg; home = avg; finish = 2 * avg;
            int active = 0; for (Player q : g.players) if (q != bot && !g.ranking.contains(q)) active++;
            oppWeight = 0.5 + 0.5 / Math.max(1, active);                                // a capture helps less when there are more opponents
        }

        int[][] snapshot() { int[][] pos = new int[n][]; for (int i = 0; i < n; i++) pos[i] = g.players.get(i).pieces.clone(); return pos; }
        String key(int i, int p) { return p < 0 ? null : routes.get(i).get(p); }
        double reach(int d) { return d > 0 && d < reach.length ? reach[d] : 0; }
        double single(int d) { return d > 0 && d < single.length ? single[d] : 0; }

        /** Value of a piece at a route position, in steps: leaving the castle, distance travelled, safety of the home path and the finish. */
        double value(int p) {
            if (p < 0) return 0;
            if (p == fin) return enter + fin + finish;
            return enter + p + (g.inHome(p) ? home : 0);
        }

        /** Same capture rule as {@link Game#capture}: a lone piece of another player on an unsafe square returns to its castle. */
        void applyCapture(int[][] pos, int i, int p) {
            String key = key(i, p);
            if (key == null || g.isSafe(key)) return;
            int vi = -1, vk = -1, others = 0;
            for (int q = 0; q < n; q++) if (q != i) for (int k = 0; k < 4; k++) if (pos[q][k] >= 0 && key.equals(key(q, pos[q][k]))) { others++; vi = q; vk = k; }
            if (others == 1) pos[vi][vk] = -1;
        }

        /** Copy of the board after piece {@code k} of player {@code q} moves back up to {@code back} steps (as GameController.moveBy). */
        int[][] pushBack(int q, int k, int back) {
            int[][] pos = snapshot(); Map<String, int[]> occ = occupancy(pos);
            for (int s = 0; s < back; s++) {
                int next = pos[q][k] - 1;
                if (next < 0 || blockedFor(q, key(q, next), occ)) break;
                pos[q][k] = next;
            }
            if (pos[q][k] != g.players.get(q).pieces[k]) applyCapture(pos, q, pos[q][k]);
            return pos;
        }

        /** key → number of pieces of each player on that square (castle and finish are left out) */
        Map<String, int[]> occupancy(int[][] pos) {
            Map<String, int[]> occ = new HashMap<>();
            for (int i = 0; i < n; i++) for (int p : pos[i]) if (p >= 0 && p < fin) occ.computeIfAbsent(key(i, p), x -> new int[n])[i]++;
            return occ;
        }
        boolean blockedFor(int q, String key, Map<String, int[]> occ) {
            int[] c = occ.get(key); if (c == null) return false;
            for (int i = 0; i < n; i++) if (i != q && c[i] >= 2) return true;
            return false;
        }

        /**
         * @param attacker the only player that may capture, or -1 for every opponent of {@code i}
         * @return the probability that piece {@code k} of player {@code i} is captured during the attackers' next turns
         */
        double hitChance(int[][] pos, Map<String, int[]> occ, int i, int k, int attacker) {
            int p = pos[i][k];
            if (p < 0 || p >= fin) return 0;
            String key = key(i, p);
            if (g.isSafe(key)) return 0;
            int[] c = occ.get(key); int total = 0; for (int x : c) total += x;
            double miss = 1;
            for (int q = 0; q < n; q++) {
                if (q == i || (attacker >= 0 && q != attacker)) continue;
                Player Q = g.players.get(q);
                if (g.ranking.contains(Q) || Q.skipNextTurn || total - c[q] != 1) continue;   // capture needs exactly one piece of others
                Integer t = index.get(q).get(key);
                if (t == null || g.inHome(t)) continue;
                for (int a : pos[q]) {
                    double pr;
                    if (a < 0) pr = pathOpen(q, 0, t, occ) ? single(t) / 6 : 0;            // a 6 to leave the castle, then the extra roll
                    else if (a >= t || g.inHome(a)) continue;
                    else pr = pathOpen(q, a, t, occ) ? reach(t - a) : 0;
                    miss *= 1 - pr;
                }
            }
            return 1 - miss;
        }
        boolean pathOpen(int q, int from, int to, Map<String, int[]> occ) {
            for (int s = from + 1; s < to; s++) if (blockedFor(q, key(q, s), occ)) return false;
            return true;
        }

        /** The evaluation of a board for the bot – higher is better. */
        double score(int[][] pos) {
            Map<String, int[]> occ = occupancy(pos);
            double s = 0; int done = 0;
            for (int k = 0; k < 4; k++) {
                double v = value(pos[me][k]);
                s += v - hitChance(pos, occ, me, k, -1) * v;                                // expected loss if captured
                if (pos[me][k] == fin) done++;
            }
            if (done == 4) s += 10_000;                                                     // finishing the game beats everything
            for (int q = 0; q < n; q++) {
                if (q == me || g.ranking.contains(g.players.get(q))) continue;
                for (int k = 0; k < 4; k++) {
                    double v = value(pos[q][k]);
                    s -= oppWeight * v;
                    s += 0.3 * oppWeight * hitChance(pos, occ, q, k, me) * v;                  // threat: we may capture it next turn
                }
            }
            for (Map.Entry<String, int[]> e : occ.entrySet()) {                              // our Double Blocks in front of opponents
                if (e.getValue()[me] < 2) continue;
                for (int q = 0; q < n; q++) {
                    if (q == me) continue;
                    Integer t = index.get(q).get(e.getKey()); if (t == null) continue;
                    for (int a : pos[q]) if (a >= 0 && a < t && t - a < single.length) s += 0.5 * avg;   // within one roll of the block
                }
            }
            return s;
        }

        /** Expected change in value from the surprise square (10 % finish, 10 % castle, 30 % back 3, 30 % lose a turn, 10 % extra roll, 10 % opponent back). */
        double surpriseValue(int p) {
            double v = value(p);
            return 0.10 * (value(fin) - v) - 0.10 * v - 0.30 * 3 - 0.30 * avg + 0.10 * 3.5 * 2.5 + 0.10 * 2 * oppWeight;
        }
    }
}
