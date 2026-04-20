package dvrouting;

import java.util.List;
import java.util.Scanner;

public class Main {

    private static final int INFINITY = 16;

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        String filePath;
        if (args.length > 0) {
            filePath = args[0];
        } else {
            System.out.print("Enter path to input topology file: ");
            filePath = scanner.nextLine().trim();
        }

        List<ReadFile.LinkRecord> links;
        try {
            links = ReadFile.read(filePath);
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
            scanner.close();
            return;
        }

        DistanceVectorSimulator simulator = new DistanceVectorSimulator(links, INFINITY);

        System.out.println("\nInitial state:");
        printTables(simulator);

        while (true) {
            System.out.println("\nChoose action:");
            System.out.println("1) Show tables");
            System.out.println("2) Single step");
            System.out.println("3) Run until stable");
            System.out.println("4) Adjust link cost (use 16 for failure)");
            System.out.println("5) Exit");
            System.out.print("Enter choice: ");

            String choice = scanner.nextLine().trim();

            if ("1".equals(choice)) {
                printTables(simulator);
            } else if ("2".equals(choice)) {
                boolean changed = simulator.step();
                System.out.println("\nAfter one cycle (cycle " + simulator.getCycles() + "):");
                printTables(simulator);
                if (!changed) {
                    System.out.println("Stable state reached.");
                }
            } else if ("3".equals(choice)) {
                DistanceVectorSimulator.RunResult result = simulator.runUntilStable();
                System.out.println("\nRun completed.");
                System.out.println("Cycles in this run: " + result.stepsTaken);
                System.out.printf("Elapsed time: %.3f ms%n", result.elapsedMs);
                System.out.println("Total cycles since start: " + simulator.getCycles());
                printTables(simulator);
                if (result.stableReached) {
                    System.out.println("Stable state reached.");
                } else if (result.hitStepLimit) {
                    System.out.println("Stopped after maximum step limit without reaching stable state.");
                }
            } else if ("4".equals(choice)) {
                try {
                    System.out.print("Node A: ");
                    int a = Integer.parseInt(scanner.nextLine().trim());
                    System.out.print("Node B: ");
                    int b = Integer.parseInt(scanner.nextLine().trim());
                    System.out.print("New cost: ");
                    int cost = Integer.parseInt(scanner.nextLine().trim());

                    simulator.updateLinkCost(a, b, cost);
                    System.out.println("Link cost updated. Continue with single-step or auto-run.");
                } catch (NumberFormatException e) {
                    System.out.println("Invalid number format.");
                } catch (IllegalArgumentException e) {
                    System.out.println("Error: " + e.getMessage());
                }
            } else if ("5".equals(choice)) {
                break;
            } else {
                System.out.println("Unknown choice.");
            }
        }

        scanner.close();
    }

    private static void printTables(DistanceVectorSimulator simulator) {
        System.out.println("\nDistance Vector Tables");
        System.out.println(simulator.distanceVectorTableAsString());

        System.out.println("Routing Tables");
        System.out.println(simulator.routingTableAsString());
    }
}