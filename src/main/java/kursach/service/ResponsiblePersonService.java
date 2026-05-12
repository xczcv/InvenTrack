package kursach.service;

import kursach.model.ResponsiblePerson;
import kursach.repository.ResponsiblePersonRepository;

import java.util.List;

public class ResponsiblePersonService {
    private final ResponsiblePersonRepository responsiblePersonRepository;
    private final ValidationService validationService;

    public ResponsiblePersonService() {
        this.responsiblePersonRepository = new ResponsiblePersonRepository();
        this.validationService = new ValidationService();
    }

    public ResponsiblePerson create(ResponsiblePerson person) {
        validationService.validateResponsiblePerson(person);
        return responsiblePersonRepository.create(person);
    }

    public ResponsiblePerson update(ResponsiblePerson person) {
        validationService.validateResponsiblePerson(person);
        if (person == null || person.getId() == null || responsiblePersonRepository.findById(person.getId()) == null) {
            throw new ValidationException("Відповідальна особа не знайдена");
        }
        return responsiblePersonRepository.update(person);
    }

    public ResponsiblePerson findById(long id) {
        ResponsiblePerson person = responsiblePersonRepository.findById(id);
        if (person == null) {
            throw new ValidationException("Відповідальна особа не знайдена");
        }
        return person;
    }

    public List<ResponsiblePerson> findAll() {
        return responsiblePersonRepository.findAll();
    }

    public boolean deleteById(long id) {
        if (responsiblePersonRepository.hasLinkedAssets(id)) {
            throw new ValidationException("Відповідальна особа використовується в записах майна");
        }
        return responsiblePersonRepository.deleteById(id);
    }
}
