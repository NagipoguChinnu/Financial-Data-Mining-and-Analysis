package com.financial.www.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.financial.www.model.MLModelResult;

@Repository
public interface MLModelResultRepository extends JpaRepository<MLModelResult,Long>{

	Optional<MLModelResult> findByModelNameAndDatasetName(String modelName, String datasetName);

	Optional<MLModelResult> findByModelName(String modelName);
	
	Optional<MLModelResult> findByModelNameIgnoreCase(String modelName);

}
