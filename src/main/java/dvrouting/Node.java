package dvrouting;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class Node {

    // Node unique identifier
    private final int id;
    // Maps to store neighbor costs, distance vector, and next hop information
    private final HashMap<Integer, Integer> neighborCosts;
    private final HashMap<Integer, Integer> distanceVector;
    private final HashMap<Integer, Integer> nextHop;

    public Node(int id) {
        this.id = id;
        this.neighborCosts = new HashMap<>();
        this.distanceVector = new HashMap<>();
        this.nextHop = new HashMap<>();
        distanceVector.put(id, 0);
        nextHop.put(id, id);
    }

    public int getId() {
        return id;
    }

    public HashMap<Integer, Integer> getNeighborCosts() {
        return neighborCosts;
    }

    public HashMap<Integer, Integer> getDistanceVector() {
        return distanceVector;
    }

    public HashMap<Integer, Integer> getNextHop() {
        return nextHop;
    }

    public void setNeighborCost(int neighborId, int cost, int infinity) {
        // Ensure the cost does not exceed infinity to prevent overflow issues
        int safeCost = Math.min(cost, infinity);
        neighborCosts.put(neighborId, safeCost);
        distanceVector.put(neighborId, safeCost);
        // If the cost to the neighbor is infinity or more, we consider it unreachable and set next hop to -1
        if (safeCost >= infinity) {
            nextHop.put(neighborId, -1);
        } else {
            nextHop.put(neighborId, neighborId);
        }
    }

    public void initializeForDestination(int destinationId, int infinity) {
        // Initialize distance vector and next hop for a new destination ( check if it already exists to avoid overwriting existing valid entries)
        if (!distanceVector.containsKey(destinationId)) {
            distanceVector.put(destinationId, infinity);
            nextHop.put(destinationId, -1);
        }
    }

    public Set<Integer> getNeighbors() {
        // Return a copy of the neighbor IDs to prevent external modification
        return new HashSet<>(neighborCosts.keySet());
    }

    public boolean recomputeFromNeighborSnapshots( Set<Integer> allNodeIds, Map<Integer, Map<Integer, Integer>> snapshotVectors, int infinity) {

        // Flag to track if any changes were made to the distance vector or next hop information
        boolean changed = false;

        // belman-ford style update: for each destination, compute the best cost and next hop based on direct cost and neighbors' distance vectors
        for (int destinationId : allNodeIds) {
            if (destinationId == id) {
                if (distanceVector.getOrDefault(destinationId, infinity) != 0) {
                    changed = true;
                }
                distanceVector.put(destinationId, 0);
                nextHop.put(destinationId, id);
                continue;
            }

            int bestCost = infinity;
            int bestHop = -1;

            int directCost = neighborCosts.getOrDefault(destinationId, infinity);
            if (directCost < bestCost) {
                bestCost = directCost;
                bestHop = directCost >= infinity ? -1 : destinationId;
            }

            for (int neighborId : neighborCosts.keySet()) {
                int toNeighbor = neighborCosts.getOrDefault(neighborId, infinity);
                if (toNeighbor >= infinity) {
                    continue;
                }

                Map<Integer, Integer> neighborVector = snapshotVectors.get(neighborId);
                if (neighborVector == null) {
                    continue;
                }

                int neighborToDest = neighborVector.getOrDefault(destinationId, infinity);
                int viaNeighbor = Math.min(infinity, toNeighbor + neighborToDest);

                if (viaNeighbor < bestCost) {
                    bestCost = viaNeighbor;
                    bestHop = neighborId;
                }
            }

            if (distanceVector.getOrDefault(destinationId, infinity) != bestCost
                    || nextHop.getOrDefault(destinationId, -1) != bestHop) {
                changed = true;
            }

            distanceVector.put(destinationId, bestCost);
            nextHop.put(destinationId, bestHop);
        }

        return changed;
    }
}