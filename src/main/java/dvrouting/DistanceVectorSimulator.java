package dvrouting;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public class DistanceVectorSimulator {

    public static final int MAX_STEPS = 1000;

    private final int infinity;
    private final Map<Integer, Node> nodes;
    private int cycles;

    public DistanceVectorSimulator(List<ReadFile.LinkRecord> links, int infinity) {
        this.infinity = infinity;
        this.nodes = new HashMap<>();
        this.cycles = 0;

        bootstrapNodes(links);
        initializeAllDestinations();
    }

    // Helper method to initialize nodes and their neighbor costs based on the provided link records
    private void bootstrapNodes(List<ReadFile.LinkRecord> links) {
        for (ReadFile.LinkRecord link : links) {
            Node a = nodes.computeIfAbsent(link.nodeA, Node::new);
            Node b = nodes.computeIfAbsent(link.nodeB, Node::new);

            a.setNeighborCost(link.nodeB, link.cost, infinity);
            b.setNeighborCost(link.nodeA, link.cost, infinity);
        }
    }

    // Helper method to ensure all nodes have distance vector entries for all known destinations, initialized to infinity if not already set
    private void initializeAllDestinations() {
        Set<Integer> ids = getAllNodeIds();
        for (Node node : nodes.values()) {
            for (int id : ids) {
                node.initializeForDestination(id, infinity);
            }
        }
    }

    public Set<Integer> getAllNodeIds() {
        return new TreeSet<>(nodes.keySet());
    }

    public int getCycles() {
        return cycles;
    }

    public int getInfinity() {
        return infinity;
    }

    public Node getNode(int nodeId) {
        return nodes.get(nodeId);
    }

    // Helper method to create a snapshot of all nodes' distance vectors at the current state, used for consistent updates during a simulation step
    private Map<Integer, Map<Integer, Integer>> snapshotDistanceVectors() {
        Map<Integer, Map<Integer, Integer>> snapshot = new HashMap<>();
        for (Map.Entry<Integer, Node> entry : nodes.entrySet()) {
            snapshot.put(entry.getKey(), new HashMap<>(entry.getValue().getDistanceVector()));
        }
        return snapshot;
    }

    // Performs a single simulation step where each node updates its distance vector based on the current state of its neighbors. 
    // Returns true if any node's distance vector changed during this step, indicating that the system has not yet stabilized.
    public boolean step() {
        Map<Integer, Map<Integer, Integer>> snapshot = snapshotDistanceVectors();
        Set<Integer> allNodeIds = getAllNodeIds();

        boolean anyChanged = false;
        for (Node node : nodes.values()) {
            boolean changed = node.recomputeFromNeighborSnapshots(allNodeIds, snapshot, infinity);
            if (changed) {
                anyChanged = true;
            }
        }

        cycles++;
        return anyChanged;
    }

    // Runs the simulation until it reaches a stable state (no changes in distance vectors) or until it hits the maximum step limit.
    public RunResult runUntilStable() {
        long start = System.nanoTime();
        int localSteps = 0;
        boolean stableReached = false;

        while (localSteps < MAX_STEPS) {
            boolean changed = step();
            localSteps++;
            if (!changed) {
                stableReached = true;
                break;
            }
        }

        long end = System.nanoTime();
        return new RunResult(
                localSteps,
                (end - start) / 1_000_000.0,
                stableReached,
                !stableReached && localSteps >= MAX_STEPS);
    }

    // Method to update the cost of a link between two nodes, which can be used to simulate dynamic changes in the network.
    public void updateLinkCost(int nodeA, int nodeB, int cost) {
        Node a = nodes.get(nodeA);
        Node b = nodes.get(nodeB);

        if (a == null || b == null) {
            throw new IllegalArgumentException("Both nodes must exist before updating a link.");
        }

        a.setNeighborCost(nodeB, cost, infinity);
        b.setNeighborCost(nodeA, cost, infinity);

        initializeAllDestinations();
    }

    // Helper methods to generate string representations of the current distance vector tables and routing tables for all nodes
    public String distanceVectorTableAsString() {
        StringBuilder sb = new StringBuilder();
        List<Integer> orderedIds = new ArrayList<>(getAllNodeIds());

        for (int nodeId : orderedIds) {
            Node node = nodes.get(nodeId);
            sb.append("Node ").append(nodeId).append(" DV: ");
            for (int destination : orderedIds) {
                int value = node.getDistanceVector().getOrDefault(destination, infinity);
                sb.append(destination)
                        .append("=")
                        .append(value >= infinity ? "-" : value)
                        .append(" ");
            }
            sb.append("\n");
        }

        return sb.toString();
    }

    // Helper method to generate a string representation of the routing table for all nodes, showing the next hop and cost for each destination
    public String routingTableAsString() {
        StringBuilder sb = new StringBuilder();
        List<Integer> orderedIds = new ArrayList<>(getAllNodeIds());

        for (int nodeId : orderedIds) {
            Node node = nodes.get(nodeId);
            sb.append("Node ").append(nodeId).append(" Routing: ");
            for (int destination : orderedIds) {
                int hop = node.getNextHop().getOrDefault(destination, -1);
                int cost = node.getDistanceVector().getOrDefault(destination, infinity);

                sb.append("[")
                        .append(destination)
                        .append(":hop=")
                        .append(hop == -1 ? "-" : hop)
                        .append(",cost=")
                        .append(cost >= infinity ? "-" : cost)
                        .append("] ");
            }
            sb.append("\n");
        }

        return sb.toString();
    }


    // Helper class to encapsulate the results of running the simulation, including the number of steps taken, 
    // elapsed time in milliseconds, whether a stable state was reached, and whether the step limit was hit without reaching stability.
    public static class RunResult {
        public final int stepsTaken;
        public final double elapsedMs;
        public final boolean stableReached;
        public final boolean hitStepLimit;

        public RunResult(int stepsTaken, double elapsedMs, boolean stableReached, boolean hitStepLimit) {
            this.stepsTaken = stepsTaken;
            this.elapsedMs = elapsedMs;
            this.stableReached = stableReached;
            this.hitStepLimit = hitStepLimit;
        }
    }
}