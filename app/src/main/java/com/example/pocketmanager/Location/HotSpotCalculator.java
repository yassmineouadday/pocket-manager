package com.example.pocketmanager.Location;

import java.util.ArrayList;
import java.util.List;

public class HotSpotCalculator {
    
    private static final double CLUSTER_RADIUS_KM = 1.0; // Rayon de 1km pour un cluster
    private static final double EARTH_RADIUS_KM = 6371.0;

    /**
     * Calcule les clusters de dépenses à partir des positions
     */
    public static List<HotSpot> calculateHotSpots(List<LocationEntity> locations, 
                                                   List<Double> amounts) {
        List<HotSpot> hotSpots = new ArrayList<>();
        List<Boolean> processed = new ArrayList<>();
        
        // Initialiser les indices non traités
        for (int i = 0; i < locations.size(); i++) {
            processed.add(false);
        }

        // Pour chaque localisation non traitée
        for (int i = 0; i < locations.size(); i++) {
            if (processed.get(i)) continue;

            LocationEntity currentLoc = locations.get(i);
            HotSpot hotSpot = new HotSpot(currentLoc.latitude, currentLoc.longitude);
            hotSpot.addExpense(amounts.get(i));
            processed.set(i, true);

            // Trouver tous les points proches (dans le rayon)
            for (int j = i + 1; j < locations.size(); j++) {
                if (processed.get(j)) continue;

                LocationEntity otherLoc = locations.get(j);
                double distance = calculateDistance(
                    currentLoc.latitude, currentLoc.longitude,
                    otherLoc.latitude, otherLoc.longitude
                );

                // Si dans le rayon, ajouter au cluster
                if (distance <= CLUSTER_RADIUS_KM) {
                    hotSpot.addExpense(amounts.get(j));
                    processed.set(j, true);
                }
            }

            hotSpots.add(hotSpot);
        }

        // Calculer les couleurs basées sur l'intensité
        assignColors(hotSpots);
        return hotSpots;
    }

    /**
     * Calcule la distance en km entre deux points GPS
     */
    private static double calculateDistance(double lat1, double lon1, 
                                           double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                   Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                   Math.sin(dLon / 2) * Math.sin(dLon / 2);

        double c = 2 * Math.asin(Math.sqrt(a));
        return EARTH_RADIUS_KM * c;
    }

    /**
     * Attribue les couleurs en fonction du montant total
     */
    private static void assignColors(List<HotSpot> hotSpots) {
        if (hotSpots.isEmpty()) return;

        // Trouver min et max
        double maxAmount = hotSpots.stream()
            .mapToDouble(h -> h.totalAmount)
            .max()
            .orElse(0);

        for (HotSpot hotSpot : hotSpots) {
            double ratio = hotSpot.totalAmount / maxAmount;

            if (ratio > 0.66) {
                // Rouge = élevé
                hotSpot.color = 0xFFE53935; // Red 600
            } else if (ratio > 0.33) {
                // Orange = moyen
                hotSpot.color = 0xFFF57C00; // Orange 700
            } else {
                // Bleu = bas
                hotSpot.color = 0xFF1976D2; // Blue 700
            }
        }
    }

    /**
     * Obtient le rayon adapté basé sur le zoom
     */
    public static int getRadiusPx(double zoomLevel) {
        // À zoom 13, rayon de 30px ; à zoom 15, rayon de 50px
        return (int) (20 + (zoomLevel - 13) * 5);
    }
}
