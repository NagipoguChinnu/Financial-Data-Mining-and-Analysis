package com.financial.www.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "mlmodel_result")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MLModelResult {

	@Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "model_name", nullable = false)
    private String modelName;

    @Column(name = "dataset_name")
    private String datasetName;

    @Column(name = "accuracy", nullable = false)
    private Double accuracy;

    @Column(name = "`precision`", nullable = false)
    private Double precision;

    @Column(name = "`recall`", nullable = false)
    private Double recall;


    // Regression metrics
    @Column(name = "mse")  // Mean Squared Error
    private Double mse;

    @Column(name = "mae")  // Mean Absolute Error
    private Double mae;

    @Column(name = "r2_score")  // R² (coefficient of determination)
    private Double r2Score;

    // Predicted output
    @Column(name = "predicted_value")
    private Double predictedValue;

    // Confidence of prediction
    @Column(name = "confidence")
    private Double confidence;

    // Optional: For model iteration tracking (to show improvement)
    @Column(name = "iteration")
    private Integer iteration;

    // Optional: For audit or progress info
    @Column(name = "status")
    private String status; // e.g., "Completed", "Retraining", etc.

    @Column(name = "remarks", length = 1000)
    private String remarks; // store explanation or notes
}
