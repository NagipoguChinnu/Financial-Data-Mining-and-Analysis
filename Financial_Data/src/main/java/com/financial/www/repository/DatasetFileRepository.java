package com.financial.www.repository;

import java.io.InputStream;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.financial.www.model.DatasetFile;

@Repository
public interface DatasetFileRepository extends JpaRepository<DatasetFile, Long>{

	@Query("SELECT d.content FROM DatasetFile d WHERE d.id = :id")
    InputStream getContentStreamById(Long id);
	
	@Query("SELECT df.content FROM DatasetFile df WHERE df.id = :id")
	byte[] getContentById(@Param("id") Long id);

}
