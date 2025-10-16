package com.financial.www.service;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.financial.www.model.DatasetFile;
import com.financial.www.model.MLModelResult;
import com.financial.www.repository.DatasetFileRepository;
import com.financial.www.repository.MLModelResultRepository;

import tech.tablesaw.api.ColumnType;
import tech.tablesaw.api.DoubleColumn;
import tech.tablesaw.api.IntColumn;
import tech.tablesaw.api.Row;
import tech.tablesaw.api.StringColumn;
import tech.tablesaw.api.Table;
import tech.tablesaw.columns.Column;
import weka.classifiers.Evaluation;
import weka.classifiers.functions.LinearRegression;
import weka.classifiers.meta.Vote;
import weka.classifiers.trees.RandomForest;
//Weka core
import weka.core.Attribute;
import weka.core.DenseInstance;
import weka.core.Instance;
import weka.core.Instances;
import weka.core.SelectedTag;
//Weka filters
import weka.filters.Filter;
import weka.filters.unsupervised.attribute.RemoveUseless;
import weka.filters.unsupervised.attribute.Standardize;

@Service
public class DatasetFileService {

  
    @Autowired
    private DatasetFileRepository datasetRepository;
    

    @Autowired
    private MLModelResultRepository mlModelResultRepository;

    // Read CSV from DB content
    public List<Map<String, String>> readCsvFull(Long id) {
        List<Map<String, String>> rows = new ArrayList<>();

        return datasetRepository.findById(id).map(dataset -> {
            try {
                byte[] contentBytes = datasetRepository.getContentById(id);

                if (contentBytes == null) {
                    System.err.println("Error: No content found for dataset ID " + id);
                    return rows;
                }

                InputStream inputStream = new ByteArrayInputStream(contentBytes);
                try (BufferedReader br = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {

                    String headerLine = br.readLine();
                    if (headerLine == null) return rows;

                    String[] headers = headerLine.split(",");
                    String line;

                    while ((line = br.readLine()) != null) {
                        String[] values = line.split(",");
                        Map<String, String> rowMap = new LinkedHashMap<>();

                        for (int i = 0; i < headers.length; i++) {
                            String value = i < values.length ? values[i] : "";
                            rowMap.put(headers[i], value);
                        }

                        rows.add(rowMap);
                    }
                }

            } catch (Exception e) {
                e.printStackTrace();
            }
            return rows;
        }).orElse(rows);
    }


    // Optional helper to get DatasetFile by ID
    public Optional<DatasetFile> getDatasetById(Long id) {
        return datasetRepository.findById(id);
    }
    
   
    public Map<String, Object> runEnsemble(Long datasetId) throws Exception {
        String modelName = "EnsembleRegressionModel";

        // 1️⃣ Load dataset
        DatasetFile dataset = datasetRepository.findById(datasetId)
                .orElseThrow(() -> new RuntimeException("Dataset not found"));
        String datasetName = dataset.getFileName();

        // 2️⃣ Check cache
        Optional<MLModelResult> existing = mlModelResultRepository.findByModelNameAndDatasetName(modelName, datasetName);
        if (existing.isPresent()) {
            Map<String, Object> cached = new LinkedHashMap<>();
            cached.put("R2", existing.get().getAccuracy());
            cached.put("MSE", existing.get().getMse());
            cached.put("MAE", existing.get().getMae());
            cached.put("predictedValue", existing.get().getPredictedValue());
            System.out.println("✅ Returning cached result from DB: " + cached);
            return cached;
        }

        // 3️⃣ Load CSV into Tablesaw
        InputStream inputStream = new ByteArrayInputStream(dataset.getContent());
        Table data;
        try (Reader reader = new InputStreamReader(inputStream)) {
            data = Table.read().csv(reader);
        }

        // 4️⃣ Target column explicitly
        String targetColumn = "Profit";

        // 5️⃣ Convert string numeric columns safely
        List<String> numericCols = Arrays.asList("Units Sold", "Manufacturing Price", "Sale Price",
                "Gross Sales", "Discounts", "Sales", "COGS", "Profit");

        for (String colName : numericCols) {
            if (!data.columnNames().contains(colName)) continue;
            Column<?> col = data.column(colName);
            if (col instanceof StringColumn strCol) {
                DoubleColumn doubleCol = DoubleColumn.create(colName);
                for (int i = 0; i < strCol.size(); i++) {
                    String s = strCol.get(i);
                    if (s == null || s.trim().isEmpty() || s.equals("-")) {
                        doubleCol.append(Double.NaN);
                    } else {
                        try {
                            doubleCol.append(Double.parseDouble(s.replaceAll("[$,]", "")));
                        } catch (NumberFormatException e) {
                            doubleCol.append(Double.NaN);
                        }
                    }
                }
                data.replaceColumn(colName, doubleCol);
            }
        }

        // 6️⃣ Drop missing or constant columns manually
        for (Column<?> col : new ArrayList<>(data.columns())) {
            boolean drop = false;

            // Count missing values
            int missing = 0;
            for (int i = 0; i < col.size(); i++) {
                if (col.isMissing(i)) missing++;
            }
            if (missing == col.size()) drop = true;

            // Check constant columns
            if (!drop) {
                if (col instanceof DoubleColumn) {
                    if (isDoubleColumnConstant((DoubleColumn) col)) drop = true;
                } else if (col instanceof IntColumn) {
                    if (isIntColumnConstant((IntColumn) col)) drop = true;
                } else if (col instanceof StringColumn strCol) {
                    String first = strCol.get(0);
                    boolean allSame = true;
                    for (int i = 1; i < strCol.size(); i++) {
                        if (!Objects.equals(strCol.get(i), first)) {
                            allSame = false;
                            break;
                        }
                    }
                    if (allSame) drop = true;
                }
            }

            if (drop) data.removeColumns(col);
        }

        // 7️⃣ Train/test split (70/30)
        int total = data.rowCount();
        int trainSize = (int) (0.7 * total);
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < total; i++) indices.add(i);
        Collections.shuffle(indices, new Random(42));

        Table trainTable = Table.create(data.name());
        Table testTable = Table.create(data.name());
        for (Column<?> col : data.columns()) {
            trainTable.addColumns(col.emptyCopy());
            testTable.addColumns(col.emptyCopy());
        }
        for (int i = 0; i < total; i++) {
            Row row = data.row(i);
            if (indices.subList(0, trainSize).contains(i)) trainTable.addRow(row);
            else testTable.addRow(row);
        }

        // 8️⃣ Convert to Weka Instances
        Instances trainInstances = tableToInstances(trainTable, targetColumn);
        Instances testInstances = tableToInstances(testTable, targetColumn);
        trainInstances.setClassIndex(trainInstances.numAttributes() - 1);
        testInstances.setClassIndex(testInstances.numAttributes() - 1);

        // 9️⃣ Preprocessing
        try {
            RemoveUseless removeUseless = new RemoveUseless();
            removeUseless.setInputFormat(trainInstances);
            trainInstances = Filter.useFilter(trainInstances, removeUseless);
            testInstances = Filter.useFilter(testInstances, removeUseless);

            Standardize standardize = new Standardize();
            standardize.setInputFormat(trainInstances);
            trainInstances = Filter.useFilter(trainInstances, standardize);
            testInstances = Filter.useFilter(testInstances, standardize);
        } catch (Exception e) {
            System.out.println("⚠ Preprocessing skipped: " + e.getMessage());
        }

        // 1️⃣0️⃣ Define models
        LinearRegression model1 = new LinearRegression();
        model1.setRidge(1.0E-8); // avoid SPD exception
        RandomForest model2 = new RandomForest();

        Vote ensemble = new Vote();
        ensemble.setClassifiers(new weka.classifiers.Classifier[]{model1, model2});
        ensemble.setCombinationRule(new SelectedTag(Vote.AVERAGE_RULE, Vote.TAGS_RULES));

        double r2 = 0, mse = 0, mae = 0, predictedValue = 0;

        // 1️⃣1️⃣ Train & Evaluate safely
        try {
            ensemble.buildClassifier(trainInstances);
            Evaluation eval = new Evaluation(trainInstances);
            eval.evaluateModel(ensemble, testInstances);
            r2 = eval.correlationCoefficient() * 100;
            mse = eval.rootMeanSquaredError();
            mae = eval.meanAbsoluteError();
            predictedValue = predictExample(ensemble, testInstances);
        } catch (Exception e) {
            System.out.println("⚠ Ensemble failed, fallback to RandomForest: " + e.getMessage());
            RandomForest fallback = new RandomForest();
            fallback.buildClassifier(trainInstances);
            Evaluation eval = new Evaluation(trainInstances);
            eval.evaluateModel(fallback, testInstances);
            r2 = eval.correlationCoefficient() * 100;
            mse = eval.rootMeanSquaredError();
            mae = eval.meanAbsoluteError();
            predictedValue = predictExample(fallback, testInstances);
        }

        // 1️⃣2️⃣ Save results to DB
        MLModelResult modelResult = new MLModelResult();
        modelResult.setModelName(modelName);
        modelResult.setDatasetName(datasetName);
        modelResult.setAccuracy(r2);
        modelResult.setMse(mse);
        modelResult.setMae(mae);
        modelResult.setPredictedValue(predictedValue);
        modelResult.setPrecision(0.0);
        modelResult.setRecall(0.0);
        mlModelResultRepository.save(modelResult);

        Map<String, Object> results = new LinkedHashMap<>();
        results.put("R2", r2);
        results.put("MSE", mse);
        results.put("MAE", mae);
        results.put("predictedValue", predictedValue);

        System.out.println("✅ Ensemble Regression Results: " + results);
        return results;
    }

    // Predict first row safely
    private double predictExample(weka.classifiers.Classifier model, Instances data) throws Exception {
        if (data.numInstances() == 0) return 0;
        Instance sample = data.get(0);
        return model.classifyInstance(sample);
    }

    // Check if DoubleColumn is constant
    private boolean isDoubleColumnConstant(DoubleColumn col) {
        Double first = null;
        for (int i = 0; i < col.size(); i++) {
            Double val = col.get(i); // can be null
            if (val == null || val.isNaN()) continue; // skip missing values
            if (first == null) first = val;
            else if (!val.equals(first)) return false;
        }
        return true; // either all missing or all same
    }


    // Check if IntColumn is constant
    private boolean isIntColumnConstant(IntColumn col) {
        Integer first = null;
        for (int i = 0; i < col.size(); i++) {
            Integer val = col.get(i); // can be null
            if (val == null) continue; // skip missing
            if (first == null) first = val;
            else if (!val.equals(first)) return false;
        }
        return true; // either all missing or all same
    }



    // Convert Tablesaw Table → Weka Instances
    private Instances tableToInstances(Table table, String targetColumn) {
        ArrayList<Attribute> attrs = new ArrayList<>();
        Map<String, Map<String, Integer>> categoricalMap = new HashMap<>();

        for (Column<?> col : table.columns()) {
            if (!col.name().equals(targetColumn)) {
                if (col instanceof StringColumn) {
                    List<String> uniqueValues = ((StringColumn) col).unique().asList();
                    attrs.add(new Attribute(col.name(), new ArrayList<>(uniqueValues)));
                    Map<String, Integer> valIndex = new HashMap<>();
                    for (int i = 0; i < uniqueValues.size(); i++) valIndex.put(uniqueValues.get(i), i);
                    categoricalMap.put(col.name(), valIndex);
                } else {
                    attrs.add(new Attribute(col.name()));
                }
            }
        }

        // Target column (numeric)
        attrs.add(new Attribute(targetColumn));
        Instances instances = new Instances("FinancialData", attrs, table.rowCount());

        for (Row row : table) {
            double[] vals = new double[attrs.size()];
            int i = 0;
            for (Column<?> col : table.columns()) {
                if (!col.name().equals(targetColumn)) {
                    if (col instanceof StringColumn) {
                        String val = row.getString(col.name());
                        vals[i++] = categoricalMap.get(col.name()).get(val);
                    } else {
                        vals[i++] = parseDouble(row.getObject(col.name()));
                    }
                }
            }
            vals[i] = parseDouble(row.getObject(targetColumn));
            instances.add(new DenseInstance(1.0, vals));
        }
        return instances;
    }


    // ================= LOAD AND TRAIN ENSEMBLE =================
    private Vote trainedEnsemble; // Ensemble model
    private Instances trainingInstances; // Weka instances
    private Map<String, Map<String, Integer>> categoricalMap; // categorical mapping
    private Map<String, Double> numericMeans; // numeric column means
    private Map<String, Double> numericStdDevs; // numeric column std deviations
    private boolean isModelLoaded = false;

    // ================= LOAD AND TRAIN ENSEMBLE =================
    public void loadTrainedModelSafe(Long datasetId) throws Exception {
        if (isModelLoaded) return;

        DatasetFile dataset = datasetRepository.findById(datasetId)
                .orElseThrow(() -> new RuntimeException("Dataset not found"));

        InputStream inputStream = new ByteArrayInputStream(dataset.getContent());
        Table data;
        try (Reader reader = new InputStreamReader(inputStream, StandardCharsets.UTF_8)) {
            data = Table.read().csv(reader);
        }

        String targetColumn = "Profit";

        // --- CLEAN DATA ---
        data = cleanData(data, targetColumn);
        data = data.dropRowsWithMissingValues();
        data = dropPerfectlyCorrelatedColumns(data);

        // --- PREPARE ATTRIBUTES ---
        categoricalMap = new HashMap<>();
        numericMeans = new HashMap<>();
        numericStdDevs = new HashMap<>();
        ArrayList<Attribute> attrs = new ArrayList<>();

        for (Column<?> col : data.columns()) {
            if (col.name().equals(targetColumn)) continue;
            if (col.type() == ColumnType.LOCAL_DATE || col.type() == ColumnType.LOCAL_DATE_TIME) continue;

            if (col instanceof StringColumn sc) {
                List<String> uniqueValues = sc.unique().asList();
                attrs.add(new Attribute(col.name(), new ArrayList<>(uniqueValues)));

                Map<String, Integer> valIndex = new HashMap<>();
                for (int i = 0; i < uniqueValues.size(); i++) valIndex.put(uniqueValues.get(i), i);
                categoricalMap.put(col.name(), valIndex);

            } else { // numeric column
                attrs.add(new Attribute(col.name()));
                double sum = 0.0;
                int count = 0;
                for (int r = 0; r < col.size(); r++) {
                    double val = parseDoubleSafe(col.get(r).toString(), col.name());
                    sum += val;
                    count++;
                }
                double mean = count > 0 ? sum / count : 0.0;
                numericMeans.put(col.name(), mean);

                // Standard deviation
                double sumSq = 0.0;
                for (int r = 0; r < col.size(); r++) {
                    double val = parseDoubleSafe(col.get(r).toString(), col.name());
                    sumSq += (val - mean) * (val - mean);
                }
                double std = count > 0 ? Math.sqrt(sumSq / count) : 1.0;
                numericStdDevs.put(col.name(), std > 0 ? std : 1.0);
            }
        }

        // Add target column
        attrs.add(new Attribute(targetColumn));
        trainingInstances = new Instances("FinancialData", attrs, data.rowCount());
        trainingInstances.setClassIndex(trainingInstances.numAttributes() - 1);

        // --- POPULATE WEKA INSTANCES ---
        for (Row row : data) {
            double[] vals = new double[attrs.size()];
            int i = 0;
            for (Column<?> col : data.columns()) {
                if (col.name().equals(targetColumn)) continue;
                if (col.type() == ColumnType.LOCAL_DATE || col.type() == ColumnType.LOCAL_DATE_TIME) continue;

                if (col instanceof StringColumn) {
                    String val = row.getString(col.name());
                    Map<String, Integer> catMap = categoricalMap.get(col.name());
                    vals[i++] = catMap.getOrDefault(val, catMap.values().iterator().next());
                } else {
                    vals[i++] = parseDoubleSafe(row.getObject(col.name()).toString(), col.name());
                }
            }
            vals[attrs.size() - 1] = parseDoubleSafe(row.getObject(targetColumn).toString(), targetColumn);
            trainingInstances.add(new DenseInstance(1.0, vals));
        }

        // --- TRAIN ENSEMBLE ---
        LinearRegression lr = new LinearRegression();
        lr.setRidge(1.0E-4);
        lr.setAttributeSelectionMethod(new SelectedTag(LinearRegression.SELECTION_NONE, LinearRegression.TAGS_SELECTION));

        RandomForest rf = new RandomForest();

        trainedEnsemble = new Vote();
        trainedEnsemble.setClassifiers(new weka.classifiers.Classifier[]{lr, rf});
        trainedEnsemble.setCombinationRule(new SelectedTag(Vote.AVERAGE_RULE, Vote.TAGS_RULES));

        trainedEnsemble.buildClassifier(trainingInstances);

        isModelLoaded = true;
        System.out.println("✅ Ensemble trained safely for user input prediction");
    }


    // --- DROP PERFECTLY CORRELATED NUMERIC COLUMNS ---
    private Table dropPerfectlyCorrelatedColumns(Table data) {
        List<String> toRemove = new ArrayList<>();
        List<Column<?>> numericCols = data.columns().stream()
                .filter(c -> c instanceof DoubleColumn || c instanceof IntColumn)
                .toList();

        for (int i = 0; i < numericCols.size(); i++) {
            for (int j = i + 1; j < numericCols.size(); j++) {
                Column<?> c1 = numericCols.get(i);
                Column<?> c2 = numericCols.get(j);
                if (areColumnsIdentical(c1, c2)) toRemove.add(c2.name());
            }
        }

        data.removeColumns(toRemove.toArray(new String[0]));
        return data;
    }

    private boolean areColumnsIdentical(Column<?> c1, Column<?> c2) {
        if (c1.size() != c2.size()) return false;
        for (int i = 0; i < c1.size(); i++) {
            double v1 = parseDoubleSafe(c1.get(i).toString(), c1.name());
            double v2 = parseDoubleSafe(c2.get(i).toString(), c2.name());
            if (Double.compare(v1, v2) != 0) return false;
        }
        return true;
    }

    // --- UPDATED DOUBLE PARSER TO HANDLE NEGATIVE CURRENCY ---
  
    // ================= CLEAN DATA =================
    private Table cleanData(Table data, String targetColumn) {
        Table cleaned = data.copy();

        for (Column<?> col : new ArrayList<>(cleaned.columns())) {
            if (col.name().equals(targetColumn)) continue;

            // Drop missing-only columns
            if (col.countMissing() == cleaned.rowCount()) {
                cleaned.removeColumns(col);
                continue;
            }

            // Drop constant numeric columns
            if (col instanceof DoubleColumn dc && isColumnConstant(dc)) cleaned.removeColumns(col);
            if (col instanceof IntColumn ic && isColumnConstant(ic)) cleaned.removeColumns(col);

            // Drop constant string columns
            if (col instanceof StringColumn sc && sc.unique().size() <= 1) cleaned.removeColumns(col);
        }

        return cleaned;
    }

    private boolean isColumnConstant(DoubleColumn col) {
        Double first = null;
        for (double v : col) {
            if (Double.isNaN(v)) continue;
            if (first == null) first = v;
            else if (v != first) return false;
        }
        return true;
    }

    private boolean isColumnConstant(IntColumn col) {
        Integer first = null;
        for (int i = 0; i < col.size(); i++) {
            int v = col.get(i);
            if (first == null) first = v;
            else if (v != first) return false;
        }
        return true;
    }

    // ================= SAFE DOUBLE PARSER =================
    private double parseDoubleSafe(String val, String attrName) {
        if (val == null || val.trim().isEmpty()) return numericMeans.getOrDefault(attrName, 0.0);
        try {
            // remove currency symbols, commas, and spaces
            String cleaned = val.trim().replaceAll("[\\s\\u00A0$₹€£¥,()]", "");
            return Double.parseDouble(cleaned);
        } catch (NumberFormatException e) {
            return numericMeans.getOrDefault(attrName, 0.0);
        }
    }

    // ================= PREDICT PROFIT =================
    public double predictProfitFromForm(Map<String, String> inputParams) throws Exception {
        if (!isModelLoaded || trainingInstances == null)
            throw new RuntimeException("Model not trained yet.");

        double[] inputVals = new double[trainingInstances.numAttributes()];

        for (int i = 0; i < trainingInstances.numAttributes() - 1; i++) {
            String attrName = trainingInstances.attribute(i).name();

            if (categoricalMap != null && categoricalMap.containsKey(attrName)) {
                Map<String, Integer> catMap = categoricalMap.get(attrName);
                String val = inputParams.getOrDefault(attrName, "").trim();
                inputVals[i] = catMap.getOrDefault(val, catMap.values().iterator().next());
            } else {
                double val = parseDoubleSafe(inputParams.getOrDefault(attrName, ""), attrName);
                double mean = numericMeans.getOrDefault(attrName, 0.0);
                double std = numericStdDevs.getOrDefault(attrName, 1.0);
                inputVals[i] = (val - mean) / (std != 0 ? std : 1.0);
            }
        }

        inputVals[trainingInstances.numAttributes() - 1] = 0.0;

        Instance newInstance = new DenseInstance(1.0, inputVals);
        newInstance.setDataset(trainingInstances);

        double predictedProfit = trainedEnsemble.classifyInstance(newInstance);
        System.out.println("Predicted profit: " + predictedProfit);
        return predictedProfit;
    }
    private double parseDouble(Object val) {
        try {
            return Double.parseDouble(val.toString());
        } catch (Exception e) {
            return 0.0;
        }
    }

}
