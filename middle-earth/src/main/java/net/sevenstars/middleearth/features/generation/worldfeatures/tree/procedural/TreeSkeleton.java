package net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural;

import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A tree as a list of nodes, each joined to its parent by a straight segment. Parents always come before
 * their children in the list. Each node's radius is the thickness of the segment that ends at it.
 */
public final class TreeSkeleton {
    public static final class Node {
        public Vec3d pos;
        public final Node parent;
        public final int depth;
        public final boolean trunk;
        public boolean bare; // stubs and twigs never carry leaves
        public boolean leafOnly; // carries leaves but draws no wood (conifer limb tips hidden in the foliage)
        public boolean hanging; // a weeping shoot hanging from the crown
        public boolean removed;
        public int children;
        public double radius;
        double childPipeSum;

        Node(Vec3d pos, Node parent, boolean trunk) {
            this.pos = pos;
            this.parent = parent;
            this.depth = parent == null ? 0 : parent.depth + 1;
            this.trunk = trunk;
        }
    }

    public final List<Node> nodes = new ArrayList<>();

    public Node add(Vec3d pos, Node parent, boolean trunk) {
        Node node = new Node(pos, parent, trunk);
        nodes.add(node);
        return node;
    }

    public Node grow(Node from, Vec3d step, boolean trunk) {
        return add(from.pos.add(step), from, trunk);
    }

    // Rounds off sharp bends in branches: each branch node with one child moves toward the midpoint of its
    // neighbours, so a hard elbow becomes a short diagonal. Trunk nodes, forks and tips stay put.
    public void smoothBranches(int passes) {
        Map<Node, Node> onlyChild = new HashMap<>();
        Map<Node, Integer> count = new HashMap<>();
        for (Node node : nodes) {
            if (node.parent == null || node.removed) continue;
            count.merge(node.parent, 1, Integer::sum);
            onlyChild.put(node.parent, node);
        }
        for (int pass = 0; pass < passes; pass++) {
            for (Node node : nodes) {
                if (node.trunk || node.parent == null || node.removed || count.getOrDefault(node, 0) != 1) continue;
                Vec3d mid = node.parent.pos.add(onlyChild.get(node).pos).multiply(0.5);
                node.pos = node.pos.add(mid).multiply(0.5);
            }
        }
    }

    // A trunk too thin to draw wider than one block steps a whole block sideways at every lean, so its sideways
    // drift is scaled by "keep" below "thinBelow"; everything hanging from a moved trunk node moves with it
    public void stiffenThinTrunk(double thinBelow, double keep) {
        Map<Node, Vec3d> shifts = new HashMap<>();
        for (Node node : nodes) {
            if (node.parent == null) continue;
            Vec3d shift = shifts.getOrDefault(node.parent, Vec3d.ZERO);
            if (node.trunk && node.radius < thinBelow) {
                Vec3d step = node.pos.subtract(node.parent.pos.subtract(shift));
                shift = shift.add(-step.x * (1 - keep), 0, -step.z * (1 - keep));
            }
            if (shift != Vec3d.ZERO) {
                node.pos = node.pos.add(shift);
                shifts.put(node, shift);
            }
        }
    }

    // Everything grown beyond a cut node goes; the cut node stays as a bare broken stub
    public void cut(Set<Node> cuts) {
        for (Node node : nodes) {
            if (node.parent != null && (node.parent.removed || cuts.contains(node.parent))) node.removed = true;
            if (cuts.contains(node)) node.bare = true;
        }
    }

    // Pipe model from the tips down: r_parent^e = sum of r_child^e, capped at max
    public void assignRadii(double twig, double max, double exponent) {
        for (Node node : nodes) {
            node.children = 0;
            node.childPipeSum = 0;
        }
        for (Node node : nodes) {
            if (!node.removed && node.parent != null) node.parent.children++;
        }
        for (int i = nodes.size() - 1; i >= 0; i--) {
            Node node = nodes.get(i);
            if (node.removed) continue;
            node.radius = Math.min(max, node.children == 0 ? twig : Math.pow(node.childPipeSum, 1 / exponent));
            if (node.parent != null) node.parent.childPipeSum += Math.pow(node.radius, exponent);
        }
    }
}
