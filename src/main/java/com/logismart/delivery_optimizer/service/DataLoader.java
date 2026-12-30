package com.logismart.delivery_optimizer.service;

import com.logismart.delivery_optimizer.model.DistanceMatrix;
import com.logismart.delivery_optimizer.model.Order;
import com.logismart.delivery_optimizer.model.Priority;
import com.logismart.delivery_optimizer.model.Vehicle;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads the three CSV files from src/main/resources/data.
 * If a number is bad, it stops with a message that names the file and the line.
 */
public class DataLoader {

    public List<Order> loadOrders(String resource) {
        List<Order> orders = new ArrayList<>();
        List<String[]> rows = readRows(resource);
        for (int i = 0; i < rows.size(); i++) {
            String[] c = rows.get(i);
            try {
                orders.add(new Order(c[0], c[1], c[2],
                        Double.parseDouble(c[3]), Double.parseDouble(c[4]),
                        Priority.parse(c[5]), c[6], c[7],
                        Double.parseDouble(c[8]), Double.parseDouble(c[9]),
                        Double.parseDouble(c[10]), Double.parseDouble(c[11]), c[12]));
            } catch (RuntimeException e) {
                throw new DataLoadException(resource + " line " + (i + 2) + ": " + e.getMessage(), e);
            }
        }
        return orders;
    }

    public List<Vehicle> loadVehicles(String resource) {
        List<Vehicle> vehicles = new ArrayList<>();
        List<String[]> rows = readRows(resource);
        for (int i = 0; i < rows.size(); i++) {
            String[] c = rows.get(i);
            try {
                vehicles.add(new Vehicle(c[0], c[1], c[2],
                        Double.parseDouble(c[3]), Double.parseDouble(c[4]), c[5],
                        Integer.parseInt(c[6])));
            } catch (RuntimeException e) {
                throw new DataLoadException(resource + " line " + (i + 2) + ": " + e.getMessage(), e);
            }
        }
        return vehicles;
    }

    public DistanceMatrix loadMatrix(String resource) {
        List<String> lines = readLines(resource);
        String[] header = lines.get(0).split(",", -1);
        List<String> names = new ArrayList<>();
        for (int i = 1; i < header.length; i++) {
            names.add(header[i].trim());
        }
        double[][] km = new double[names.size()][names.size()];
        for (int r = 0; r < names.size(); r++) {
            String[] c = lines.get(r + 1).split(",", -1);
            for (int k = 0; k < names.size(); k++) {
                try {
                    km[r][k] = Double.parseDouble(c[k + 1]);
                } catch (RuntimeException e) {
                    throw new DataLoadException(resource + " line " + (r + 2) + ": " + e.getMessage(), e);
                }
            }
        }
        return new DistanceMatrix(names, km);
    }

    // ---- helpers ----

    private List<String[]> readRows(String resource) {
        List<String> lines = readLines(resource);
        List<String[]> rows = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {           // skip the header line
            rows.add(lines.get(i).split(",", -1));
        }
        return rows;
    }

    private List<String> readLines(String resource) {
        InputStream in = getClass().getResourceAsStream(resource);
        if (in == null) {
            throw new DataLoadException("File not found: " + resource, null);
        }
        try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            List<String> lines = new ArrayList<>();
            String line;
            while ((line = r.readLine()) != null) {
                if (!line.isBlank()) {
                    lines.add(line);
                }
            }
            return lines;
        } catch (IOException e) {
            throw new DataLoadException("Cannot read " + resource, e);
        }
    }
}
