package com.financial.www.controller;



import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import com.financial.www.service.DatasetFileService;



@Controller
public class DatasetFileController {

	@Autowired
	private DatasetFileService datasetFileService;
	
	@GetMapping("/datasets/view/{id}")
	public String viewDataset(@PathVariable Long id, Model model) {
	    List<Map<String, String>> dataPreview = datasetFileService.readCsvFull(id); // No limit now!
	    model.addAttribute("dataTable", dataPreview);

	    datasetFileService.getDatasetById(id)
	            .ifPresent(d -> model.addAttribute("datasetName", d.getFileName()));

	    return "admin/dataset";
	}

	
	
	@GetMapping("/ensemble/algorithm/{id}")
	public String runEnsembleAlgorithm(@PathVariable Long id, Model model) {
	    try {
	       
	        Map<String, Object> result = datasetFileService.runEnsemble(id);

	        // Pass the result to Thymeleaf template
	        model.addAttribute("data", result);
	        return "admin/finresult"; // Thymeleaf page to display results
	    } catch (Exception e) {
	        e.printStackTrace();

	        // Default values in case of failure
	        Map<String, Object> result = new HashMap<>();
	        result.put("R2", 0.0);
	        result.put("MSE", "N/A");
	        result.put("MAE", "N/A");
	        result.put("predictedValue", 0.0);

	        model.addAttribute("data", result);
	        return "admin/finresult";
	    }
	}

}
