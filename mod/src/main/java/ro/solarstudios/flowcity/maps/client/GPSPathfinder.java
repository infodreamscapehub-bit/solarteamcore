package ro.solarstudios.flowcity.maps.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import ro.solarstudios.flowcity.maps.EMaps;
import ro.solarstudios.flowcity.maps.logic.StreetGraphManager;

@OnlyIn(value=Dist.CLIENT)
public class GPSPathfinder {
    public static List<Vec3> calculateRoute(Vec3 start, Vec3 end, Map<String, StreetGraphManager.StreetNode> graph, String currentDim) {
        List<Vec3> fallback = Arrays.asList(start, end);
        if (start == null || end == null) {
            return fallback;
        }
        if (graph == null || graph.isEmpty()) {
            return fallback;
        }
        ArrayList<StreetGraphManager.StreetNode> filteredNodes = new ArrayList<StreetGraphManager.StreetNode>();
        HashMap<String, StreetGraphManager.StreetNode> filteredGraph = new HashMap<String, StreetGraphManager.StreetNode>();
        for (StreetGraphManager.StreetNode node : graph.values()) {
            String nodeDim = node.dimension != null ? node.dimension : "minecraft:overworld";
            if (!nodeDim.equals(currentDim)) continue;
            filteredNodes.add(node);
            filteredGraph.put(node.name, node);
        }
        if (filteredNodes.isEmpty()) {
            return fallback;
        }
        List<StreetGraphManager.StreetNode> startNodes = GPSPathfinder.findClosestNodes(start, filteredNodes, 5);
        ClosestRoadPoint endRoadPoint = GPSPathfinder.findClosestRoadPoint(end, filteredNodes, filteredGraph);
        if (startNodes.isEmpty() || endRoadPoint == null) {
            return fallback;
        }
        double dxDirect = end.x - start.x;
        double dzDirect = end.z - start.z;
        double distDirect = Math.sqrt(dxDirect * dxDirect + dzDirect * dzDirect);
        double dxStreet = endRoadPoint.point.x - end.x;
        double dzStreet = endRoadPoint.point.z - end.z;
        double distStreetToWaypoint = Math.sqrt(dxStreet * dxStreet + dzStreet * dzStreet);
        if (distStreetToWaypoint >= distDirect - 1.0) {
            return fallback;
        }
        List<StreetGraphManager.StreetNode> nodePath = null;
        StreetGraphManager.StreetNode chosenStartNode = null;
        double distToNodeSq = 0.0;
        Vec3 endTargetPoint = null;
        for (StreetGraphManager.StreetNode startNode : startNodes) {
            double dxToNode = (double)startNode.x + 0.5 - start.x;
            double dyToNode = (double)startNode.y - start.y;
            double dzToNode = (double)startNode.z + 0.5 - start.z;
            double currentDistSq = dxToNode * dxToNode + dyToNode * dyToNode + dzToNode * dzToNode;
            if (currentDistSq > 250000.0) break;
            List<StreetGraphManager.StreetNode> path = null;
            if (endRoadPoint.nodeB == null) {
                path = GPSPathfinder.runAStar(startNode, endRoadPoint.nodeA, filteredGraph);
            } else {
                double lenB;
                List<StreetGraphManager.StreetNode> pathA = GPSPathfinder.runAStar(startNode, endRoadPoint.nodeA, filteredGraph);
                List<StreetGraphManager.StreetNode> pathB = GPSPathfinder.runAStar(startNode, endRoadPoint.nodeB, filteredGraph);
                double lenA = pathA != null ? GPSPathfinder.getPathLength(pathA) + GPSPathfinder.distance(endRoadPoint.nodeA, endRoadPoint.point) : Double.MAX_VALUE;
                double d = lenB = pathB != null ? GPSPathfinder.getPathLength(pathB) + GPSPathfinder.distance(endRoadPoint.nodeB, endRoadPoint.point) : Double.MAX_VALUE;
                if (pathA != null && lenA <= lenB) {
                    path = pathA;
                } else if (pathB != null) {
                    path = pathB;
                }
            }
            if (path == null || path.isEmpty()) continue;
            nodePath = path;
            chosenStartNode = startNode;
            distToNodeSq = currentDistSq;
            endTargetPoint = endRoadPoint.point;
            break;
        }
        if (nodePath == null || chosenStartNode == null) {
            return fallback;
        }
        double dxToEnd = end.x - start.x;
        double dyToEnd = end.y - start.y;
        double dzToEnd = end.z - start.z;
        double distToEndSq = dxToEnd * dxToEnd + dyToEnd * dyToEnd + dzToEnd * dzToEnd;
        if (distToEndSq < 144.0) {
            return fallback;
        }
        try {
            while (nodePath.size() > 1) {
                StreetGraphManager.StreetNode n0 = (StreetGraphManager.StreetNode)nodePath.get(0);
                StreetGraphManager.StreetNode n1 = (StreetGraphManager.StreetNode)nodePath.get(1);
                double dxStartToN1 = (double)n1.x + 0.5 - start.x;
                double dyStartToN1 = (double)n1.y - start.y;
                double dzStartToN1 = (double)n1.z + 0.5 - start.z;
                double distStartToN1 = dxStartToN1 * dxStartToN1 + dyStartToN1 * dyStartToN1 + dzStartToN1 * dzStartToN1;
                double dxN0ToN1 = n1.x - n0.x;
                double dyN0ToN1 = n1.y - n0.y;
                double dzN0ToN1 = n1.z - n0.z;
                double distN0ToN1 = dxN0ToN1 * dxN0ToN1 + dyN0ToN1 * dyN0ToN1 + dzN0ToN1 * dzN0ToN1;
                if (distStartToN1 < distN0ToN1) {
                    nodePath.remove(0);
                    continue;
                }
                break;
            }
        }
        catch (Exception e) {
            EMaps.LOGGER.error("Eroare in timpul pruning-ului rutei GPS", (Throwable)e);
        }
        Vec3 pathStart = start;
        try {
            if (nodePath.size() >= 2) {
                StreetGraphManager.StreetNode n0 = (StreetGraphManager.StreetNode)nodePath.get(0);
                StreetGraphManager.StreetNode n1 = (StreetGraphManager.StreetNode)nodePath.get(1);
                double vx = n1.x - n0.x;
                double vy = n1.y - n0.y;
                double vz = n1.z - n0.z;
                double lenSq = vx * vx + vy * vy + vz * vz;
                if (lenSq > 0.0) {
                    double wx = start.x - ((double)n0.x + 0.5);
                    double wy = start.y - ((double)n0.y + 0.5);
                    double wz = start.z - ((double)n0.z + 0.5);
                    double t = Math.max(0.0, Math.min(1.0, (wx * vx + wy * vy + wz * vz) / lenSq));
                    Vec3 proj = new Vec3((double)n0.x + 0.5 + t * vx, (double)n0.y + 0.5 + t * vy, (double)n0.z + 0.5 + t * vz);
                    double pdx = proj.x - start.x;
                    double pdy = proj.y - start.y;
                    double pdz = proj.z - start.z;
                    if (pdx * pdx + pdy * pdy + pdz * pdz <= 36.0) {
                        pathStart = proj;
                        nodePath.remove(0);
                    }
                }
            }
        }
        catch (Exception e) {
            EMaps.LOGGER.error("Eroare in timpul snapping-ului rutei GPS", (Throwable)e);
        }
        ArrayList<Vec3> pathPoints = new ArrayList<Vec3>();
        pathPoints.add(pathStart);
        for (StreetGraphManager.StreetNode node : nodePath) {
            pathPoints.add(new Vec3((double)node.x + 0.5, (double)node.y + 0.5, (double)node.z + 0.5));
        }
        if (endTargetPoint != null) {
            pathPoints.add(endTargetPoint);
        }
        pathPoints.add(end);
        return pathPoints;
    }

    private static List<StreetGraphManager.StreetNode> findClosestNodes(Vec3 pos, Collection<StreetGraphManager.StreetNode> nodes, int limit) {
        ArrayList<NodeDistance> withDists = new ArrayList<NodeDistance>();
        for (StreetGraphManager.StreetNode node : nodes) {
            if (node.connections == null || node.connections.isEmpty()) continue;
            double dx = (double)node.x + 0.5 - pos.x;
            double dz = (double)node.z + 0.5 - pos.z;
            double dy = (double)node.y - pos.y;
            double distSq = dx * dx + dz * dz + dy * dy;
            if (!Double.isFinite(distSq)) {
                distSq = Double.MAX_VALUE;
            }
            withDists.add(new NodeDistance(node, distSq));
        }
        withDists.sort(Comparator.comparingDouble(n -> n.distSq));
        ArrayList<StreetGraphManager.StreetNode> result = new ArrayList<StreetGraphManager.StreetNode>();
        int stop = Math.min(limit, withDists.size());
        for (int i = 0; i < stop; ++i) {
            result.add(((NodeDistance)withDists.get((int)i)).node);
        }
        return result;
    }

    private static StreetGraphManager.StreetNode findClosestNode(Vec3 pos, Collection<StreetGraphManager.StreetNode> nodes) {
        StreetGraphManager.StreetNode closest = null;
        double minDistance = Double.MAX_VALUE;
        for (StreetGraphManager.StreetNode node : nodes) {
            double dx = (double)node.x + 0.5 - pos.x;
            double dz = (double)node.z + 0.5 - pos.z;
            double dy = (double)node.y - pos.y;
            double dist = dx * dx + dz * dz + dy * dy;
            if (!(dist < minDistance)) continue;
            minDistance = dist;
            closest = node;
        }
        return closest;
    }

    private static ClosestRoadPoint findClosestRoadPoint(Vec3 pos, Collection<StreetGraphManager.StreetNode> nodes, Map<String, StreetGraphManager.StreetNode> graph) {
        ClosestRoadPoint best = null;
        double minDistanceSq = Double.MAX_VALUE;
        double px = pos.x;
        double py = pos.y;
        double pz = pos.z;
        for (StreetGraphManager.StreetNode nodeA : nodes) {
            double ax = (double)nodeA.x + 0.5;
            double dx = ax - px;
            double ay = nodeA.y;
            double dy = ay - py;
            double az = (double)nodeA.z + 0.5;
            double dz = az - pz;
            double distSq = dx * dx + dy * dy + dz * dz;
            if (distSq < minDistanceSq) {
                minDistanceSq = distSq;
                best = new ClosestRoadPoint(new Vec3(ax, ay, az), nodeA, null, distSq);
            }
            if (nodeA.connections == null) continue;
            for (String connName : nodeA.connections) {
                double pdy;
                double projZ;
                double pdz;
                double wz;
                double wx;
                double t;
                double projX;
                double pdx;
                double pDistSq;
                StreetGraphManager.StreetNode nodeB = graph.get(connName);
                if (nodeB == null) continue;
                double bx = (double)nodeB.x + 0.5;
                double by = nodeB.y;
                double vx = bx - ax;
                double bz = (double)nodeB.z + 0.5;
                double vz = bz - az;
                double lenSq = vx * vx + vz * vz;
                if (!(lenSq > 0.0) || !((pDistSq = (pdx = (projX = ax + (t = Math.max(0.0, Math.min(1.0, ((wx = px - ax) * vx + (wz = pz - az) * vz) / lenSq))) * vx) - px) * pdx + (pdz = (projZ = az + t * vz) - pz) * pdz + (pdy = ay + t * (by - ay) - py) * pdy) < minDistanceSq)) continue;
                minDistanceSq = pDistSq;
                best = new ClosestRoadPoint(new Vec3(projX, ay + t * (by - ay), projZ), nodeA, nodeB, pDistSq);
            }
        }
        return best;
    }

    private static double getPathLength(List<StreetGraphManager.StreetNode> path) {
        if (path == null || path.size() < 2) {
            return 0.0;
        }
        double len = 0.0;
        for (int i = 0; i < path.size() - 1; ++i) {
            len += GPSPathfinder.distance(path.get(i), path.get(i + 1));
        }
        return len;
    }

    private static List<StreetGraphManager.StreetNode> runAStar(StreetGraphManager.StreetNode start, StreetGraphManager.StreetNode end, Map<String, StreetGraphManager.StreetNode> graph) {
        PriorityQueue<NodeWrapper> openSet = new PriorityQueue<NodeWrapper>(Comparator.comparingDouble(w -> w.fScore));
        HashMap<String, String> cameFrom = new HashMap<String, String>();
        HashMap<String, Double> gScore = new HashMap<String, Double>();
        HashSet<String> closedSet = new HashSet<String>();
        gScore.put(start.name, 0.0);
        openSet.add(new NodeWrapper(start, GPSPathfinder.h(start, end)));
        int iterations = 0;
        int maxIterations = 6000;
        while (!openSet.isEmpty() && ++iterations <= maxIterations) {
            StreetGraphManager.StreetNode current = openSet.poll().node;
            if (!closedSet.add(current.name)) continue;
            if (current.name.equals(end.name)) {
                return GPSPathfinder.reconstructPath(current.name, cameFrom, graph);
            }
            double currentG = gScore.getOrDefault(current.name, (Double)Double.MAX_VALUE);
            if (current.connections == null) continue;
            for (String neighborName : current.connections) {
                double tentativeG;
                StreetGraphManager.StreetNode neighbor = graph.get(neighborName);
                if (neighbor == null || !((tentativeG = currentG + GPSPathfinder.distance(current, neighbor)) < gScore.getOrDefault(neighborName, (Double)Double.MAX_VALUE))) continue;
                cameFrom.put(neighborName, current.name);
                gScore.put(neighborName, tentativeG);
                double fScore = tentativeG + GPSPathfinder.h(neighbor, end);
                openSet.add(new NodeWrapper(neighbor, fScore));
            }
        }
        return null;
    }

    private static double h(StreetGraphManager.StreetNode a, StreetGraphManager.StreetNode b) {
        return GPSPathfinder.distance(a, b);
    }

    private static double distance(StreetGraphManager.StreetNode a, StreetGraphManager.StreetNode b) {
        double dx = a.x - b.x;
        double dy = a.y - b.y;
        double dz = a.z - b.z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static double distance(StreetGraphManager.StreetNode node, Vec3 pos) {
        double dx = (double)node.x + 0.5 - pos.x;
        double dy = (double)node.y + 0.5 - pos.y;
        double dz = (double)node.z + 0.5 - pos.z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static List<StreetGraphManager.StreetNode> reconstructPath(String currentName, Map<String, String> cameFrom, Map<String, StreetGraphManager.StreetNode> graph) {
        ArrayList<StreetGraphManager.StreetNode> path = new ArrayList<StreetGraphManager.StreetNode>();
        String curr = currentName;
        while (curr != null) {
            StreetGraphManager.StreetNode n = graph.get(curr);
            if (n != null) {
                path.add(0, n);
            }
            curr = cameFrom.get(curr);
        }
        return path;
    }

    public static class ClosestRoadPoint {
        public final Vec3 point;
        public final StreetGraphManager.StreetNode nodeA;
        public final StreetGraphManager.StreetNode nodeB;
        public final double distanceSq;

        public ClosestRoadPoint(Vec3 point, StreetGraphManager.StreetNode nodeA, StreetGraphManager.StreetNode nodeB, double distanceSq) {
            this.point = point;
            this.nodeA = nodeA;
            this.nodeB = nodeB;
            this.distanceSq = distanceSq;
        }
    }

    private static class NodeDistance {
        final StreetGraphManager.StreetNode node;
        final double distSq;

        NodeDistance(StreetGraphManager.StreetNode node, double distSq) {
            this.node = node;
            this.distSq = distSq;
        }
    }

    private static class NodeWrapper {
        final StreetGraphManager.StreetNode node;
        final double fScore;

        NodeWrapper(StreetGraphManager.StreetNode node, double fScore) {
            this.node = node;
            this.fScore = fScore;
        }
    }
}
