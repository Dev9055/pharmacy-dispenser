package hospital.pharmacy;

import javaml.classification.Classifier;
import javaml.classification.DecisionTreeClassifier;
import javaml.classification.GaussianNaiveBayes;
import javaml.classification.KNNClassifier;
import javaml.classification.LogisticRegression;
import javaml.classification.RandomForestClassifier;
import javaml.classification.SVM;
import javaml.clustering.Clusterer;
import javaml.clustering.DBSCAN;
import javaml.clustering.KMeans;
import javaml.clustering.KMeansPlusPlus;
import javaml.clustering.KMedoids;
import javaml.metrics.ClassificationMetrics;
import javaml.metrics.ClusteringMetrics;
import javaml.metrics.RegressionMetrics;
import javaml.preprocessing.MinMaxScaler;
import javaml.preprocessing.StandardScaler;
import javaml.regression.KNNRegressor;
import javaml.regression.LinearRegression;
import javaml.regression.RandomForestRegressor;
import javaml.regression.Regressor;
import javaml.regression.RidgeRegression;

import java.util.List;

// JLearn ML
public class PharmacyAI {

    // Safety dataset
    private static final double[][] SAFETY_X = {
        {28, 70, 500, 500, 2}, {34, 68, 200, 200, 3}, {45, 75, 250, 250, 2},
        {52, 82, 500, 500, 1}, {23, 60, 100, 100, 1}, {61, 74, 200, 200, 1},
        {39, 79, 500, 500, 2}, {41, 65, 250, 250, 3}, {29, 72, 200, 200, 2},
        {50, 80, 300, 300, 2},
        {67, 55, 1000, 500, 4}, {72, 48, 800, 200, 4}, {19, 45, 1200, 500, 3},
        {81, 52, 600, 250, 4}, {64, 58, 300, 100, 3}, {75, 50, 900, 250, 4},
        {14, 38, 1000, 250, 3}, {69, 54, 900, 200, 4}, {78, 49, 1500, 500, 3},
        {84, 46, 400, 100, 4}
    };
    // 0=Safe, 1=Risk
    private static final double[] SAFETY_Y = {
        0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
        1, 1, 1, 1, 1, 1, 1, 1, 1, 1
    };

    // Safety
    public static String checkPrescriptionSafetyJson(
            String modelName, double age, double weight, double reqDose, double stdDose, double freq) {

        StandardScaler scaler = new StandardScaler();
        double[][] scaledX = scaler.fitTransform(SAFETY_X);

        String alg = (modelName == null) ? "LOGISTIC" : modelName.trim().toUpperCase();
        Classifier model = switch (alg) {
            case "RANDOM_FOREST" -> new RandomForestClassifier(12, 5);
            case "DECISION_TREE" -> new DecisionTreeClassifier(5);
            case "NAIVE_BAYES" -> new GaussianNaiveBayes();
            case "KNN" -> new KNNClassifier(3);
            case "SVM" -> new SVM(0.01, 0.005, 1200);
            default -> new LogisticRegression(0.05, 1500);
        };

        model.fit(scaledX, SAFETY_Y);
        int[] trainPred = model.predict(scaledX);
        double accuracy = Math.round(ClassificationMetrics.accuracy(SAFETY_Y, trainPred) * 1000.0) / 10.0;
        double f1 = Math.round(ClassificationMetrics.f1Score(SAFETY_Y, trainPred) * 1000.0) / 10.0;

        double[][] sample = scaler.transform(new double[][]{{age, weight, reqDose, stdDose, freq}});
        int prediction = model.predict(sample)[0];

        // Risk probability
        LogisticRegression probModel = new LogisticRegression(0.05, 1500);
        probModel.fit(scaledX, SAFETY_Y);
        double prob = probModel.predictProbability(sample)[0];

        double doseRatio = stdDose > 0 ? (reqDose / stdDose) : 1.0;
        if (doseRatio > 1.5 && prob < 0.75) {
            prob = Math.min(0.98, prob + 0.35);
            prediction = 1;
        }
        double riskPct = Math.round(prob * 1000.0) / 10.0;
        String verdict = (prediction == 1) ? "High Overdose Risk" : "Safe Prescription";

        return String.format(
                "{\"success\":true,\"model\":\"%s\",\"highRisk\":%b,\"verdict\":\"%s\",\"riskPercent\":%.1f,\"accuracy\":%.1f,\"f1Score\":%.1f,\"doseRatio\":%.2f}",
                alg, prediction == 1, verdict, riskPct, accuracy, f1, doseRatio);
    }

    // Forecast
    public static String forecastDemandJson(List<MedicalItem> items, String modelName, int forecastDays) {
        double[][] histX = {{0.1}, {0.2}, {0.3}, {0.4}, {0.5}, {0.6}, {0.7}, {0.8}, {0.9}, {1.0}};
        double[] histY = {10, 12, 14, 16, 19, 21, 23, 25, 28, 30};

        String alg = (modelName == null) ? "LINEAR" : modelName.trim().toUpperCase();
        Regressor model = switch (alg) {
            case "RIDGE" -> new RidgeRegression(0.08, 2000, 0.005);
            case "RANDOM_FOREST" -> new RandomForestRegressor(10, 4);
            case "KNN" -> new KNNRegressor(3);
            default -> new LinearRegression(0.08, 2000);
        };

        model.fit(histX, histY);
        double[] fitted = model.predict(histX);
        double rmse = Math.round(RegressionMetrics.rmse(histY, fitted) * 100.0) / 100.0;
        double r2 = Math.round(RegressionMetrics.r2Score(histY, fitted) * 1000.0) / 1000.0;

        double futureVal = model.predict(new double[][]{{1.0 + (forecastDays / 100.0)}})[0];
        double scaleFactor = Math.max(0.8, futureVal / 24.0);

        StringBuilder sb = new StringBuilder();
        sb.append("{\"success\":true,\"model\":\"").append(alg)
          .append("\",\"days\":").append(forecastDays)
          .append(",\"rmse\":").append(rmse)
          .append(",\"r2\":").append(r2)
          .append(",\"rows\":[");

        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append(",");
            MedicalItem item = items.get(i);
            double dailyUsage = Math.max(1.0, Math.round(((item.getDosageMg() >= 400 ? 4.5 : 2.8) * scaleFactor) * 10.0) / 10.0);
            int needed = (int) Math.ceil(dailyUsage * forecastDays);
            double daysLeft = Math.round((item.getStockQuantity() / dailyUsage) * 10.0) / 10.0;
            int restock = Math.max(0, needed - item.getStockQuantity());
            String status = daysLeft < 4 ? "Urgent" : (daysLeft < 10 ? "Reorder Soon" : "Healthy");

            sb.append("{")
              .append("\"id\":\"").append(item.getMedicationId()).append("\",")
              .append("\"name\":\"").append(item.getName()).append("\",")
              .append("\"stock\":").append(item.getStockQuantity()).append(",")
              .append("\"dailyUsage\":").append(dailyUsage).append(",")
              .append("\"needed\":").append(needed).append(",")
              .append("\"daysLeft\":").append(daysLeft).append(",")
              .append("\"restock\":").append(restock).append(",")
              .append("\"status\":\"").append(status).append("\"")
              .append("}");
        }
        sb.append("]}");
        return sb.toString();
    }

    // Clustering
    public static String clusterInventoryJson(List<MedicalItem> items, String modelName, int kInput) {
        if (items.isEmpty()) {
            return "{\"success\":true,\"model\":\"NONE\",\"silhouette\":0,\"rows\":[]}";
        }

        double[][] features = new double[items.size()][3];
        for (int i = 0; i < items.size(); i++) {
            MedicalItem item = items.get(i);
            features[i][0] = item.getStockQuantity();
            features[i][1] = item.calculateRestockCost();
            features[i][2] = item.getDosageMg();
        }

        MinMaxScaler scaler = new MinMaxScaler();
        double[][] scaled = scaler.fitTransform(features);

        int k = Math.min(Math.max(2, kInput), Math.max(1, items.size()));
        String alg = (modelName == null) ? "KMEANS_PP" : modelName.trim().toUpperCase();
        int[] labels;
        double silhouette = 0.0;

        if (items.size() < 2) {
            labels = new int[]{0};
        } else {
            Clusterer clusterer = switch (alg) {
                case "KMEANS" -> new KMeans(k, 100);
                case "KMEDOIDS" -> new KMedoids(k, 100);
                case "DBSCAN" -> new DBSCAN(0.45, 2);
                default -> new KMeansPlusPlus(k, 100);
            };
            clusterer.fit(scaled);
            labels = clusterer.getLabels();
            silhouette = Math.round(ClusteringMetrics.silhouetteScore(scaled, labels) * 1000.0) / 1000.0;
        }

        String[] groupNames = {"Group A (Priority / Low Stock)", "Group B (Standard Balanced)", "Group C (High Stock Reserve)"};
        StringBuilder sb = new StringBuilder();
        sb.append("{\"success\":true,\"model\":\"").append(alg)
          .append("\",\"silhouette\":").append(silhouette)
          .append(",\"rows\":[");

        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append(",");
            MedicalItem item = items.get(i);
            int c = labels[i];
            String label = c < 0 ? "Outlier (Noise)" : groupNames[c % groupNames.length];
            sb.append("{")
              .append("\"id\":\"").append(item.getMedicationId()).append("\",")
              .append("\"name\":\"").append(item.getName()).append("\",")
              .append("\"stock\":").append(item.getStockQuantity()).append(",")
              .append("\"cost\":").append(item.calculateRestockCost()).append(",")
              .append("\"cluster\":").append(c).append(",")
              .append("\"groupName\":\"").append(label).append("\"")
              .append("}");
        }
        sb.append("]}");
        return sb.toString();
    }
}
