package com.mhmd.gui_droneroutingproblem_pga;

public class Node {
    private int id;
    private double x;
    private double y;
    private NodeType type;

    public Node(int id, double x, double y) {
        this.id = id;
        this.x = x;
        this.y = y;
    }

    public int getId() { return id; }
    public double getX() { return x; }
    public double getY() { return y; }

    public NodeType getType() {
        return type;
    }

    public void setType(NodeType type) {
        this.type = type;
    }
}