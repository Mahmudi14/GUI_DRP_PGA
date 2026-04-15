package com.mhmd.gui_droneroutingproblem_pga;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Individu {

    private int[] kromosom;
    private List<Integer> decodedRoute;

    private Double fitness;
    private boolean feasible;
    private double totalDistance;
    private double totalEnergy;
    private int rechargeCount;

    public Individu(int[] kromosom) {
        if (kromosom == null || kromosom.length == 0) {
            throw new IllegalArgumentException("Kromosom tidak valid");
        }
        this.kromosom = kromosom.clone();
        this.decodedRoute = new ArrayList<>();
        this.fitness = null;
        this.feasible = false;
        this.totalDistance = 0.0;
        this.totalEnergy = 0.0;
        this.rechargeCount = 0;
    }

    public int[] getKromosom() {
        return kromosom.clone();
    }

    public int getGen(int index) {
        return kromosom[index];
    }

    public void setGen(int index, int nilai) {
        kromosom[index] = nilai;
    }

    public int kromosomSize() {
        return kromosom.length;
    }

    public List<Integer> getDecodedRoute() {
        return new ArrayList<>(decodedRoute);
    }

    public void setDecodedRoute(List<Integer> decodedRoute) {
        this.decodedRoute = new ArrayList<>(decodedRoute);
    }

    public double getFitness() {
        return fitness != null ? fitness : 0.0;
    }

    public void setFitness(double fitness) {
        this.fitness = fitness;
    }

    public boolean isFeasible() {
        return feasible;
    }

    public void setFeasible(boolean feasible) {
        this.feasible = feasible;
    }

    public double getTotalDistance() {
        return totalDistance;
    }

    public void setTotalDistance(double totalDistance) {
        this.totalDistance = totalDistance;
    }

    public double getTotalEnergy() {
        return totalEnergy;
    }

    public void setTotalEnergy(double totalEnergy) {
        this.totalEnergy = totalEnergy;
    }

    public int getRechargeCount() {
        return rechargeCount;
    }

    public void setRechargeCount(int rechargeCount) {
        this.rechargeCount = rechargeCount;
    }

    public Individu copy() {
        Individu clone = new Individu(this.kromosom);
        clone.setDecodedRoute(this.decodedRoute);
        clone.setFitness(this.getFitness());
        clone.setFeasible(this.isFeasible());
        clone.setTotalDistance(this.totalDistance);
        clone.setTotalEnergy(this.totalEnergy);
        clone.setRechargeCount(this.rechargeCount);
        return clone;
    }

    @Override
    public String toString() {
        return "Genotype=" + Arrays.toString(kromosom)
                + ", DecodedRoute=" + decodedRoute
                + ", Fitness=" + String.format("%.8f", fitness)
                + ", Feasible=" + feasible
                + ", Distance=" + String.format("%.6f", totalDistance)
                + ", Energy=" + String.format("%.6f", totalEnergy)
                + ", RechargeCount=" + rechargeCount;
    }
}
