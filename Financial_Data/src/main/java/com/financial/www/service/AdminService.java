package com.financial.www.service;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.multipart.MultipartFile;

import com.financial.www.model.DatasetFile;
import com.financial.www.repository.DatasetFileRepository;

import weka.classifiers.Evaluation;
import weka.classifiers.bayes.NaiveBayes;
import weka.core.Debug.Random;
import weka.core.Instances;
import weka.core.converters.CSVLoader;

@Service
public class AdminService {

	@Autowired
	private DatasetFileRepository datasetRepo;
	
	public boolean uploadFile(MultipartFile file) {
		
		try {
			DatasetFile data=new DatasetFile();
			data.setFileName(file.getOriginalFilename());
			data.setContent(file.getBytes());
			datasetRepo.save(data);
			return true;
		}catch(Exception e) {
			e.printStackTrace();
			return false;
		}
	}
	
	public List<DatasetFile> getAllDatasets() {
        return datasetRepo.findAll();                     
    }

	public DatasetFile getFile(Long id) {
        return datasetRepo.findById(id)
                         .orElseThrow(() -> new RuntimeException("File not found"));
    }
	
	public String trainModelFromDatabase(Long fileId) {
        try {
            // 1. Fetch file from DB
            DatasetFile datasetFile = datasetRepo.findById(fileId)
                    .orElseThrow(() -> new RuntimeException("File not found"));

            byte[] fileBytes = datasetFile.getContent();

            // 2. Convert byte[] to InputStream
            InputStream inputStream = new ByteArrayInputStream(fileBytes);

            // 3. Load CSV into Weka Instances
            CSVLoader loader = new CSVLoader();
            loader.setSource(inputStream);
            Instances data = loader.getDataSet();

            // 4. Set the last column as class attribute (label)
            data.setClassIndex(data.numAttributes() - 1);

            // 5. Train Gaussian Naive Bayes
            NaiveBayes model = new NaiveBayes();
            model.buildClassifier(data);

            // 6. Optionally: Evaluate with Cross Validation
            Evaluation eval = new Evaluation(data);
            eval.crossValidateModel(model, data, 10, new Random(1));

            return "Training Completed ✅\nAccuracy: " + (1 - eval.errorRate()) * 100 + "%";

        } catch (Exception e) {
            e.printStackTrace();
            return "Error: " + e.getMessage();
        }
    }

}
