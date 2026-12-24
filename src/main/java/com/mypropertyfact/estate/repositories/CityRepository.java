package com.mypropertyfact.estate.repositories;

import com.mypropertyfact.estate.dtos.CityDetailDto;
import com.mypropertyfact.estate.entities.City;
import com.mypropertyfact.estate.projections.CityView;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CityRepository extends JpaRepository<City, Integer> {
    City findByName(String name);
    
    Optional<City> findByNameIgnoreCase(String name);

    Optional<City> findBySlugUrl(String url);

    List<CityView> findAllProjectedBy(Sort sort);

    @Query("""
            SELECT new com.mypropertyfact.estate.dtos.CityDetailDto(
                c.id,
                COALESCE(s.id, 0),
                COALESCE(co.id, 0),
                0,
                c.metaTitle,
                c.metaKeyWords,
                c.metaDescription,
                c.name,
                s.stateName,
                co.countryName,
                c.cityDisc,
                c.cityImage,
                c.monumentName,
                c.monumentImage,
                c.cityHighlights,
                c.isActive,
                c.slugUrl,
                NULL,
                NULL
            )
            FROM City c
            LEFT JOIN c.state s
            LEFT JOIN s.country co
            ORDER BY c.name
            """)
    List<CityDetailDto> findAllCities();

    @Query("""
            SELECT new com.mypropertyfact.estate.dtos.CityDetailDto(
                c.id,
                COALESCE(s.id, 0),
                COALESCE(co.id, 0),
                0,
                c.metaTitle,
                c.metaKeyWords,
                c.metaDescription,
                c.name,
                s.stateName,
                co.countryName,
                c.cityDisc,
                c.cityImage,
                c.monumentName,
                c.monumentImage,
                c.cityHighlights,
                c.isActive,
                c.slugUrl,
                NULL,
                NULL
            )
            FROM City c
            LEFT JOIN c.state s
            LEFT JOIN s.country co
            WHERE c.slugUrl = :slug
            """)
    CityDetailDto findCityDetails(@Param("slug") String slug);


    @Query("SELECT COUNT(p) FROM Project p WHERE p.city.id = :cityId")
    long countProjects(@Param("cityId") int cityId);

    @Query("SELECT COUNT(b) FROM Blog b WHERE b.city.id = :cityId")
    long countBlogs(@Param("cityId") int cityId);

    @Query("SELECT COUNT(l) FROM Locality l WHERE l.city.id = :cityId")
    long countLocalities(@Param("cityId") int cityId);
}
