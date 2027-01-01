package view;

public class Pair implements Comparable<Pair> {
    public final double x;
    public final double y;

    public Pair(double x, double y) {
        this.x = x;
        this.y = y;
    }

    @Override
    public String toString() {
        return x + " " + y;
    }

    @Override
    public int compareTo(Pair other) {
        int cmp = Double.compare(this.x, other.x);
        return cmp != 0 ? cmp : Double.compare(this.y, other.y);
    }
}
