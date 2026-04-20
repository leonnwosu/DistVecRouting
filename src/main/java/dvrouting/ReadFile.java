package dvrouting;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.Set;

public class ReadFile {

    // Template for storing link records read from the input file
    public static class LinkRecord {
        public final int nodeA;
        public final int nodeB;
        public final int cost;

        // constructor to initialize the link record
        public LinkRecord(int nodeA, int nodeB, int cost) {
            this.nodeA = nodeA;
            this.nodeB = nodeB;
            this.cost = cost;
        }
    }

    public static List<LinkRecord> read(String filePath) {
        // List to store valid link records, Set to track unique nodes, and Map to track node degrees
        List<LinkRecord> links = new ArrayList<>();
        // Set to track unique nodes and ensure we do not exceed the maximum node count
        Set<Integer> allNodes = new HashSet<>();
        // Map to track the degree of each node and ensure we do not exceed the maximum links per node
        Map<Integer, Integer> degree = new HashMap<>();

        try {
            File file = new File(filePath);
            Scanner input = new Scanner(file);

            int lineNumber = 0;
            while (input.hasNextLine()) {
                lineNumber++;
                String line = input.nextLine().trim();

                if (line.isEmpty()) {
                    continue;
                }

                // Split the line by whitespace into parts and validate the format (should contain exactly 3 numbers)
                String[] parts = line.split("\\s+");
                if (parts.length != 3) {
                    // Close the scanner before throwing an exception to prevent resource leaks
                    input.close();
                    throw new IllegalArgumentException(
                            "Invalid format at line " + lineNumber + ": expected 3 numbers.");
                }

                int a = Integer.parseInt(parts[0]);
                int b = Integer.parseInt(parts[1]);
                int cost = Integer.parseInt(parts[2]);

                if (a == b) {
                    input.close();
                    throw new IllegalArgumentException("Self-links are not allowed at line " + lineNumber + ".");
                }

                if (cost < 0) {
                    input.close();
                    throw new IllegalArgumentException(
                            "Link cost cannot be negative at line " + lineNumber + ".");
                }

                allNodes.add(a);
                allNodes.add(b);
                if (allNodes.size() > 6) {
                    input.close();
                    throw new IllegalArgumentException("Input exceeds maximum node count (6).");
                }

                int degreeA = degree.getOrDefault(a, 0) + 1;
                int degreeB = degree.getOrDefault(b, 0) + 1;
                degree.put(a, degreeA);
                degree.put(b, degreeB);

                if (degreeA > 4 || degreeB > 4) {
                    input.close();
                    throw new IllegalArgumentException(
                            "Input exceeds maximum links per node (4) at line " + lineNumber + ".");
                }

                links.add(new LinkRecord(a, b, cost));
            }

            input.close();
        } catch (FileNotFoundException e) {
            throw new IllegalArgumentException("File not found: " + filePath, e);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Input file contains non-integer values.", e);
        }

        return links;
    }
}