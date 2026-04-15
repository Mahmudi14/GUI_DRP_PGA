package com.mhmd.gui_droneroutingproblem_pga;

import java.io.File;
import java.io.PrintWriter;
import java.io.BufferedReader;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.List;

public class DatasetUtils {

    public static void saveToCsv(File file, Node[] nodes) throws Exception {
        try (PrintWriter writer = new PrintWriter(file)) {
            writer.println("id,x,y");

            for (Node node : nodes) {
                writer.printf("%d,%.4f,%.4f%n",
                        node.getId(),
                        node.getX(),
                        node.getY()
                );
            }
        }
    }

    public static Node[] loadFromCsv(File file) throws Exception {
        List<Node> nodes = new ArrayList<>();

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            boolean firstLine = true;

            while ((line = br.readLine()) != null) {
                line = line.trim();

                if (line.isEmpty()) {
                    continue;
                }

                if (firstLine) {
                    firstLine = false;
                    // skip header
                    continue;
                }

                String[] parts = line.split(",");

                if (parts.length < 3) {
                    throw new IllegalArgumentException("Format CSV tidak valid. Minimal harus ada kolom id,x,y");
                }

                int id = Integer.parseInt(parts[0].trim());
                double x = Double.parseDouble(parts[1].trim());
                double y = Double.parseDouble(parts[2].trim());

                Node node = new Node(id, x, y);
                nodes.add(node);
            }
        }

        return nodes.toArray(new Node[0]);
    }

}