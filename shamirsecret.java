package com.shamir;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigInteger;
import java.util.*;
import java.io.File;

public class ShamirSolver {
    
    public static void main(String[] args) {
        try {
            if (args.length < 1) {
                System.out.println("Usage: java ShamirSolver <input-file.json>");
                return;
            }
            
            String inputFile = args[0];
            ObjectMapper mapper = new ObjectMapper();
            JsonNode rootNode = mapper.readTree(new File(inputFile));
            
            // Parse keys
            JsonNode keysNode = rootNode.get("keys");
            int n = keysNode.get("n").asInt();
            int k = keysNode.get("k").asInt();
            
            System.out.println("Total roots provided: " + n);
            System.out.println("Minimum roots needed: " + k);
            
            // Parse and convert all roots
            List<BigInteger> roots = new ArrayList<>();
            Map<Integer, RootData> rootMap = new TreeMap<>();
            
            Iterator<String> fieldNames = rootNode.fieldNames();
            while (fieldNames.hasNext()) {
                String fieldName = fieldNames.next();
                if (!fieldName.equals("keys")) {
                    try {
                        int index = Integer.parseInt(fieldName);
                        JsonNode rootDataNode = rootNode.get(fieldName);
                        int base = rootDataNode.get("base").asInt();
                        String value = rootDataNode.get("value").asText();
                        rootMap.put(index, new RootData(base, value));
                    } catch (NumberFormatException e) {
                        // Skip non-numeric keys
                    }
                }
            }
            
            // Process roots in order
            for (RootData data : rootMap.values()) {
                BigInteger decimalValue = new BigInteger(data.value, data.base);
                roots.add(decimalValue);
                System.out.println("Root in base " + data.base + ": " + data.value + " = " + decimalValue);
            }
            
            // Use first k roots for reconstruction
            if (roots.size() < k) {
                System.err.println("Error: Not enough roots provided. Need " + k + ", got " + roots.size());
                return;
            }
            
            List<BigInteger> selectedRoots = roots.subList(0, k);
            
            // Reconstruct polynomial
            List<BigInteger> coefficients = reconstructPolynomial(selectedRoots);
            
            // The constant term (last coefficient) is the secret!
            BigInteger secret = coefficients.get(coefficients.size() - 1);
            
            System.out.println("\n=== RESULTS ===");
            System.out.println("Polynomial degree: " + (coefficients.size() - 1));
            System.out.println("Coefficients (from highest to constant term):");
            for (int i = 0; i < coefficients.size(); i++) {
                System.out.println("a[" + (coefficients.size() - 1 - i) + "] = " + coefficients.get(i));
            }
            System.out.println("\nSecret (constant term c): " + secret);
            
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    static class RootData {
        int base;
        String value;
        
        RootData(int base, String value) {
            this.base = base;
            this.value = value;
        }
    }
    
    // Reconstruct polynomial from roots: P(x) = (x - r1)(x - r2)...(x - rk)
    private static List<BigInteger> reconstructPolynomial(List<BigInteger> roots) {
        // Start with polynomial [1] (constant term)
        List<BigInteger> poly = new ArrayList<>();
        poly.add(BigInteger.ONE);
        
        for (BigInteger root : roots) {
            // Multiply current polynomial by (x - root)
            poly = multiplyPolynomials(poly, Arrays.asList(BigInteger.ONE, root.negate()));
        }
        
        return poly;
    }
    
    // Multiply two polynomials represented as coefficient arrays
    private static List<BigInteger> multiplyPolynomials(List<BigInteger> poly1, List<BigInteger> poly2) {
        int resultSize = poly1.size() + poly2.size() - 1;
        List<BigInteger> result = new ArrayList<>(Collections.nCopies(resultSize, BigInteger.ZERO));
        
        for (int i = 0; i < poly1.size(); i++) {
            for (int j = 0; j < poly2.size(); j++) {
                BigInteger product = poly1.get(i).multiply(poly2.get(j));
                result.set(i + j, result.get(i + j).add(product));
            }
        }
        
        return result;
    }
}