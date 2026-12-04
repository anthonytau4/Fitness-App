package nz.fitness.tracker;

final class ShakeMath {
    static double protein(String perServing, String servings) {
        double grams = Double.parseDouble(perServing.trim().replace(',', '.'));
        double quantity = Double.parseDouble(servings.trim().replace(',', '.'));
        if (!Double.isFinite(grams) || !Double.isFinite(quantity) || grams < 0 ||
                grams > 200 || quantity <= 0 || quantity > 20 || grams * quantity > 500) {
            throw new IllegalArgumentException("Check the amounts from your label");
        }
        return Math.round(grams * quantity * 10) / 10.0;
    }
    static long elapsed(long now, long logged) { return Math.max(0, now - logged); }
    static long remaining(long now, long target) { return Math.max(0, target - now); }
}
