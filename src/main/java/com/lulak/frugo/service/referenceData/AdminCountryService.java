package com.lulak.frugo.service.referenceData;

import com.lulak.frugo.dto.referenceData.AdminCountryDto;
import com.lulak.frugo.repository.referenceData.CountryRepository;
import com.lulak.frugo.util.FilterValues;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AdminCountryService {

    private final CountryRepository countryRepository;

    public AdminCountryService(
            CountryRepository countryRepository
    ){
        this.countryRepository = countryRepository;
    }

    public List<AdminCountryDto> getAllCountries(String code, String name){
        return countryRepository.getAllCountries(FilterValues.normalize(code), FilterValues.normalize(name));
    }
}
