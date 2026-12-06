package com.lulak.frugo.service.referenceData.CRUD;

import com.lulak.frugo.dto.referenceData.CRUD.CountryCreateDto;
import com.lulak.frugo.model.Country;
import com.lulak.frugo.model.employee.Employee;
import com.lulak.frugo.repository.referenceData.CountryRepository;
import com.lulak.frugo.service.employee.CurrentEmployeeService;
import com.lulak.frugo.service.event.EventLogTrackingService;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class CountryCrudService {

    private static final String CREATE_COUNTRY_EVENT_CODE = "COUNTRY_CREATED";
    private static final String UPDATE_COUNTRY_EVENT_CODE = "COUNTRY_UPDATED";

    private final CountryRepository countryRepository;
    private final CurrentEmployeeService currentEmployeeService;
    private final EventLogTrackingService eventLogTrackingService;

    public CountryCrudService(
            CountryRepository countryRepository,
            CurrentEmployeeService currentEmployeeService, EventLogTrackingService eventLogTrackingService){
        this.countryRepository = countryRepository;
        this.currentEmployeeService = currentEmployeeService;
        this.eventLogTrackingService = eventLogTrackingService;
    }

    @Transactional
    public Country createCountry(
            CountryCreateDto dto
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                CREATE_COUNTRY_EVENT_CODE,
                actingEmployee,
                null,
                "Create country",
                Map.of(
                        "code", dto.getCode(),
                        "name", dto.getName()
                )
        );

        try {
            Country country = eventLogTrackingService.executeStep(
                    eventLogId,
                    "CREATE_COUNTRY",
                    "Create country record",
                    Map.of(
                            "code", dto.getCode(),
                            "name", dto.getName()
                    ),
                    "COUNTRY_CREATION_FAILED",
                    () -> {
                        Country newCountry = new Country();
                        applyCountryData(newCountry, dto);

                        newCountry = countryRepository.save(newCountry);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "COUNTRY",
                                newCountry.getId()
                        );

                        return newCountry;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return country;
        }catch (RuntimeException e){
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    @Transactional
    public Country updateCountry(
            Integer countryId,
            CountryCreateDto dto
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                UPDATE_COUNTRY_EVENT_CODE,
                actingEmployee,
                String.valueOf(countryId),
                "Update country",
                Map.of(
                        "countryId", countryId,
                        "code", dto.getCode(),
                        "name", dto.getName()
                )
        );

        try {
            Country country = eventLogTrackingService.executeStep(
                    eventLogId,
                    "UPDATE_COUNTRY",
                    "Update country record",
                    Map.of(
                            "countryId", countryId,
                            "code", dto.getCode(),
                            "name", dto.getName()
                    ),
                    "COUNTRY_UPDATE_FAILED",
                    () -> {
                        Country existingCountry = countryRepository.findById(countryId)
                                .orElseThrow(() -> new RuntimeException("Country not found " + countryId));

                        applyCountryData(existingCountry, dto);

                        existingCountry = countryRepository.save(existingCountry);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "COUNTRY",
                                existingCountry.getId()
                        );

                        return existingCountry;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return country;
        } catch (RuntimeException e) {
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    public void applyCountryData(
            Country country,
            CountryCreateDto dto
    ){
        country.setCode(dto.getCode());
        country.setName(dto.getName());
    }
}
