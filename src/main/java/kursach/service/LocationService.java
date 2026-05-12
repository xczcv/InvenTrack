package kursach.service;

import kursach.model.Location;
import kursach.repository.LocationRepository;

import java.util.List;

public class LocationService {
    private final LocationRepository locationRepository;
    private final ValidationService validationService;

    public LocationService() {
        this.locationRepository = new LocationRepository();
        this.validationService = new ValidationService();
    }

    public Location create(Location location) {
        validationService.validateLocation(location);
        return locationRepository.create(location);
    }

    public Location update(Location location) {
        validationService.validateLocation(location);
        if (location == null || location.getId() == null || locationRepository.findById(location.getId()) == null) {
            throw new ValidationException("Приміщення не знайдено");
        }
        return locationRepository.update(location);
    }

    public Location findById(long id) {
        Location location = locationRepository.findById(id);
        if (location == null) {
            throw new ValidationException("Приміщення не знайдено");
        }
        return location;
    }

    public List<Location> findAll() {
        return locationRepository.findAll();
    }

    public boolean deleteById(long id) {
        if (locationRepository.hasLinkedAssets(id)) {
            throw new ValidationException("Приміщення використовується в записах майна");
        }
        return locationRepository.deleteById(id);
    }
}
