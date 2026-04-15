package com.mhmd.gui_droneroutingproblem_pga;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class ParthenoGeneticAlgorithm {

    // ==========================================
    // Parameter ParthenoGenetic
    // ==========================================
    private Integer populationSize = null;
    private Integer maxGeneration = null;
    private final int numGroups = 5;         // Aturan reproduksi IPGA (5 grup)

    // ==========================================
    // Parameter Model Matematika (Konstanta & Penalti)
    // ==========================================
    private final double alpha = 1.0;        // Faktor konversi jarak ke energi
    private final double lambda = 10.0;      // Bobot penalti eksterior

    // ==========================================
    // Parameter Drone Routing Problem
    // ==========================================
    private Integer depot = null;            // Indeks titik awal/akhir
    private int numVertex;                   // Total node (depot + customers + stations)
    private int numStation;                  // Jumlah total stasiun
    private double batteryCap;               // Kapasitas baterai (B)

    private int[] customers;                 // Array indeks khusus pelanggan
    private int[] stations;                  // Array indeks khusus stasiun pengisian

    private double[][] distanceMatrix = null;
    private double[][] energyMatrix = null;

    // ==========================================
    // Hasil Proses PGA (untuk GUI)
    // ==========================================
    private Individu bestIndividu = null;
    private final List<Double> fitnessHistory = new ArrayList<>();
    private final List<Individu> bestPerGeneration = new ArrayList<>();
    private final List<Individu[]> populationPerGeneration = new ArrayList<>();

    // ==========================================
    // Utilitas & Helper (Tools)
    // ==========================================
    private final Random rand = new Random();

    // ==========================================
    // Konstruktor (Inisialisasi ParthenoGenetic Algorithm)
    // ==========================================
    public ParthenoGeneticAlgorithm(int populationSize, int maxGeneration) {
        this.populationSize = populationSize;
        this.maxGeneration = maxGeneration;
    }

    // ==========================================
    // Persiapan Lanskap Biaya (Cost Matrices)
    // ==========================================
    public void setCoordinate(Node[] nodes) {
        // Membangun matriks ketetanggaan (jarak Euclidean) antar titik
        this.distanceMatrix = buildAdjacencyMatrix(nodes);
        this.numVertex = this.distanceMatrix.length;

        // Menginisialisasi matriks konsumsi energi
        this.energyMatrix = new double[this.numVertex][this.numVertex];
        for (int i = 0; i < this.numVertex; i++) {
            for (int j = 0; j < this.numVertex; j++) {
                // Asumsi model fisik: Konsumsi energi berbanding lurus dengan jarak (E = d * alpha)
                this.energyMatrix[i][j] = this.distanceMatrix[i][j] * this.alpha;
            }
        }
    }

    // ==========================================
    // Konfigurasi Parameter DRP
    // ==========================================
    public void setParameterDRP(Node[] nodes, double batteryCap) {
        if (nodes == null || nodes.length == 0) {
            throw new IllegalArgumentException("Node tidak boleh kosong.");
        }

        this.batteryCap = batteryCap;
        this.numVertex = nodes.length;

        List<Integer> customerList = new ArrayList<>();
        List<Integer> stationList = new ArrayList<>();

        Integer foundDepot = null;

        for (int i = 0; i < nodes.length; i++) {
            if (nodes[i] == null) {
                throw new IllegalArgumentException("Node pada indeks " + i + " bernilai null.");
            }

            if (nodes[i].getType() == null) {
                throw new IllegalStateException("Type node pada indeks " + i + " belum di-set.");
            }

            switch (nodes[i].getType()) {
                case DEPOT:
                    if (foundDepot != null) {
                        throw new IllegalStateException("Hanya boleh ada satu depot.");
                    }
                    foundDepot = i;
                    break;

                case STATION:
                    stationList.add(i);
                    break;

                case CUSTOMER:
                    customerList.add(i);
                    break;

                default:
                    throw new IllegalStateException("Type node tidak dikenali pada indeks " + i);
            }
        }

        if (foundDepot == null) {
            throw new IllegalStateException("Depot belum ditentukan.");
        }

        this.depot = foundDepot;
        this.numStation = stationList.size();

        this.stations = new int[stationList.size()];
        for (int i = 0; i < stationList.size(); i++) {
            this.stations[i] = stationList.get(i);
        }

        this.customers = new int[customerList.size()];
        for (int i = 0; i < customerList.size(); i++) {
            this.customers[i] = customerList.get(i);
        }
    }

    public Individu getBestIndividu() {
        return copyIndividu(bestIndividu);
    }

    public List<Double> getFitnessHistory() {
        return new ArrayList<>(fitnessHistory);
    }

    public List<Individu> getBestPerGeneration() {
        List<Individu> result = new ArrayList<>();
        for (Individu ind : bestPerGeneration) {
            result.add(copyIndividu(ind));
        }
        return result;
    }

    public List<Individu[]> getPopulationPerGeneration() {
        List<Individu[]> result = new ArrayList<>();
        for (Individu[] pop : populationPerGeneration) {
            result.add(copyPopulation(pop));
        }
        return result;
    }

    public Individu run() {
        // reset hasil lama
        this.bestIndividu = null;
        this.fitnessHistory.clear();
        this.bestPerGeneration.clear();
        this.populationPerGeneration.clear();

        // validasi parameter minimum
        if (this.populationSize == null || this.populationSize <= 0) {
            throw new IllegalStateException("Population size belum valid.");
        }
        if (this.maxGeneration == null || this.maxGeneration <= 0) {
            throw new IllegalStateException("Max generation belum valid.");
        }
        if (this.distanceMatrix == null) {
            throw new IllegalStateException("Koordinat / matriks jarak belum di-set.");
        }
        if (this.depot == null) {
            throw new IllegalStateException("Parameter DRP belum lengkap. Depot belum di-set.");
        }
        if (this.customers == null || this.customers.length == 0) {
            throw new IllegalStateException("Customer belum terbentuk. Pastikan setParameterDRP() sudah dipanggil.");
        }

        Individu[] population = initializationPopulation();
        population = evaluate(population);
        population = sort(population);

        // simpan kondisi awal generasi 0
        Individu initialBest = copyIndividu(population[0]);
        this.bestIndividu = copyIndividu(initialBest);
        this.bestPerGeneration.add(copyIndividu(initialBest));
        this.fitnessHistory.add(initialBest.getFitness());
        this.populationPerGeneration.add(copyPopulation(population));

        System.out.println("Generasi 0 | Best Fitness: " + initialBest.getFitness());

        for (int gen = 1; gen <= this.maxGeneration; gen++) {
            Individu[] parentPool = selection(population);
            population = mutation(parentPool);
            population = evaluate(population);
            population = sort(population);

            Individu bestInGen = copyIndividu(population[0]);

            if (this.bestIndividu == null || bestInGen.getFitness() > this.bestIndividu.getFitness()) {
                this.bestIndividu = copyIndividu(bestInGen);
            }

            this.bestPerGeneration.add(copyIndividu(bestInGen));
            this.fitnessHistory.add(bestInGen.getFitness());
            this.populationPerGeneration.add(copyPopulation(population));

            System.out.println("Generasi " + gen + " | Best Fitness: " + bestInGen.getFitness());
        }

        return copyIndividu(this.bestIndividu);
    }

    // ==========================================
    // Inisialisasi Populasi Awal (Initialization)
    // ==========================================
    private Individu[] initializationPopulation() {
        Individu[] population = new Individu[this.populationSize];

        // Validasi Pra-syarat
        // Memastikan seluruh parameter dan algoritma telah siap
        if (this.populationSize == null
                || this.maxGeneration == null
                || this.distanceMatrix == null
                || this.depot == null
                || this.customers == null) {
            throw new IllegalStateException("Parameter algoritma belum lengkap.");
        }

        // Pembentukan Kromosom Individu
        for (int i = 0; i < population.length; i++) {
            // Menyalin daftar pelanggan murni (tanpa depot & stasiun)
            List<Integer> tempList = new ArrayList<>();
            for (int c : this.customers) {
                tempList.add(c);
            }

            // Pengacakan
            // Menciptakan keragaman genetika awal tanpa merusak struktur dasar rute
            Collections.shuffle(tempList);

            // Konstruksi Struktur Kromosom: [Depot] -> [Pelanggan 1..N] -> [Depot]
            // Ukuran array ditambah 2 untuk mengakomodasi depot awal dan depot akhir
            int[] k = new int[tempList.size() + 2];

            // Constraint wajib: Menetapkan depot di titik keberangkatan dan kepulangan
            k[0] = this.depot;
            k[k.length - 1] = this.depot;

            // Memasukkan hasil permutasi pelanggan ke bagian tengah kromosom
            for (int j = 1; j < k.length - 1; j++) {
                k[j] = tempList.get(j - 1);
            }

            // Instansiasi individu baru ke dalam populasi
            population[i] = new Individu(k);
        }

        return population;
    }

    // ==========================================
    // Evaluasi Fitneess
    // ==========================================
    private Individu[] evaluate(Individu[] population) {
        // Penyalinan Populasi (Mencegah Mutasi Referensi)
        Individu[] pop = new Individu[population.length];
        for (int i = 0; i < pop.length; i++) {
            pop[i] = population[i];
        }

        // Evaluasi Kromosom Individu
        for (int i = 0; i < pop.length; i++) {
            Individu individu = pop[i];
            int[] kromosom = individu.getKromosom();

            // Validasi Struktur Dasar
            // Harus memiliki > 2 node dan diapit oleh depot
            if (kromosom == null || kromosom.length < 2
                    || kromosom[0] != this.depot
                    || kromosom[kromosom.length - 1] != this.depot) {

                individu.setDecodedRoute(new ArrayList<>());
                individu.setFeasible(false);
                individu.setTotalEnergy(Double.MAX_VALUE);
                individu.setTotalDistance(Double.MAX_VALUE);
                individu.setRechargeCount(0);
                individu.setFitness(0.0);
                continue;
            }

            // Inisialisasi Parameter Rute
            List<Integer> decodedRoute = new ArrayList<>();
            decodedRoute.add(this.depot); // Memulai perjalanan dari depot

            double totalEnergy = 0.0;
            double totalDistance = 0.0;
            double remainingBattery = this.batteryCap; // Baterai penuh saat start
            int currentNode = this.depot;
            int rechargeCount = 0;
            boolean isFeasible = true;

            // Konstruksi Rute Dinamis (Membaca kromosom pelanggan ke pelanggan)
            for (int j = 1; j < kromosom.length; j++) {
                int nextNode = kromosom[j];

                // Guard untuk mencegah infinite loop jika algoritma terjebak (stagnan)
                int guard = 0;
                while (true) {
                    guard++;
                    // Batas toleransi infinite loop: total node + margin error
                    if (guard > this.numVertex + 5) {
                        isFeasible = false;
                        break;
                    }

                    double energyToNext = this.energyMatrix[currentNode][nextNode];

                    // =========================
                    // Tujuan berikutnya adalah Depot (Kepulangan)
                    // =========================
                    if (nextNode == this.depot) {
                        // Bisa langsung ke depot
                        if (remainingBattery >= energyToNext) {
                            decodedRoute.add(nextNode);
                            totalEnergy += energyToNext;
                            totalDistance += this.distanceMatrix[currentNode][nextNode];
                            remainingBattery -= energyToNext;
                            currentNode = nextNode;
                            break; // selesai
                        }

                        // Tidak bisa langsung, cari recharge node dulu
                        int selectedRechargeNode = findBestRechargeNodeToSafeMove(
                                currentNode, nextNode, remainingBattery);

                        // Dead-end (Gagal pulang dan tidak ada stasiun terjangkau)
                        if (selectedRechargeNode == -1) {
                            isFeasible = false;
                            break;
                        }

                        // Eksekusi pergerakan ke Stasiun
                        double energyToRecharge = this.energyMatrix[currentNode][selectedRechargeNode];
                        decodedRoute.add(selectedRechargeNode);
                        totalEnergy += energyToRecharge;
                        totalDistance += this.distanceMatrix[currentNode][selectedRechargeNode];
                        remainingBattery -= energyToRecharge;
                        currentNode = selectedRechargeNode;

                        // Pengisian Daya (Recharge)
                        remainingBattery = this.batteryCap;
                        rechargeCount++;
                        // Loop berlanjut untuk mengevaluasi rute dari Stasiun -> Depot
                    }

                    // =========================
                    // Target berikutnya adalah customer
                    // =========================
                    else {
                        double batteryAfterMove = remainingBattery - energyToNext;

                        // Bisa langsung ke customer dan setelah tiba masih bisa ke recharge node
                        if (remainingBattery >= energyToNext
                                && canReachRechargeNode(nextNode, batteryAfterMove)) {

                            decodedRoute.add(nextNode);
                            totalEnergy += energyToNext;
                            totalDistance += this.distanceMatrix[currentNode][nextNode];
                            remainingBattery = batteryAfterMove;
                            currentNode = nextNode;
                            break; // Selesai dan pindah ke pelanggan di indeks kromosom berikutnya
                        }

                        // Baterai kritis, cari titik singgah untuk mengisi cas
                        int selectedRechargeNode = findBestRechargeNodeToSafeMove(
                                currentNode, nextNode, remainingBattery);

                        // Dead-end terdeteksi
                        if (selectedRechargeNode == -1) {
                            isFeasible = false;
                            break;
                        }

                        // Eksekusi pergerakan ke Stasiun
                        double energyToRecharge = this.energyMatrix[currentNode][selectedRechargeNode];
                        decodedRoute.add(selectedRechargeNode);
                        totalEnergy += energyToRecharge;
                        totalDistance += this.distanceMatrix[currentNode][selectedRechargeNode];
                        remainingBattery -= energyToRecharge;
                        currentNode = selectedRechargeNode;

                        // Pengisian Daya (Recharge)
                        remainingBattery = this.batteryCap;
                        rechargeCount++;
                        // Loop berlanjut untuk mencoba pergerakan dari Stasiun -> Pelanggan target
                    }
                }// End of while-loop

                // Jika di tengah pencarian rute terbukti tidak feasible, hentikan dekoding
                if (!isFeasible) {
                    break;
                }
            }// End of kromosom loop

            // Pembaharuan Properti Individu
            individu.setDecodedRoute(decodedRoute);
            individu.setFeasible(isFeasible);
            individu.setTotalEnergy(totalEnergy);
            individu.setTotalDistance(totalDistance);
            individu.setRechargeCount(rechargeCount);

            // Kalkulasi Fitness (Strict Penalty)
            // Memaksimalkan fitness. Rute yang tidak feasible langsung dieksekusi mati (0.0).
            // Rute feasible dinormalisasi agar nilai minimum cost = fitness maksimum (mendekati 1.0)
            if (!isFeasible) {
                individu.setFitness(0.0);
            } else {
                double normalizedFitness = 1.0 / (1.0 + totalEnergy);
                individu.setFitness(normalizedFitness);
            }
        }// End of population loop

        return pop;
    }

    // ==========================================
    // Seleksi Induk (Parent Selection)
    // ==========================================
    private Individu[] selection(Individu[] population) {
        int K = population.length;

        // Perangkingan (Ranking)
        // Mengurutkan populasi berdasarkan nilai fitness (terbaik berada di indeks awal)
        Individu[] rankedPopulation = new Individu[K];
        rankedPopulation = sort(population);

        // Pembagian Grup Berdasarkan Peringkat Fitness
        // Peringkat (rankJ) dihitung terbalik: Individu terbaik (idx 0) mendapat rank K,
        // sedangkan individu terburuk mendapat rank 1.
        double sumKminusJ_GrupGanjil = 0.0;
        double sumKminusJ_GrupGenap = 0.0;

        for (int idx = 0; idx < K; idx++) {
            int rankJ = K - idx;

            if (rankJ % 2 != 0) {
                sumKminusJ_GrupGanjil += (K - rankJ);
            } else {
                sumKminusJ_GrupGenap += (K - rankJ);
            }
        }

        //Menghitung probabilitas
        double theta = 0.5; // Parameter pengontrol bobot keseimbangan (balancing factor)
        double[] p = new double[K];
        double sumP = 0.0;

        for (int idx = 0; idx < K; idx++) {
            int i = K - idx; // Nilai peringkat individu saat ini

            // Menyilangkan pengaruh grup: probabilitas individu di grup ganjil
            // dipengaruhi oleh jumlahan grup genap, begitu pun sebaliknya.
            double sumOtherGroup;
            if (i % 2 != 0) {
                sumOtherGroup = sumKminusJ_GrupGenap;
            } else {
                sumOtherGroup = sumKminusJ_GrupGanjil;
            }

            // Kalkulasi matematis probabilitas seleksi berdasarkan formula IPGA
            double term1 = (2.0 * (i - 1) / (K * (K - 1))) * theta;
            double term2 = (4.0 * (1.0 - theta) / (Math.pow(K, 2) * (K - 1))) * sumOtherGroup;

            p[idx] = term1 + term2;

            sumP += p[idx]; // Menghitung total probabilitas (seharusnya mendekati 1.0)
        }

        // Roulette Wheel Selection (RWS)
        // Membangun array probabilitas kumulatif (Cumulative Distribution Function)
        double[] cumulativeP = new double[K];
        cumulativeP[0] = p[0];
        for (int idx = 1; idx < K; idx++) {
            cumulativeP[idx] = cumulativeP[idx - 1] + p[idx];
        }

        // Eksekusi Pemilihan Induk
        // Memilih K/2 individu untuk menjadi pool reproduksi (induk generasi berikutnya)
        Individu[] reproductionPool = new Individu[K / 2];

        for (int count = 0; count < K / 2; count++) {
            double r = rand.nextDouble() * sumP;
            int selectedIdx = K - 1; // Default ke individu terburuk sebagai fallback

            // Mencari di potongan rolet mana angka acak r jatuh
            for (int idx = 0; idx < K; idx++) {
                if (r <= cumulativeP[idx]) {
                    selectedIdx = idx;
                    break;
                }
            }

            // Menyalin (clone) kromosom induk yang terpilih.
            // Ini sangat penting agar proses mutasi nanti tidak mengubah individu asli di populasi.
            int[] parentKromosom = rankedPopulation[selectedIdx].getKromosom().clone();
            reproductionPool[count] = new Individu(parentKromosom);
        }
        return reproductionPool;
    }

    // ==========================================
    // Mutasi
    // ==========================================
    private Individu[] mutation(Individu[] individu) {
        // Persiapan Induk (Parent Preparation)
        Individu[] evaluatedParents = evaluate(individu);
        Individu[] parentPopulation = sort(evaluatedParents);
        int K = parentPopulation.length;
        ArrayList<Individu> offspring = new ArrayList<>();

        // Intensitas Reproduksi Berbasis Kebugaran (Fitness-Based Reproduction)
        for (int i = 0; i < parentPopulation.length; i++) {
            Individu parent = parentPopulation[i];

            // Membagi pool induk ke dalam 5 grup berdasarkan peringkatnya.
            // i = 0 (terbaik) akan masuk grup 0, individu terburuk masuk grup 4.
            int group = (i * this.numGroups) / K;

            // Induk di grup teratas menghasilkan 5 anak, grup terbawah menghasilkan 1 anak.
            int numOffspring = this.numGroups - group;

            // Eksekusi Operator Mutasi Parthenogenetik
            // Setiap anak dihasilkan dari operator mutasi yang berbeda untuk memaksimalkan
            // keragaman pencarian (diversity) di sekitar solusi induk.
            for (int j = numOffspring - 1; j >= 0; j--) {
                Individu child = null;

                switch (j) {
                    case 0:
                        child = flipInsert(parent); // Membalikkan sub-segmen rute
                        break;
                    case 1:
                        child = swapInsert(parent); // Menukar posisi dua node pelanggan
                        break;
                    case 2:
                        child = lSlideInsert(parent); // Menggeser node ke arah kiri (Left Slide)
                        break;
                    case 3:
                        child = rSlideInsert(parent); // Menggeser node ke arah kanan (Right Slide)
                        break;
                    case 4:
                        child = displacement(parent); // Memindahkan sub-segmen ke posisi baru
                        break;
                    default:
                        throw new AssertionError("Operator mutasi tidak dikenali untuk indeks: " + j);
                }
                offspring.add(child);
            }
        }

        // Evaluasi & Perangkingan Keturunan (Offspring Evaluation
        Individu[] arrOffspring = new Individu[offspring.size()];
        for (int j = 0; j < arrOffspring.length; j++) {
            arrOffspring[j] = offspring.get(j);
        }

        arrOffspring = evaluate(arrOffspring);
        arrOffspring = sort(arrOffspring);

        // Seleksi Lingkungan (Environmental Selection / Steady-State Elitism)
        // Membentuk populasi generasi baru sebesar populationSize asli.
        Individu[] newPopulation = new Individu[populationSize];

        // Elitism Induk: 100% Induk yang berhasil masuk pool reproduksi tetap dipertahankan
        for (int i = 0; i < parentPopulation.length; i++) {
            newPopulation[i] = parentPopulation[i];
        }

        // Suksesi Keturunan: Sisa slot populasi diisi oleh keturunan (offspring) terbaik.
        // Keturunan yang lemah (peringkat bawah) akan dibuang dari evolusi.
        for (int i = parentPopulation.length; i < newPopulation.length; i++) {
            newPopulation[i] = arrOffspring[i - parentPopulation.length];
        }
        return newPopulation;
    }

    // ==========================================
    // Operator Mutasi(Partheno-Genetic Operators)
    // ==========================================
    private Individu flipInsert(Individu individu) {
        int[] originalkromosom = individu.getKromosom();
        int chromosomeSize = originalkromosom.length;

        // Mutasi tidak efektif jika jumlah pelanggan terlalu sedikit (hanya depot + 1/2 pelanggan)
        if (chromosomeSize <= 4) {
            return individu;
        }

        // 1. Menentukan batas segmen yang akan dibalik (hanya di area pelanggan)
        int i = 1 + rand.nextInt(chromosomeSize - 2);
        int j = 1 + rand.nextInt(chromosomeSize - 2);
        while (i >= j) {
            i = 1 + rand.nextInt(chromosomeSize - 2);
            j = 1 + rand.nextInt(chromosomeSize - 2);
        }

        int start = i;
        int end = j;
        int segmentLen = (end - start) + 1;

        int[] segment = new int[segmentLen];
        int[] remainder = new int[(chromosomeSize - 2) - segmentLen];
        int segmentIdx = 0;
        int remainderIdx = 0;

        // Memisahkan segmen yang dipilih dan sisa rute
        for (int k = 1; k < chromosomeSize - 1; k++) {
            if (k >= start && k <= end) {
                segment[segmentIdx++] = originalkromosom[k];
            } else {
                remainder[remainderIdx++] = originalkromosom[k];
            }
        }

        // Membalikkan (flip) susunan node di dalam segmen
        for (int k = 0; k < segmentLen / 2; k++) {
            int temp = segment[k];
            segment[k] = segment[segmentLen - 1 - k];
            segment[segmentLen - 1 - k] = temp;
        }

        // Menyisipkan kembali segmen yang sudah dibalik ke posisi acak yang baru
        int insertPos = (remainder.length == 0) ? 1 : 1 + rand.nextInt(remainder.length + 1);
        int[] newKromosom = new int[chromosomeSize];

        // Mempertahankan struktur depot awal dan akhir
        newKromosom[0] = originalkromosom[0];
        newKromosom[chromosomeSize - 1] = originalkromosom[chromosomeSize - 1];

        int current = 1;
        for (int k = 0; k < (insertPos - 1); k++) {
            newKromosom[current++] = remainder[k];
        }
        for (int k = 0; k < segment.length; k++) {
            newKromosom[current++] = segment[k];
        }
        for (int k = (insertPos - 1); k < remainder.length; k++) {
            newKromosom[current++] = remainder[k];
        }

        Individu ind = new Individu(newKromosom);

        return ind;
    }

    private Individu swapInsert(Individu individu) {
        int[] originalkromosom = individu.getKromosom();
        int chromosomeSize = originalkromosom.length;
        if (chromosomeSize <= 3) {
            return individu;
        }
        int[] newChromosome = originalkromosom.clone();

        int i = 1 + rand.nextInt(chromosomeSize - 2);
        int j = 1 + rand.nextInt(chromosomeSize - 2);

        while (i == j) {
            j = 1 + rand.nextInt(chromosomeSize - 2);
        }

        // Pertukaran nilai antara indeks i dan j
        int temp = newChromosome[i];
        newChromosome[i] = newChromosome[j];
        newChromosome[j] = temp;

        Individu ind = new Individu(newChromosome);

        return ind;
    }

    private Individu lSlideInsert(Individu individu) {
        int[] originalkromosom = individu.getKromosom();
        int chromosomeSize = originalkromosom.length;
        if (chromosomeSize <= 3) {
            return individu;
        }
        int[] newChromosome = originalkromosom.clone();

        int i = 2 + rand.nextInt(chromosomeSize - 3);// Posisi asal (minimal indeks 2)
        int j = 1 + rand.nextInt(i - 1); // Posisi tujuan (pasti di kiri i)

        int genToMove = originalkromosom[i];

        // Menggeser segmen ke arah kanan untuk memberi ruang
        for (int k = i; k > j; k--) {
            newChromosome[k] = newChromosome[k - 1];
        }

        newChromosome[j] = genToMove;

        Individu ind = new Individu(newChromosome);

        return ind;
    }

    private Individu rSlideInsert(Individu individu) {
        int[] originalkromosom = individu.getKromosom();
        int chromosomeSize = originalkromosom.length;

        if (chromosomeSize <= 3) {
            return individu;
        }

        int[] newChromosome = originalkromosom.clone();

        int i = 1 + rand.nextInt(chromosomeSize - 3); // Posisi asal
        int j = (i + 1) + rand.nextInt(chromosomeSize - 2 - i); // Posisi tujuan (pasti di kanan i)

        int genToMove = newChromosome[i];

        // Menggeser segmen ke arah kiri untuk menutup ruang
        for (int k = i; k < j; k++) {
            newChromosome[k] = newChromosome[k + 1];
        }

        newChromosome[j] = genToMove;

        Individu ind = new Individu(newChromosome);

        return ind;
    }

    private Individu displacement(Individu individu) {
        int[] originalkromosom = individu.getKromosom();
        int chromosomeSize = originalkromosom.length;

        if (chromosomeSize <= 4) {
            return individu;
        }

        int i = 1 + rand.nextInt(chromosomeSize - 2);
        int j = 1 + rand.nextInt(chromosomeSize - 2);

        // Memastikan terbentuk segmen yang valid dan tidak mengambil seluruh isi rute
        while (i >= j || (i == 1 && j == chromosomeSize - 2)) {
            i = 1 + rand.nextInt(chromosomeSize - 2);
            j = 1 + rand.nextInt(chromosomeSize - 2);
        }

        int start = i;
        int end = j;

        int segmentLen = (end - start) + 1;
        int[] segment = new int[segmentLen];
        int[] remainder = new int[(chromosomeSize - 2) - segmentLen];
        int segmentIdx = 0;
        int remainderIdx = 0;

        // Ekstraksi segmen yang akan dipindahkan
        for (int k = 1; k < chromosomeSize - 1; k++) {
            if (k >= start && k <= end) {
                segment[segmentIdx++] = originalkromosom[k];
            } else {
                remainder[remainderIdx++] = originalkromosom[k];
            }
        }

        // Mencari posisi penyisipan baru yang tidak sama dengan posisi asal
        int insertPos = (remainder.length == 0) ? 1 : 1 + rand.nextInt(remainder.length + 1);
        while (insertPos == start) {
            insertPos = (remainder.length == 0) ? 1 : 1 + rand.nextInt(remainder.length + 1);
        }
        int[] newKromosom = new int[chromosomeSize];
        newKromosom[0] = originalkromosom[0];
        newKromosom[chromosomeSize - 1] = originalkromosom[chromosomeSize - 1];

        int current = 1;

        for (int k = 0; k < (insertPos - 1); k++) {
            newKromosom[current++] = remainder[k];
        }

        for (int k = 0; k < segment.length; k++) {
            newKromosom[current++] = segment[k];
        }

        for (int k = (insertPos - 1); k < remainder.length; k++) {
            newKromosom[current++] = remainder[k];
        }
        Individu ind = new Individu(newKromosom);

        return ind;
    }

    // ==========================================
    // Pembantu (Utility / Helper Methods)
    // ==========================================


    private Individu[] sort(Individu[] individu) {
        int K = individu.length;

        // Menyalin referensi untuk menjaga kemurnian data input
        Individu[] population = new Individu[K];
        for (int i = 0; i < K; i++) {
            population[i] = individu[i];
        }

        // Eksekusi Insertion Sort
        // yang hampir terurut, yang merupakan karakteristik umum dalam evolusi generasi lanjut.
        for (int i = 1; i < K; i++) {
            Individu key = population[i];
            double keyFitness = key.getFitness();
            int j = i - 1;

            // Menggeser individu dengan fitness yang lebih rendah ke kanan
            while (j >= 0 && population[j].getFitness() < keyFitness) {
                population[j + 1] = population[j];
                j--;
            }
            population[j + 1] = key;
        }

        return population;
    }

    //  Cari Stasiun Terdekat
    private int findBestRechargeNodeToSafeMove(int currentNode, int nextNode, double remainingBattery) {
        int bestRechargeNode = -1;
        double bestCost = Double.MAX_VALUE;

        // Pengecekan Depot sebagai Kandidat Titik Singgah
        // Jika drone tidak sedang berada di depot, depot bisa digunakan sebagai titik isi ulang
        if (currentNode != this.depot) {
            double toDepot = this.energyMatrix[currentNode][this.depot];
            double depotToNext = this.energyMatrix[this.depot][nextNode];

            // Pengecekan Kelayakan (Feasibility Check):
            // 1. Depot dapat dijangkau dari posisi saat ini.
            // 2. Target berikutnya (nextNode) dapat dijangkau dari depot setelah baterai penuh.
            if (toDepot <= remainingBattery && depotToNext <= this.batteryCap) {
                boolean valid;

                // Look-ahead check: Mencegah drone terjebak di nextNode
                if (nextNode == this.depot) {
                    valid = true; // Langsung pulang aman
                } else {
                    double batteryAfterArrival = this.batteryCap - depotToNext;
                    valid = canReachRechargeNode(nextNode, batteryAfterArrival);
                }

                // Kalkulasi Biaya (Minimasi Jarak Rute Detour)
                if (valid) {
                    double totalCost = toDepot + depotToNext;
                    if (totalCost < bestCost) {
                        bestCost = totalCost;
                        bestRechargeNode = this.depot;
                    }
                }
            }
        }

        // Pengecekan Stasiun Pengisian Daya (Charging Stations)
        for (int station : this.stations) {
            // Melewati stasiun jika posisi drone saat ini sudah berada di stasiun tersebut
            if (station == currentNode) {
                continue;
            }

            double toStation = this.energyMatrix[currentNode][station];
            double stationToNext = this.energyMatrix[station][nextNode];

            // Pengecekan Kelayakan yang sama seperti pada depot
            if (toStation <= remainingBattery && stationToNext <= this.batteryCap) {
                boolean valid;

                if (nextNode == this.depot) {
                    valid = true;
                } else {
                    double batteryAfterArrival = this.batteryCap - stationToNext;
                    valid = canReachRechargeNode(nextNode, batteryAfterArrival);
                }

                // Kalkulasi Biaya
                if (valid) {
                    double totalCost = toStation + stationToNext;
                    if (totalCost < bestCost) {
                        bestCost = totalCost;
                        bestRechargeNode = station;
                    }
                }
            }
        }

        return bestRechargeNode;
    }

    private boolean canReachRechargeNode(int node, double remainingBatteryAfterArrival) {
        // Guard check: Jika setelah pergerakan baterai negatif, maka node tersebut otomatis Infeasible
        if (remainingBatteryAfterArrival < 0) {
            return false;
        }

        // Bisa ke depot
        if (this.energyMatrix[node][this.depot] <= remainingBatteryAfterArrival) {
            return true;
        }

        // Bisa ke salah satu station
        for (int station : this.stations) {
            if (station != node && this.energyMatrix[node][station] <= remainingBatteryAfterArrival) {
                return true;
            }
        }

        return false;
    }

    private Individu copyIndividu(Individu src) {
        if (src == null) return null;

        Individu copy = new Individu(src.getKromosom().clone());

        copy.setFitness(src.getFitness());
        copy.setFeasible(src.isFeasible());
        copy.setTotalDistance(src.getTotalDistance());
        copy.setTotalEnergy(src.getTotalEnergy());
        copy.setRechargeCount(src.getRechargeCount());

        if (src.getDecodedRoute() != null) {
            copy.setDecodedRoute(new ArrayList<>(src.getDecodedRoute()));
        } else {
            copy.setDecodedRoute(new ArrayList<>());
        }

        return copy;
    }

    private Individu[] copyPopulation(Individu[] population) {
        Individu[] copy = new Individu[population.length];
        for (int i = 0; i < population.length; i++) {
            copy[i] = copyIndividu(population[i]);
        }
        return copy;
    }

    public double[][] buildAdjacencyMatrix(Node[] nodes) {
        if (nodes == null || nodes.length == 0) {
            throw new IllegalArgumentException("Node tidak boleh null atau kosong.");
        }

        int n = nodes.length;
        double[][] adjacencyMatrix = new double[n][n];

        for (int i = 0; i < n; i++) {
            adjacencyMatrix[i][i] = 0.0;

            for (int j = i + 1; j < n; j++) {
                double dx = nodes[i].getX() - nodes[j].getX();
                double dy = nodes[i].getY() - nodes[j].getY();

                double distance = Math.sqrt(dx * dx + dy * dy);

                adjacencyMatrix[i][j] = distance;
                adjacencyMatrix[j][i] = distance;
            }
        }

        return adjacencyMatrix;
    }
}
