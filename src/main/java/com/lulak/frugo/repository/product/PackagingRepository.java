package com.lulak.frugo.repository.product;

import com.lulak.frugo.dto.product.AdminPackagingDto;
import com.lulak.frugo.model.product.Packaging;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface PackagingRepository extends JpaRepository<Packaging, Integer> {

    @Query("""
        SELECT new com.lulak.frugo.dto.product.AdminPackagingDto(
            p.id,
            p.code,
            p.name,
            p.description
        )
        FROM Packaging p
        WHERE (:code IS NULL OR LOWER(p.code) LIKE LOWER(CONCAT('%', :code, '%')))
          AND (:name IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', :name, '%')))
          AND (:description IS NULL OR LOWER(p.description) LIKE LOWER(CONCAT('%', :description, '%')))
        ORDER BY p.id
    """)
    List<AdminPackagingDto> getAllPackaging(@org.springframework.data.repository.query.Param("code") String code,
                                            @org.springframework.data.repository.query.Param("name") String name,
                                            @org.springframework.data.repository.query.Param("description") String description);
}
